package com.itson.algoritmos;

import java.util.List;

/** Algoritmos disponibles en el orden en que se ofrecen al usuario. */
public final class CatalogoAlgoritmos {
    /** El catálogo se consulta mediante su lista compartida de algoritmos. */
    private CatalogoAlgoritmos() {}

    public static final List<AlgoritmoGrafo> DISPONIBLES = List.of(
            new Dijkstra(), new BellmanFord(), new Prim(), new Kruskal(),
            new BusquedaAmplitud(), new BusquedaProfundidad(), new RutaMenorPeaje());
}
