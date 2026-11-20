package com.itson.algoritmos;

import java.util.List;

/** Cota del algoritmo sobre el grafo ya cargado y operaciones que se miden durante el cálculo. */
public record Complejidad(String orden, String fundamento, String casoFavorable, List<String> operaciones) {
    /** Agrupa la cota, su justificación y los nombres de los contadores. */
    public Complejidad {
        operaciones = List.copyOf(operaciones);
    }

    /** Agrupa la cota, su justificación y los nombres de los contadores. */
    public Complejidad(String orden, String fundamento, String casoFavorable, String... operaciones) {
        this(orden, fundamento, casoFavorable, List.of(operaciones));
    }
}
