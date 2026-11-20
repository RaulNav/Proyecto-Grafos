package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Recorre cada rama alcanzable antes de explorar la siguiente. */
final class BusquedaProfundidad extends Recorrido {
    /** Configura la búsqueda por profundidad para el catálogo del atlas. */
    BusquedaProfundidad() {
        super("Búsqueda por profundidad", "Sigue una rama hasta agotarla y retrocede para explorar las restantes.");
    }

    /** {@inheritDoc} */
    @Override
    void recorrer(RedCarretera red, Nodo n, Set<Nodo> visitados, List<Tramo> arbol, RegistroPasos pasos) {
        profundizar(red, n, visitados, arbol, pasos, 1);
        pasos.valor("Nodos en la pila", 0);
    }

    /** Explora recursivamente los vecinos nuevos y registra las aristas de descubrimiento. */
    private void profundizar(RedCarretera red, Nodo n, Set<Nodo> visitados, List<Tramo> arbol,
                             RegistroPasos pasos, int profundidad) {
        for (Tramo t : red.conexiones(n)) {
            pasos.contar(VECINOS);
            Nodo vecino = t.vecino(n);
            if (!visitados.add(vecino)) continue;
            pasos.contar(DESCUBIERTOS);
            pasos.valor("Profundidad del nodo", profundidad);
            pasos.valor("Predecesor", n.nombre());
            pasos.valor("Nodos en la pila", profundidad);
            arbol.add(t);
            pasos.evaluar("profundidad.bajar", "profundizar(" + vecino + ", " + profundidad + " + 1) → profundizar("
                    + vecino + ", " + (profundidad + 1) + ")", Map.of("n", n, "vecino", vecino, "t", t,
                            "profundidad", profundidad, "visitados", visitados, "arbol", arbol));
            pasos.agregar(arbol, vecino, t, "Profundizar de " + n.nombre() + " a " + vecino.nombre());
            profundizar(red, vecino, visitados, arbol, pasos, profundidad + 1); // @traza profundidad.bajar
        }
    }
}
