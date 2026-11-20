package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.PriorityQueue;

/** Calcula distancias mínimas en el atlas mediante una cola de prioridad. */
final class Dijkstra extends RutaMinima {
    private static final String VECINOS = "Adyacencias examinadas";
    private static final String EXTRACCIONES = "Extracciones de la cola";
    private static final String MEJORAS = "Mejoras de distancia";

    /** Configura las entradas, la cota y los contadores del cálculo de distancias. */
    Dijkstra() {
        super("Dijkstra", "Encuentra la ruta de menor distancia fijando primero el nodo pendiente de menor costo.",
                new Complejidad("O((V + E) log(E + 2))",
                        "La cola de prioridad puede acumular candidatos repetidos. Insertar o extraer cuesta O(log(E + 2)). En una red simple la cota también se expresa como O((V + E) log V).",
                        "Si origen y destino coinciden, devuelve la ruta de longitud cero en O(1). También puede detenerse al fijar el destino.",
                        VECINOS, EXTRACCIONES, MEJORAS));
    }

    /** Localidad pendiente y distancia provisional al insertarla en la cola. */
    private record Candidato(Nodo nodo, long costo) {
        /** {@inheritDoc} */
        @Override public String toString() { return nodo + " (" + costo + " m)"; }
    }

    /** {@inheritDoc} */
    @Override
    void buscar(RedCarretera red, Nodo origen, Nodo destino, Map<Nodo, Long> costos,
                Map<Nodo, Tramo> previo, RegistroPasos pasos) {
        var cola = new PriorityQueue<>(Comparator.comparingLong(Candidato::costo)
                .thenComparing(c -> c.nodo().nombre()));
        var confirmados = new ArrayList<Tramo>();
        cola.add(new Candidato(origen, 0));
        while (!cola.isEmpty()) {
            Candidato elegido = cola.remove(); // @traza dijkstra.extraer
            pasos.evaluar("dijkstra.extraer", "extraerMínimo(cola) → " + elegido,
                    Map.of("elegido", elegido, "cola", cola, "costos (m)", costos));
            pasos.contar(EXTRACCIONES);
            pasos.valor("Candidatos en cola", cola.size());
            Nodo n = elegido.nodo();
            if (elegido.costo() != costos.get(n)) continue;
            pasos.valor("Último nodo fijado", n.nombre());
            pasos.valor("Distancia fijada", RedCarretera.km(elegido.costo()));
            if (previo.containsKey(n)) {
                Tramo tramo = previo.get(n);
                confirmados.add(tramo); // @traza dijkstra.fijar
                pasos.evaluar("dijkstra.fijar", "confirmados.agregar(previo[" + n + "]) → " + Evaluacion.contenido(tramo),
                        Map.of("n", n, "elegido", elegido, "tramo", tramo, "costos (m)", costos,
                                "previo", previo, "confirmados", confirmados, "cola", cola));
                pasos.agregar(confirmados, n, tramo, "Fijar " + n.nombre()
                        + " a " + RedCarretera.km(elegido.costo()));
            }
            if (n.equals(destino)) return;
            for (Tramo t : red.conexiones(n)) {
                pasos.contar(VECINOS);
                Nodo vecino = t.vecino(n);
                long candidato = elegido.costo() + t.metros();
                long anterior = costos.getOrDefault(vecino, Long.MAX_VALUE);
                if (candidato < anterior) {
                    pasos.contar(MEJORAS);
                    costos.put(vecino, candidato); // @traza dijkstra.mejorar
                    previo.put(vecino, t);
                    cola.add(new Candidato(vecino, candidato));
                    pasos.valor("Candidatos en cola", cola.size());
                    String limite = anterior == Long.MAX_VALUE ? "∞" : Long.toString(anterior);
                    pasos.evaluar("dijkstra.mejorar", elegido.costo() + " + " + t.metros() + " = " + candidato
                            + " m; " + candidato + " < " + limite + " → costos[" + vecino + "] ← " + candidato,
                            Map.of("n", n, "vecino", vecino, "t", t, "elegido", elegido, "anterior (m)", limite,
                                    "candidato (m)", candidato, "costos (m)", costos, "previo", previo, "cola", cola));
                }
            }
        }
    }
}
