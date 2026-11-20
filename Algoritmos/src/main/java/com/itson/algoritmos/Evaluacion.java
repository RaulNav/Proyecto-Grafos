package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Una operación y sus valores, capturados antes de que cambien las colecciones de trabajo. */
public record Evaluacion(String marca, String sustitucion, Map<String, String> variables) {
    /** Conserva una copia ordenada de las variables evaluadas. */
    public Evaluacion {
        variables = Collections.unmodifiableMap(new TreeMap<>(variables));
    }

    /** Convierte los valores de trabajo en una instantánea asociada a la instrucción. */
    static Evaluacion capturar(String marca, String sustitucion, Map<String, ?> locales) {
        var valores = new TreeMap<String, String>();
        locales.forEach((nombre, valor) -> valores.put(nombre, contenido(valor)));
        return new Evaluacion(marca, sustitucion, valores);
    }

    /** Formatea valores escalares, nodos, tramos y colecciones para la traza. */
    static String contenido(Object valor) {
        return switch (valor) {
            case null -> "null";
            case Nodo nodo -> nodo.nombre();
            case Tramo tramo -> tramo.origen().nombre() + " ↔ " + tramo.destino().nombre() + " (" + tramo.metros() + " m)";
            case Map<?, ?> mapa -> mapa.entrySet().stream()
                    .map(e -> contenido(e.getKey()) + " → " + contenido(e.getValue()))
                    .collect(Collectors.joining(", ", "{", "}"));
            case PriorityQueue<?> cola -> cola.isEmpty() ? "[]" : "mínimo = " + contenido(cola.peek())
                    + " · montículo " + secuencia(cola, "[", "]");
            case Set<?> conjunto -> secuencia(conjunto, "{", "}");
            case Collection<?> lista -> secuencia(lista, "[", "]");
            default -> valor.toString();
        };
    }

    /** Formatea cada elemento de una colección entre los delimitadores indicados. */
    private static String secuencia(Collection<?> valores, String inicio, String fin) {
        return valores.stream().map(Evaluacion::contenido).collect(Collectors.joining(", ", inicio, fin));
    }
}
