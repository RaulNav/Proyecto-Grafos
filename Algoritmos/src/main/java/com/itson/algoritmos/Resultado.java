package com.itson.algoritmos;

import java.util.List;
import java.util.Objects;
import java.util.OptionalLong;

/** Historial en orden de ejecución. El último paso representa el resultado en el mapa. */
public record Resultado(List<Paso> pasos, String resumen, long duracionNanos, OptionalLong distanciaTotalMetros) {
    /** Agrupa el historial y el resumen con las mediciones disponibles. */
    public Resultado(List<Paso> pasos, String resumen, long duracionNanos) {
        this(pasos, resumen, duracionNanos, OptionalLong.empty());
    }

    /** Agrupa el historial y el resumen con las mediciones disponibles. */
    public Resultado(List<Paso> pasos, String resumen) {
        this(pasos, resumen, 0L);
    }

    /** Agrupa el historial y el resumen con las mediciones disponibles. */
    public Resultado {
        pasos = List.copyOf(pasos);
        Objects.requireNonNull(distanciaTotalMetros);
        if (pasos.isEmpty()) throw new IllegalArgumentException("El resultado requiere al menos un paso");
    }
}
