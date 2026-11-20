package com.itson.algoritmos;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Fuentes incluidas en el JAR. Una marca enlaza la misma operación en Java y en pseudocódigo. */
public record CodigoAlgoritmo(List<Documento> java, Documento pseudocodigo) {
    private static final Pattern MARCA = Pattern.compile("\\s+// @traza ([\\w.-]+)\\s*$");

    /** Código o pseudocódigo con un índice que relaciona las marcas y sus líneas. */
    public record Documento(String nombre, String texto, Map<String, Integer> lineas) {
        /** Conserva una copia inmutable de las posiciones de las instrucciones. */
        public Documento { lineas = Map.copyOf(lineas); }
        /** {@inheritDoc} */
        @Override public String toString() { return nombre; }
    }

    /** Fija el conjunto de fuentes Java disponibles para la consulta. */
    public CodigoAlgoritmo { java = List.copyOf(java); }

    /** Reúne la fuente de cada clase del algoritmo y su pseudocódigo empaquetado. */
    public static CodigoAlgoritmo cargar(AlgoritmoGrafo algoritmo) {
        Class<?> tipo = algoritmo.getClass();
        var fuentes = new ArrayList<Documento>();
        for (Class<?> clase = tipo; clase != AlgoritmoGrafo.class; clase = clase.getSuperclass()) {
            String nombre = clase.getSimpleName() + ".java";
            var fuente = leer(clase, "/fuentes/" + clase.getName().replace('.', '/') + ".java", nombre);
            if (fuente != null) fuentes.add(fuente);
        }
        var pseudo = leer(tipo, tipo.getSimpleName() + ".pseudo", "Pseudocódigo");
        if (pseudo == null) pseudo = new Documento("Pseudocódigo", "Este algoritmo aún no incluye pseudocódigo.", Map.of());
        return new CodigoAlgoritmo(fuentes, pseudo);
    }

    /** Lee el recurso y extrae las marcas que permiten resaltar la instrucción activa. */
    private static Documento leer(Class<?> clase, String recurso, String nombre) {
        var entrada = clase.getResourceAsStream(recurso);
        if (entrada == null) return null;
        var lineas = new ArrayList<String>();
        var marcas = new HashMap<String, Integer>();
        try (var lector = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = lector.readLine()) != null) {
                var marca = MARCA.matcher(linea);
                if (marca.find()) {
                    String clave = marca.group(1);
                    if (marcas.put(clave, lineas.size()) != null) throw new IllegalArgumentException("Marca duplicada en " + nombre + ": " + clave);
                    linea = linea.substring(0, marca.start());
                }
                lineas.add(linea);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo leer " + recurso, ex);
        }
        return new Documento(nombre, String.join("\n", lineas), marcas);
    }
}
