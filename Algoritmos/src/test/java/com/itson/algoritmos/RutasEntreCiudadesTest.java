package com.itson.algoritmos;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Prueba los ejemplos de la consigna y la coherencia de los dos grafos tras las ediciones. */
class RutasEntreCiudadesTest {
    private final RutasEntreCiudades red = new RutasEntreCiudades();

    /** Comprueba el itinerario y sus dos totales exactos. */
    private static void ruta(RutasEntreCiudades.Itinerario ruta, int km, int pesos, String... ciudades) {
        assertEquals(List.of(ciudades), ruta.ciudades());
        assertEquals(BigDecimal.valueOf(km), ruta.kilometros());
        assertEquals(BigDecimal.valueOf(pesos), ruta.pesos());
    }

    /** Contrasta ambos criterios desde las dos ciudades de origen mencionadas en el documento. */
    @Test void reproduceElEjemploDeSonora() {
        red.precargar();
        assertEquals(10, red.ciudades().size());
        ruta(red.dijkstra("Cd. Obregón", "Hermosillo").orElseThrow(), 249, 155, "Obregón", "Empalme", "Hermosillo");
        ruta(red.bellmanFord("Ciudad Obregón", "Hermosillo").orElseThrow(), 258, 145,
                "Obregón", "Empalme", "Guaymas", "Hermosillo");
        ruta(red.dijkstra("Navojoa", "Hermosillo").orElseThrow(), 319, 235, "Navojoa", "Obregón", "Empalme", "Hermosillo");
        ruta(red.bellmanFord("Navojoa", "Hermosillo").orElseThrow(), 328, 225,
                "Navojoa", "Obregón", "Empalme", "Guaymas", "Hermosillo");
    }

    /** Verifica que las dos consultas aplican inmediatamente las ediciones, incluso si solo cambia un peso. */
    @Test void recalculaAlEditarOEliminarColindanciasYCiudades() {
        red.precargar();
        red.modificar("Hermosillo", "Empalme", null, BigDecimal.ZERO);
        ruta(red.bellmanFord("obregon", "Hermosillo").orElseThrow(), 249, 70, "Obregón", "Empalme", "Hermosillo");
        red.modificar("Empalme", "Hermosillo", BigDecimal.valueOf(160), null);
        ruta(red.dijkstra("OBREGÓN", "Hermosillo").orElseThrow(), 258, 145, "Obregón", "Empalme", "Guaymas", "Hermosillo");
        red.eliminarColindancia("Hermosillo", "Empalme");
        ruta(red.bellmanFord("Hermosillo", "Obregón").orElseThrow(), 258, 145, "Hermosillo", "Guaymas", "Empalme", "Obregón");
        red.eliminarCiudad("Guaymas");
        assertTrue(red.bellmanFord("Obregón", "Hermosillo").isEmpty());
        assertTrue(red.dijkstra("Obregón", "Hermosillo").isEmpty());
        assertTrue(red.colindancias("San Carlos").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> red.dijkstra("Guaymas", "Empalme"));
        ruta(red.bellmanFord("San Carlos", "San Carlos").orElseThrow(), 0, 0, "San Carlos");
    }

    /** Distingue un peaje gratuito de una conexión inexistente y conserva las fracciones decimales. */
    @Test void admitePeajeCeroYCentavosSinErroresDeRedondeo() {
        for (String c : List.of("A", "B", "C")) red.agregarCiudad(c);
        red.registrar("A", "B", new BigDecimal("10.25"), BigDecimal.ZERO);
        red.registrar("B", "C", new BigDecimal("5.5"), new BigDecimal("0.10"));
        red.registrar("A", "C", BigDecimal.ONE, new BigDecimal("0.30"));
        var barata = red.bellmanFord("C", "A").orElseThrow();
        assertEquals(List.of("C", "B", "A"), barata.ciudades());
        assertEquals(new BigDecimal("15.75"), barata.kilometros());
        assertEquals(new BigDecimal("0.10"), barata.pesos());
        assertEquals(new BigDecimal("0.30"), red.dijkstra("A", "C").orElseThrow().pesos());
    }

    /** Rechaza cambios inválidos antes de escribir en la primera representación. */
    @Test void entradasInvalidasConservanAmbosGrafos() {
        red.precargar();
        var antes = red.colindancias("Guaymas");
        assertThrows(IllegalArgumentException.class, () -> red.registrar("Guaymas", "Guaymas", BigDecimal.ONE, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> red.registrar("Guaymas", "Hermosillo", BigDecimal.ONE, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> red.modificar("Guaymas", "Hermosillo", BigDecimal.ONE, new BigDecimal("-1")));
        assertThrows(IllegalArgumentException.class, () -> red.modificar("Guaymas", "Hermosillo", BigDecimal.ZERO, null));
        assertThrows(IllegalArgumentException.class, () -> red.modificar("Guaymas", "Hermosillo", null, new BigDecimal("0.001")));
        assertThrows(IllegalArgumentException.class, () -> red.modificar("Guaymas", "Navojoa", BigDecimal.ONE, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> red.agregarCiudad("  GUAYMAS "));
        assertEquals(antes, red.colindancias("Guaymas"));
        assertEquals(10, red.ciudades().size());
    }

    /** Comprueba el límite de 50 y que una fila reutilizada comienza sin aristas antiguas. */
    @Test void reutilizaLaCapacidadAlEliminarUnaCiudad() {
        for (int i = 0; i < 50; i++) red.agregarCiudad("Ciudad " + i);
        red.registrar("Ciudad 1", "Ciudad 49", BigDecimal.ONE, BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class, () -> red.agregarCiudad("Adicional"));
        assertEquals(50, red.ciudades().size());
        red.eliminarCiudad("Ciudad 1");
        red.agregarCiudad("Adicional");
        assertTrue(red.colindancias("Adicional").isEmpty());
        assertTrue(red.colindancias("Ciudad 49").isEmpty());
        assertTrue(red.dijkstra("Adicional", "Ciudad 49").isEmpty());
        assertTrue(red.bellmanFord("Adicional", "Ciudad 49").isEmpty());
    }
}
