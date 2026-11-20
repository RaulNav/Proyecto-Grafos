package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Operaciones comunes para árboles y bosques de expansión mínima. */
abstract class ArbolMinimo extends AlgoritmoGrafo {
    static final Comparator<Tramo> POR_PESO = Comparator.comparingInt(Tramo::metros)
            .thenComparing(t -> t.origen().nombre()).thenComparing(t -> t.destino().nombre());

    /** Configura el alcance y las métricas del método de expansión. */
    ArbolMinimo(String nombre, String descripcion, Entradas entradas, Complejidad complejidad) {
        super(nombre, descripcion, entradas, complejidad);
    }

    /** Forma el rótulo con los dos extremos de un tramo. */
    static String extremos(Tramo t) { return t.origen().nombre() + " — " + t.destino().nombre(); }

    /** Suma los pesos seleccionados y registra el árbol o bosque como último paso. */
    static Resultado terminarArbol(RegistroPasos pasos, List<Tramo> arbol, int nodos, int componentes) {
        long metros = arbol.stream().mapToLong(Tramo::metros).sum(); // @traza arbol.total
        String sumandos = arbol.isEmpty() ? "0" : arbol.stream().map(t -> String.valueOf(t.metros()))
                .collect(Collectors.joining(" + "));
        pasos.evaluar("arbol.total", "metros ← " + sumandos + " = " + metros + " m",
                Map.of("arbol", arbol, "metros", metros, "nodos", nodos, "componentes", componentes));
        String resumen = (componentes == 1 ? "Árbol mínimo" : "Bosque mínimo de " + componentes + " componentes")
                + " · " + RedCarretera.km(metros) + " · " + nodos + " nodos · " + arbol.size() + " tramos";
        pasos.valor("Peso del resultado", RedCarretera.km(metros));
        pasos.agregar(arbol, null, null, resumen);
        return pasos.resultado(resumen, metros);
    }
}
