package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Calcula rutas de menor distancia en el atlas mediante relajaciones sucesivas. */
class BellmanFord extends RutaMinima {
    private static final String INTENTOS = "Intentos de relajación";
    private final String mejoras;
    private static final String PASADAS = "Pasadas iniciadas";

    /** Declara las pasadas, relajaciones y mejoras que se registran en el reporte. */
    BellmanFord() {
        this("Bellman-Ford", "Encuentra la ruta de menor distancia al actualizar los costos en pasadas sucesivas.", "Mejoras de distancia");
    }

    /** Configura las pasadas comunes a la consulta de kilómetros o peajes. */
    BellmanFord(String nombre, String descripcion, String mejoras) {
        super(nombre, descripcion,
                new Complejidad("O(V · E + V)",
                        "Realiza hasta V − 1 pasadas y examina ambos sentidos de cada tramo. Con p pasadas hace exactamente 2 · E · p intentos de relajación, antes de reconstruir la ruta.",
                        "Si una pasada termina sin mejoras, se detiene. Con origen igual al destino omite las pasadas y tarda O(1).",
                        INTENTOS, mejoras, PASADAS));
        this.mejoras = mejoras;
    }

    /** {@inheritDoc} */
    @Override
    void buscar(RedCarretera red, Nodo origen, Nodo destino, Map<Nodo, Long> costos,
                Map<Nodo, Tramo> previo, RegistroPasos pasos) {
        var distancias = new HashMap<Nodo, Long>();
        distancias.put(origen, 0L);
        for (int pasada = 1; pasada < red.nodos().size(); pasada++) {
            pasos.contar(PASADAS);
            pasos.valor("Pasada actual", pasada);
            int anteriores = pasos.cantidad();
            for (Tramo t : red.tramos()) {
                relajar(t, t.origen(), pasada, costos, distancias, previo, pasos);
                relajar(t, t.destino(), pasada, costos, distancias, previo, pasos);
            }
            if (anteriores == pasos.cantidad()) { // @traza bellman.detener
                pasos.evaluar("bellman.detener", anteriores + " == " + pasos.cantidad()
                        + " → verdadero; terminar tras la pasada " + pasada,
                        Map.of("anteriores", anteriores, "pasos.cantidad()", pasos.cantidad(),
                                "pasada", pasada, "costos (" + ponderacion().unidad() + ")", costos, "previo", previo));
                break;
            }
        }
    }

    /** Prueba un sentido del tramo y registra un cambio si reduce la distancia. */
    private void relajar(Tramo t, Nodo desde, int pasada, Map<Nodo, Long> costos,
                         Map<Nodo, Long> distancias, Map<Nodo, Tramo> previo, RegistroPasos pasos) {
        pasos.contar(INTENTOS);
        Long base = costos.get(desde);
        if (base == null) return;
        Nodo hasta = t.vecino(desde);
        long peso = ponderacion().valor(t);
        String unidad = ponderacion().unidad();
        long candidato = base + peso;
        long anterior = costos.getOrDefault(hasta, Long.MAX_VALUE);
        long metros = distancias.get(desde) + t.metros();
        long metrosPrevios = distancias.getOrDefault(hasta, Long.MAX_VALUE);
        if (candidato > anterior || candidato == anterior && metros >= metrosPrevios) return;
        distancias.put(hasta, metros);
        pasos.contar(mejoras);
        pasos.valor("Última mejora", desde.nombre() + " → " + hasta.nombre());
        pasos.valor("Costo previo", costos.containsKey(hasta) ? ponderacion().formato(costos.get(hasta)) : "∞");
        pasos.valor("Costo mejorado", ponderacion().formato(candidato));
        costos.put(hasta, candidato); // @traza bellman.relajar
        previo.put(hasta, t);
        String limite = anterior == Long.MAX_VALUE ? "∞" : Long.toString(anterior);
        String comparacion = candidato == anterior
                ? candidato + " = " + limite + "; " + metros + " < " + metrosPrevios + " m"
                : candidato + " < " + limite;
        pasos.valor("Distancia acumulada", RedCarretera.km(metros));
        pasos.evaluar("bellman.relajar", base + " + " + peso + " = " + candidato
                + " " + unidad + "; " + comparacion + " → costos[" + hasta + "] ← " + candidato,
                Map.of("pasada", pasada, "desde", desde, "hasta", hasta, "t", t, "peso (" + unidad + ")", peso, "base (" + unidad + ")", base,
                        "anterior (" + unidad + ")", limite, "candidato (" + unidad + ")", candidato, "costos (" + ponderacion().unidad() + ")", costos, "previo", previo));
        pasos.agregar(List.copyOf(previo.values()), hasta, t, "Pasada " + pasada + " · "
                + hasta.nombre() + " mejora a " + ponderacion().formato(candidato) + " vía " + desde.nombre());
    }
}
