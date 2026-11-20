package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/** Construye un árbol mínimo desde la localidad inicial mediante una frontera de tramos. */
final class Prim extends ArbolMinimo {
    private static final String VECINOS = "Adyacencias examinadas";
    private static final String EXTRACCIONES = "Extracciones de la frontera";
    private static final String INCORPORADOS = "Tramos incorporados";

    /** Configura las entradas y las métricas de la frontera de Prim. */
    Prim() {
        super("Prim", "Incorpora el tramo más corto que conecta el árbol con un nodo nuevo.", Entradas.ORIGEN,
                new Complejidad("O(V + E log(E + 2))",
                        "Mantiene los tramos candidatos en una cola de prioridad. Un tramo entra como máximo una vez y extraer el mínimo cuesta O(log(E + 2)).",
                        "Si la raíz está aislada, la frontera queda vacía y termina en O(1).",
                        VECINOS, EXTRACCIONES, INCORPORADOS));
    }

    /** {@inheritDoc} */
    @Override
    protected Resultado calcular(RedCarretera red, Nodo raiz, Nodo destino) {
        var pasos = new RegistroPasos(complejidad());
        var incluidos = new HashSet<>(Set.of(raiz)); // @traza prim.inicio
        var arbol = new ArrayList<Tramo>();
        var frontera = new PriorityQueue<>(POR_PESO);
        pasos.evaluar("prim.inicio", "incluidos ← {" + raiz + "}; arbol ← []; frontera ← []",
                Map.of("raiz", raiz, "incluidos", incluidos, "arbol", arbol, "frontera", frontera));
        pasos.inicio(raiz);
        for (Tramo tramo : red.conexiones(raiz)) {
            pasos.contar(VECINOS);
            frontera.add(tramo);
        }
        long peso = 0;
        while (!frontera.isEmpty()) {
            Tramo t = frontera.remove();
            pasos.contar(EXTRACCIONES);
            pasos.valor("Tramos en la frontera", frontera.size());
            Nodo nuevo = incluidos.contains(t.origen()) ? t.destino() : t.origen();
            if (!incluidos.add(nuevo)) { // @traza prim.descartar
                pasos.evaluar("prim.descartar", "incluidos.agregar(" + nuevo + ") → falso; descartar el tramo",
                        Map.of("t", t, "nuevo", nuevo, "incluidos", incluidos, "frontera", frontera));
                continue;
            }
            arbol.add(t);
            pasos.contar(INCORPORADOS);
            long anterior = peso;
            peso += t.metros(); // @traza prim.incorporar
            pasos.evaluar("prim.incorporar", "peso ← " + anterior + " + " + t.metros() + " = " + peso + " m",
                    Map.of("t", t, "nuevo", nuevo, "anterior (m)", anterior, "peso (m)", peso,
                            "incluidos", incluidos, "frontera", frontera, "arbol", arbol));
            pasos.valor("Peso del árbol", RedCarretera.km(peso));
            pasos.agregar(arbol, nuevo, t, "Incorporar " + nuevo.nombre() + " por " + extremos(t) + " · " + t.peso());
            for (Tramo vecino : red.conexiones(nuevo)) {
                pasos.contar(VECINOS);
                if (!incluidos.contains(vecino.vecino(nuevo))) frontera.add(vecino);
            }
        }
        return terminarArbol(pasos, arbol, incluidos.size(), 1);
    }
}
