package com.itson.utilerias;

import com.itson.utilerias.RedCarretera.*;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Edición por instantáneas del atlas. Una operación validada conserva el contorno y los trazados anteriores. */
public final class EdicionAtlas {
    private static final Ruta LOCAL = new Ruta("", "Conexiones registradas", 0x567969);

    /** Las operaciones devuelven la red resultante sin modificar el historial anterior. */
    private EdicionAtlas() {}

    /** Registra un nodo aislado en la posición elegida del mapa. */
    public static RedCarretera agregarCiudad(RedCarretera red, String nombre, Punto punto) {
        String rotulo = nombre.strip().replaceAll("\\s+", " ");
        if (rotulo.isEmpty()) throw new IllegalArgumentException("Escribe el nombre de la localidad.");
        if (red.nodos().size() >= 50) throw new IllegalArgumentException("La red admite hasta 50 localidades.");
        String clave = clave(rotulo);
        if (red.nodos().stream().anyMatch(n -> clave(n.nombre()).equals(clave)))
            throw new IllegalArgumentException("Esa localidad ya existe.");
        if (!(Math.abs(punto.lat()) <= 90 && Math.abs(punto.lon()) <= 180))
            throw new IllegalArgumentException("La ubicación debe tener coordenadas válidas.");
        var nodos = new ArrayList<>(red.nodos());
        nodos.add(new Nodo(rotulo, "Localidad registrada", punto, 1, -1));
        return new RedCarretera(nodos, red.tramos(), red.rutas(), red.contorno());
    }

    /** Compara los nombres sin distinguir mayúsculas ni acentos. */
    private static String clave(String nombre) {
        return Normalizer.normalize(nombre, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    /** Retira la ciudad y todas sus conexiones, incluso los tramos paralelos. */
    public static RedCarretera eliminarCiudad(RedCarretera red, Nodo ciudad) {
        if (ciudad == null || !red.nodos().contains(ciudad)) throw new IllegalArgumentException("Selecciona una localidad de la red.");
        return redCon(red, red.nodos().stream().filter(n -> !n.equals(ciudad)).toList(),
                red.tramos().stream().filter(t -> !t.origen().equals(ciudad) && !t.destino().equals(ciudad)).toList());
    }

    /** Registra un tramo local con geometría recta y pesos introducidos por el usuario. */
    public static RedCarretera agregarTramo(RedCarretera red, Nodo a, Nodo b, BigDecimal km, BigDecimal pesos) {
        if (a == null || b == null || !red.nodos().contains(a) || !red.nodos().contains(b) || a.equals(b))
            throw new IllegalArgumentException("Selecciona dos localidades diferentes.");
        if (!red.adyacencias().entre(a, b).isEmpty())
            throw new IllegalArgumentException("Las localidades ya están conectadas. Puedes modificar su tramo.");
        int metros = unidades(km, 3, true), centavos = unidades(pesos, 2, false);
        var tramos = new ArrayList<>(red.tramos());
        tramos.add(new Tramo(a, b, List.of(LOCAL), List.of(a.punto(), b.punto()), metros, metros, "", metros, centavos));
        return redCon(red, red.nodos(), tramos);
    }

    /** Reemplaza los pesos de un tramo concreto y conserva su trazado e identidad de carretera. */
    public static RedCarretera modificarTramo(RedCarretera red, Tramo tramo, BigDecimal km, BigDecimal pesos) {
        int metros = unidades(km, 3, true), centavos = unidades(pesos, 2, false);
        var tramos = new ArrayList<>(red.tramos());
        int i = tramos.indexOf(tramo);
        if (i < 0) throw new IllegalArgumentException("Selecciona un tramo de la red.");
        boolean distanciaIgual = metros == tramo.metros();
        tramos.set(i, new Tramo(tramo.origen(), tramo.destino(), tramo.rutas(), tramo.trazado(),
                distanciaIgual ? tramo.idaMetros() : metros, distanciaIgual ? tramo.vueltaMetros() : metros,
                distanciaIgual ? tramo.referenciaSICT() : "", metros, centavos));
        return redCon(red, red.nodos(), tramos);
    }

    /** Retira solo el tramo seleccionado, aunque sus extremos tengan otra carretera. */
    public static RedCarretera eliminarTramo(RedCarretera red, Tramo tramo) {
        var tramos = new ArrayList<>(red.tramos());
        if (!tramos.remove(tramo)) throw new IllegalArgumentException("Selecciona un tramo de la red.");
        return redCon(red, red.nodos(), tramos);
    }

    /** Conserva los corredores originales e incluye el corredor local mientras tenga conexiones. */
    private static RedCarretera redCon(RedCarretera red, List<Nodo> nodos, List<Tramo> tramos) {
        var rutas = new ArrayList<>(red.rutas());
        rutas.remove(LOCAL);
        if (tramos.stream().anyMatch(t -> t.rutas().contains(LOCAL))) rutas.add(LOCAL);
        return new RedCarretera(nodos, tramos, rutas, red.contorno());
    }

    /** Convierte kilómetros o pesos a metros o centavos, con precisión exacta. */
    private static int unidades(BigDecimal valor, int escala, boolean distancia) {
        try {
            int unidades = valor.movePointRight(escala).intValueExact();
            if (unidades > 0 || unidades == 0 && !distancia) return unidades;
        } catch (ArithmeticException invalido) {
            // La interfaz informa tanto de precisión excesiva como de valores fuera de rango.
        }
        throw new IllegalArgumentException(distancia ? "Indica una distancia positiva en km, con hasta tres decimales."
                : "Indica un peaje de cero o más pesos, con hasta dos decimales.");
    }
}
