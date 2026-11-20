package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Descubre localidades por niveles desde el nodo de origen. */
final class BusquedaAmplitud extends Recorrido {
    /** Configura la búsqueda por amplitud para el catálogo del atlas. */
    BusquedaAmplitud() {
        super("Búsqueda por amplitud", "Visita los nodos por niveles desde el origen mediante una cola.");
    }

    /** {@inheritDoc} */
    @Override
    void recorrer(RedCarretera red, Nodo raiz, Set<Nodo> visitados, List<Tramo> arbol, RegistroPasos pasos) {
        var cola = new ArrayDeque<Nodo>();
        cola.add(raiz);
        while (!cola.isEmpty()) {
            Nodo n = cola.remove(); // @traza amplitud.desencolar
            pasos.evaluar("amplitud.desencolar", "desencolar() → " + n + "; cola ← " + Evaluacion.contenido(cola),
                    Map.of("n", n, "cola", cola, "visitados", visitados, "arbol", arbol));
            pasos.valor("Localidades en cola", cola.size());
            for (Tramo t : red.conexiones(n)) {
                pasos.contar(VECINOS);
                Nodo vecino = t.vecino(n);
                if (!visitados.add(vecino)) continue;
                cola.add(vecino); // @traza amplitud.encolar
                pasos.contar(DESCUBIERTOS);
                pasos.valor("Localidades en cola", cola.size());
                pasos.valor("Se explora desde", n.nombre());
                arbol.add(t);
                pasos.evaluar("amplitud.encolar", "vecino ← vecinoDe(" + n + ") = " + vecino
                        + "; encolar(" + vecino + ") → " + Evaluacion.contenido(cola),
                        Map.of("n", n, "vecino", vecino, "t", t, "cola", cola, "visitados", visitados, "arbol", arbol));
                pasos.agregar(arbol, vecino, t, "Descubrir " + vecino.nombre() + " desde " + n.nombre());
            }
        }
    }
}
