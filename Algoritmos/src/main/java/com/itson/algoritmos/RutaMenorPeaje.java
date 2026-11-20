package com.itson.algoritmos;

/** Aplica las relajaciones de Bellman-Ford a los centavos de cada tramo del atlas. */
final class RutaMenorPeaje extends BellmanFord {
    /** Registra la consulta de peaje mínimo en el mismo catálogo que los algoritmos del mapa. */
    RutaMenorPeaje() {
        super("Ruta más barata · Bellman-Ford", "Minimiza el peaje total. A igual peaje, elige el recorrido más corto.", "Mejoras de ruta");
    }

    /** {@inheritDoc} */
    @Override public PesoRuta ponderacion() { return PesoRuta.PEAJE; }
}
