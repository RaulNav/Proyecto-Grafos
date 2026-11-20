package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Instantánea de los tramos visibles y de los elementos activos durante la ejecución. */
public record Paso(List<Tramo> visibles, Nodo actual, Tramo elegido, String descripcion,
                   Map<String, Long> contadores, Map<String, String> variables, List<Evaluacion> evaluaciones) {
    /** Captura los tramos, los elementos activos y los datos disponibles en ese instante. */
    public Paso(List<Tramo> visibles, Nodo actual, Tramo elegido, String descripcion,
                Map<String, Long> contadores, Map<String, String> variables) {
        this(visibles, actual, elegido, descripcion, contadores, variables, List.of());
    }

    /** Captura los tramos, los elementos activos y los datos disponibles en ese instante. */
    public Paso(List<Tramo> visibles, Nodo actual, Tramo elegido, String descripcion) {
        this(visibles, actual, elegido, descripcion, Map.of(), Map.of());
    }

    /** Captura los tramos, los elementos activos y los datos disponibles en ese instante. */
    public Paso {
        visibles = List.copyOf(visibles);
        contadores = Collections.unmodifiableMap(new LinkedHashMap<>(contadores));
        variables = Collections.unmodifiableMap(new LinkedHashMap<>(variables));
        evaluaciones = List.copyOf(evaluaciones);
    }

    /** {@inheritDoc} */
    @Override public String toString() { return descripcion; }

    /** Diferencia entre dos instantáneas, respetando también la multiplicidad de tramos paralelos. */
    public record Cambios(List<Tramo> incorporados, List<Tramo> retirados) {
        /** Conserva por separado copias de las incorporaciones y retiradas. */
        public Cambios {
            incorporados = List.copyOf(incorporados);
            retirados = List.copyOf(retirados);
        }
    }

    /** Compara los tramos visibles contra el paso anterior o contra el estado vacío inicial. */
    public Cambios cambiosDesde(Paso anterior) {
        List<Tramo> antes = anterior == null ? List.of() : anterior.visibles();
        return new Cambios(diferencia(visibles, antes), diferencia(antes, visibles));
    }

    /** Descuenta los tramos comunes respetando la multiplicidad de conexiones paralelas. */
    private static List<Tramo> diferencia(List<Tramo> origen, List<Tramo> descontar) {
        var restantes = new HashMap<Tramo, Integer>();
        for (Tramo t : descontar) restantes.merge(t, 1, Integer::sum);
        var diferencia = new ArrayList<Tramo>();
        for (Tramo t : origen) {
            int cantidad = restantes.getOrDefault(t, 0);
            if (cantidad == 0) diferencia.add(t);
            else restantes.put(t, cantidad - 1);
        }
        return diferencia;
    }
}
