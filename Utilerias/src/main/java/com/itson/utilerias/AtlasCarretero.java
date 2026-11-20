package com.itson.utilerias;

import com.itson.utilerias.RedCarretera.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lee el atlas incluido en el módulo y verifica sus referencias antes de entregar la red. */
public final class AtlasCarretero {
    /** La lectura del atlas se realiza mediante el cargador estático. */
    private AtlasCarretero() {}

    /** Lee las tablas de recursos y valida sus referencias antes de construir la red. */
    public static RedCarretera cargar() throws IOException {
        Map<String, Ruta> catalogo = new LinkedHashMap<>();
        for (String[] fila : filas("rutas")) {
            var ruta = new Ruta(fila[0], fila[1], Integer.decode(fila[2]));
            catalogo.put(ruta.clave(), ruta);
        }
        Map<String, Nodo> porId = new LinkedHashMap<>();
        for (String[] fila : filas("nodos")) {
            if (fila.length != 8 || !fila[7].matches("24[0-9]{7}") || Integer.parseInt(fila[6]) <= 0
                    || !(fila[2].equals("Ciudad") || fila[2].equals("Localidad"))) {
                throw new IOException("Localidad censal inválida: " + fila[0]);
            }
            Nodo localidad = new Nodo(fila[1], fila[2], punto(fila[3], fila[4]),
                    Integer.parseInt(fila[5]), Integer.parseInt(fila[6]));
            if (porId.putIfAbsent(fila[0], localidad) != null) throw new IOException("Localidad duplicada: " + fila[0]);
        }
        Map<String,String> trazados = new LinkedHashMap<>();
        for (String[] fila : filas("trazados")) {
            if (trazados.putIfAbsent(fila[0],fila[1]) != null) throw new IOException("Trazado duplicado: " + fila[0]);
        }
        List<Tramo> enlaces = new ArrayList<>();
        for (String[] fila : filas("tramos")) {
            Nodo origen = porId.get(fila[0]);
            Nodo destino = porId.get(fila[1]);
            List<Ruta> claves = Arrays.stream(fila[2].split("/")).map(catalogo::get).toList();
            if (origen == null || destino == null || claves.stream().anyMatch(r -> r == null)) {
                throw new IOException("Referencia desconocida en el tramo " + String.join(" ", fila));
            }
            List<Punto> puntos = new ArrayList<>();
            puntos.add(origen.punto());
            String clave = String.join("_", fila[0], fila[1], fila[2]);
            String trazado = trazados.remove(clave);
            if (trazado == null) throw new IOException("Falta el trazado de " + clave);
            for (String par : trazado.split(" ")) {
                String[] xy = par.split(",");
                puntos.add(punto(xy[0], xy[1]));
            }
            puntos.add(destino.punto());
            int ida = Integer.parseInt(fila[3]), vuelta = Integer.parseInt(fila[4]);
            if (ida <= 0 || vuelta <= 0 || origen.equals(destino)) {
                throw new IOException("Recorrido inválido entre " + fila[0] + " y " + fila[1]);
            }
            var tramo = new Tramo(origen, destino, claves, puntos, ida, vuelta, fila[5]);
            if (tramo.cuota()) {
                if (fila.length != 9) throw new IOException("Falta el peaje del tramo " + clave);
                tramo = new Tramo(origen, destino, claves, puntos, ida, vuelta, fila[5], tramo.metros(), Integer.parseInt(fila[8]));
            }
            enlaces.add(tramo);
        }
        if (!trazados.isEmpty()) throw new IOException("Hay trazados sin conexión en el catálogo");
        var contorno = filas("contorno").stream().map(f -> punto(f[0], f[1])).toList();
        return new RedCarretera(List.copyOf(porId.values()), enlaces, List.copyOf(catalogo.values()), contorno);
    }

    /** Convierte el par longitud y latitud de una fila en un punto geográfico. */
    private static Punto punto(String lon, String lat) {
        return new Punto(Double.parseDouble(lon), Double.parseDouble(lat));
    }

    /** Lee las filas de datos de una tabla del atlas en UTF-8. */
    private static List<String[]> filas(String nombre) throws IOException {
        InputStream archivo = AtlasCarretero.class.getResourceAsStream("/atlas/" + nombre + ".tsv");
        if (archivo == null) throw new IOException("Falta el recurso " + nombre);
        try (var lector = new BufferedReader(new InputStreamReader(archivo, StandardCharsets.UTF_8))) {
            return lector.lines().filter(s -> !s.isBlank() && !s.startsWith("#"))
                    .map(s -> s.split("\t", -1)).toList();
        }
    }
}
