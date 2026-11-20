package com.itson.algoritmos;

import com.itson.utilerias.AtlasCarretero;
import com.itson.utilerias.EdicionAtlas;
import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Punto;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Comprueba que las consultas y el editor gráfico usan las mismas carreteras del atlas. */
class AtlasEditableTest {
    /** Localiza el nodo del catálogo que se quiere usar en la consulta. */
    private static Nodo nodo(RedCarretera red, String nombre) {
        return red.nodos().stream().filter(n -> n.nombre().equals(nombre)).findFirst().orElseThrow();
    }

    /** Rayón y Ciudad Valles tienen dos tramos directos con diferentes pesos y geometrías. */
    @Test void distanciaYPeajeSeleccionanLosTramosFisicosCorrectos() throws IOException {
        var red = AtlasCarretero.cargar();
        var a = nodo(red, "Rayón");
        var b = nodo(red, "Ciudad Valles");
        assertEquals(33, red.nodos().size());
        assertEquals(38, red.tramos().size());
        var corta = new Dijkstra().ejecutar(red, a, b).pasos().getLast();
        var barata = new RutaMenorPeaje().ejecutar(red, a, b).pasos().getLast();
        assertEquals("MEX 070D", corta.visibles().getFirst().codigo());
        assertEquals("85.4 km", corta.variables().get("Distancia al destino"));
        assertEquals("$257.00", corta.variables().get("Peaje total"));
        assertEquals(1, barata.visibles().size());
        assertEquals("MEX 070", barata.visibles().getFirst().codigo());
        assertEquals("97.6 km", barata.variables().get("Distancia al destino"));
        assertEquals("$0.00", barata.variables().get("Peaje total"));
    }

    /** Una edición conserva el trazado y el tramo paralelo, y recalcula ambas consultas. */
    @Test void unaEdicionSoloAfectaLaCarreteraElegida() throws IOException {
        var base = AtlasCarretero.cargar();
        var a = nodo(base, "Rayón");
        var b = nodo(base, "Ciudad Valles");
        var autopista = base.adyacencias().entre(a, b).stream().filter(t -> t.cuota()).findFirst().orElseThrow();
        var red = EdicionAtlas.modificarTramo(base, autopista, new BigDecimal("80.123"), BigDecimal.ZERO);
        var barata = new RutaMenorPeaje().ejecutar(red, a, b).pasos().getLast();
        var tramo = barata.visibles().getFirst();
        assertEquals(80123, tramo.metros());
        assertEquals(autopista.trazado(), tramo.trazado());
        assertEquals(2, red.adyacencias().entre(b, a).size());
        assertEquals(25700, autopista.centavos());
        red = EdicionAtlas.eliminarTramo(red, tramo);
        assertEquals("MEX 070", red.adyacencias().entre(a, b).getFirst().codigo());
        assertEquals(1, red.adyacencias().entre(b, a).size());
    }

    /** Incluir y retirar una ciudad con sus tramos actualiza todos los índices de vecinos. */
    @Test void lasLocalidadesEditadasParticipanEnLosAlgoritmos() throws IOException {
        var base = AtlasCarretero.cargar();
        var a = nodo(base, "Rayón");
        var punto = new Punto(-99.8, 21.9);
        var conCiudad = EdicionAtlas.agregarCiudad(base, "Nueva localidad", punto);
        var b = nodo(conCiudad, "Nueva localidad");
        assertTrue(new RutaMenorPeaje().ejecutar(conCiudad, a, b).distanciaTotalMetros().isEmpty());
        var red = EdicionAtlas.agregarTramo(conCiudad, a, b, new BigDecimal("3.125"), new BigDecimal("12.03"));
        var finalRuta = new RutaMenorPeaje().ejecutar(red, b, a).pasos().getLast();
        assertEquals("3.125 km", finalRuta.variables().get("Distancia al destino"));
        assertEquals("$12.03", finalRuta.variables().get("Peaje total"));
        assertEquals(List.of(b.punto(), a.punto()), finalRuta.visibles().getFirst().trazado().reversed());
        assertThrows(IllegalArgumentException.class, () -> EdicionAtlas.agregarCiudad(red, " rayon ", punto));
        assertThrows(IllegalArgumentException.class, () -> EdicionAtlas.modificarTramo(red,
                finalRuta.visibles().getFirst(), BigDecimal.ONE, new BigDecimal("0.001")));
        var retirada = EdicionAtlas.eliminarCiudad(red, b);
        assertEquals(base.nodos(), retirada.nodos());
        assertEquals(base.tramos(), retirada.tramos());
        assertEquals(base.rutas(), retirada.rutas());
    }
}
