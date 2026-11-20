package com.itson.utilerias;

import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Índice no dirigido de la red o de un subconjunto de sus tramos, incluidos los nodos aislados. */
public final class Adyacencias {
    /** Identifica una celda de la matriz por sus dos localidades. */
    private record Par(Nodo fila, Nodo columna) {}
    private final Map<Nodo, List<Tramo>> conexiones = new LinkedHashMap<>();
    private final Map<Par, List<Tramo>> celdas = new HashMap<>();

    /** Indexa los tramos por localidad y por par, conservando los pesos paralelos. */
    public Adyacencias(List<Nodo> nodos, List<Tramo> tramos) {
        nodos.forEach(n -> conexiones.put(n, new ArrayList<>()));
        for (Tramo t : tramos) {
            if (!conexiones.containsKey(t.origen()) || !conexiones.containsKey(t.destino())) {
                throw new IllegalArgumentException("Los extremos de cada tramo deben pertenecer a la red");
            }
            conexiones.get(t.origen()).add(t);
            conexiones.get(t.destino()).add(t);
            celdas.computeIfAbsent(new Par(t.origen(), t.destino()), p -> new ArrayList<>()).add(t);
            if (!t.origen().equals(t.destino())) {
                celdas.computeIfAbsent(new Par(t.destino(), t.origen()), p -> new ArrayList<>()).add(t);
            }
        }
        conexiones.replaceAll((n, incidentes) -> incidentes.stream()
                .sorted(Comparator.comparing(t -> t.vecino(n).nombre())).toList());
        celdas.replaceAll((par, paralelos) -> List.copyOf(paralelos));
    }

    /** Devuelve los tramos incidentes ordenados por el nombre del vecino. */
    public List<Tramo> conexiones(Nodo nodo) {
        return conexiones.get(nodo);
    }

    /** Conserva los tramos paralelos y sus pesos en la misma celda. */
    public List<Tramo> entre(Nodo origen, Nodo destino) {
        return celdas.getOrDefault(new Par(origen, destino), List.of());
    }
}
