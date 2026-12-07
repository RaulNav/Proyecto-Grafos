package com.itson.algoritmos;

import com.itson.utilerias.Adyacencias;
import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Punto;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.List;
import java.util.OptionalLong;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Prueba los resultados, las estructuras y las trazas del atlas con redes pequeñas. */
class AlgoritmosGrafoTest {
    private final Nodo a = nodo("A"), b = nodo("B"), c = nodo("C"), d = nodo("D"), aislado = nodo("E");
    private final Tramo ab = tramo(a, b, 1000), ac = tramo(a, c, 4000);
    private final Tramo bc = tramo(b, c, 1000), bd = tramo(b, d, 1000);
    private final RedCarretera red = new RedCarretera(List.of(a, b, c, d, aislado),
            List.of(ab, ac, bc, bd), List.of(), List.of());

    /** Verifica que las rutas mínimas reconstruyen los tramos y detectan destinos aislados. */
    @Test
    void rutasMinimasReconstruyenLosTramosYManejanDestinosAislados() {
        for (var metodo : List.of(new Dijkstra(), new BellmanFord())) {
            var resultado = metodo.ejecutar(red, a, c);
            assertEquals("Ruta mínima · 2 km · 2 tramos", resultado.resumen());
            assertEquals(OptionalLong.of(2000), resultado.distanciaTotalMetros());
            assertEquals(List.of(ab, bc), resultado.pasos().getLast().visibles());
            assertTrue(resultado.pasos().getFirst().visibles().isEmpty());
            assertEquals("Ruta mínima · 1 km · 1 tramo", metodo.ejecutar(red, a, b).resumen());

            var mismoNodo = metodo.ejecutar(red, a, a);
            assertEquals("Ruta mínima · 0 km · 0 tramos", mismoNodo.resumen());
            assertEquals(OptionalLong.of(0), mismoNodo.distanciaTotalMetros());
            var sinRuta = metodo.ejecutar(red, a, aislado);
            assertEquals("Sin ruta entre A y E en la red representada.", sinRuta.resumen());
            assertTrue(sinRuta.distanciaTotalMetros().isEmpty());
            assertThrows(IllegalArgumentException.class, () -> metodo.ejecutar(red, a, null));
        }
    }

    /** La sustitución del primer paso debe usar la unidad del costo que se minimiza. */
    @Test
    void laTrazaInicialDistingueDistanciaYPeaje() {
        for (var metodo : List.of(new Dijkstra(), new BellmanFord(), new RutaMenorPeaje())) {
            var inicio = metodo.ejecutar(red, a, c).pasos().getFirst().evaluaciones().getFirst();
            String unidad = metodo instanceof RutaMenorPeaje ? "centavos" : "m";
            assertEquals("costos[A] ← 0 " + unidad, inicio.sustitucion(), metodo.nombre());
        }
    }

    /** Verifica que los árboles respetan el alcance elegido. */
    @Test
    void arbolesRespetanElAlcanceElegido() {
        var kruskal = new Kruskal();
        var bosque = kruskal.ejecutar(red, null, null);
        assertEquals("Bosque mínimo de 2 componentes · 3 km · 5 nodos · 3 tramos", bosque.resumen());
        assertEquals(OptionalLong.of(3000), bosque.distanciaTotalMetros());
        for (var metodo : List.of(new Prim(), kruskal)) {
            var componente = metodo.ejecutar(red, a, null);
            assertEquals("Árbol mínimo · 3 km · 4 nodos · 3 tramos", componente.resumen());
            assertEquals(List.of(ab, bc, bd), componente.pasos().getLast().visibles());
            assertEquals(OptionalLong.of(3000), componente.distanciaTotalMetros());
        }
    }

    /** Verifica que los recorridos conservan el orden y las aristas de descubrimiento. */
    @Test
    void recorridosConservanElOrdenYLasAristasDeDescubrimiento() {
        var amplitud = new BusquedaAmplitud().ejecutar(red, d, null);
        var profundidad = new BusquedaProfundidad().ejecutar(red, d, null);
        assertEquals(OptionalLong.of(3000), amplitud.distanciaTotalMetros());
        assertEquals(OptionalLong.of(6000), profundidad.distanciaTotalMetros());
        assertEquals(List.of(bd, ab, bc), amplitud.pasos().getLast().visibles());
        assertEquals(List.of(bd, ab, ac), profundidad.pasos().getLast().visibles());
        for (var recorrido : List.of(amplitud, profundidad)) {
            assertEquals("4 nodos visitados desde D", recorrido.resumen());
            assertEquals("Orden de visita · D → B → A → C", recorrido.pasos().getLast().descripcion());
        }
    }

    /** Verifica que Dijkstra registra las operaciones aunque no generen un paso. */
    @Test
    void dijkstraRegistraLasOperacionesAunqueNoGenerenUnPaso() {
        var metodo = new Dijkstra();
        var resultado = metodo.ejecutar(red, a, c);
        var inicio = resultado.pasos().getFirst();
        var fin = resultado.pasos().getLast();
        assertEquals(0L, inicio.contadores().get("Extracciones de la cola"));
        assertEquals(3L, fin.contadores().get("Extracciones de la cola"));
        assertEquals(5L, fin.contadores().get("Adyacencias examinadas"));
        assertEquals(4L, fin.contadores().get("Mejoras de distancia"));
        assertEquals("2 km", fin.variables().get("Distancia al destino"));
        assertFalse(inicio.variables().containsKey("Distancia al destino"));
        assertThrows(UnsupportedOperationException.class, () -> fin.contadores().clear());
        var trivial = metodo.ejecutar(red, a, a);
        assertTrue(trivial.pasos().getLast().contadores().values().stream().allMatch(v -> v == 0));
    }

    /** Verifica que Bellman-Ford cuenta ambos sentidos incluso en la última pasada sin mejoras. */
    @Test
    void bellmanFordCuentaAmbosSentidosInclusoEnLaUltimaPasadaSinMejoras() {
        var resultado = new BellmanFord().ejecutar(red, a, aislado);
        var totales = resultado.pasos().getLast().contadores();
        assertEquals(2L, totales.get("Pasadas iniciadas"));
        assertEquals(2 * red.tramos().size() * totales.get("Pasadas iniciadas"), totales.get("Intentos de relajación"));
        assertEquals(4L, totales.get("Mejoras de distancia"));
    }

    /** Verifica que los conteos respetan los límites de la componente. */
    @Test
    void losConteosRespetanLosLimitesDeLaComponente() {
        for (var busqueda : List.of(new BusquedaAmplitud(), new BusquedaProfundidad())) {
            var fin = busqueda.ejecutar(red, a, null).pasos().getLast();
            assertEquals(8L, fin.contadores().get("Adyacencias examinadas"));
            assertEquals(4L, fin.contadores().get("Localidades descubiertas"));
        }
        var prim = new Prim().ejecutar(red, a, null).pasos().getLast();
        assertEquals(4L, prim.contadores().get("Extracciones de la frontera"));
        assertEquals(3L, prim.contadores().get("Tramos incorporados"));
        var kruskal = new Kruskal();
        var bosque = kruskal.ejecutar(red, null, null).pasos().getLast();
        assertEquals(4L, bosque.contadores().get("Tramos evaluados para unión"));
        assertEquals(3L, bosque.contadores().get("Uniones realizadas"));
        assertEquals("2", bosque.variables().get("Componentes restantes"));
        var vacio = kruskal.ejecutar(red, aislado, null).pasos().getLast();
        assertTrue(vacio.contadores().values().stream().allMatch(v -> v == 0));
        assertEquals("1", vacio.variables().get("Localidades en alcance"));
    }

    /** Verifica que cada paso tiene valores y una instrucción en ambas vistas. */
    @Test
    void cadaPasoTieneValoresYUnaInstruccionEnAmbasVistas() {
        for (var algoritmo : CatalogoAlgoritmos.DISPONIBLES) {
            var codigo = CodigoAlgoritmo.cargar(algoritmo);
            var marcasJava = new java.util.HashSet<String>();
            for (var fuente : codigo.java()) {
                for (var marca : fuente.lineas().keySet()) assertTrue(marcasJava.add(marca), marca);
            }
            assertEquals(marcasJava, codigo.pseudocodigo().lineas().keySet(), algoritmo.nombre());
            for (var destino : List.of(a, c, aislado)) {
                var resultado = algoritmo.ejecutar(red, a, destino);
                for (var paso : resultado.pasos()) {
                    assertFalse(paso.evaluaciones().isEmpty(), paso.descripcion());
                    for (var op : paso.evaluaciones()) {
                        assertTrue(marcasJava.contains(op.marca()), op.marca());
                        assertFalse(op.sustitucion().isBlank());
                        assertFalse(op.variables().isEmpty());
                    }
                }
            }
        }
    }

    /** Verifica que la traza conserva la sustitución y los mapas de cada instante. */
    @Test
    void registraLaSustitucionYConservaLosMapasDeCadaInstante() {
        var resultado = new BellmanFord().ejecutar(red, a, c);
        var historial = resultado.pasos().stream().flatMap(p -> p.evaluaciones().stream()).toList();
        var mejoras = historial.stream().filter(op -> op.marca().equals("bellman.relajar"))
                .filter(op -> op.variables().get("hasta").equals("C")).toList();
        assertEquals(2, mejoras.size());
        assertTrue(mejoras.getFirst().sustitucion().contains("4000 < ∞"));
        assertTrue(mejoras.getLast().sustitucion().contains("1000 + 1000 = 2000 m"));
        assertEquals("4000", mejoras.getLast().variables().get("anterior (m)"));
        assertTrue(mejoras.getFirst().variables().get("costos (m)").contains("C → 4000"));
        assertTrue(mejoras.getLast().variables().get("costos (m)").contains("C → 2000"));
        assertEquals("{A → 0}", historial.getFirst().variables().get("costos (m)"));
        assertThrows(UnsupportedOperationException.class, () -> historial.getFirst().variables().clear());
    }

    /** Verifica que la matriz y la lista conservan los dos sentidos, los pesos paralelos y los nodos aislados. */
    @Test
    void matrizYListaConservanAmbosSentidosLosPesosParalelosYLosAislados() {
        var gratis = tramo(b, a, 0);
        var adyacencias = new Adyacencias(red.nodos(), List.of(ab, gratis, bc));
        assertEquals(List.of(ab, gratis), adyacencias.entre(a, b));
        assertEquals(adyacencias.entre(a, b), adyacencias.entre(b, a));
        assertEquals(List.of(1000, 0), adyacencias.entre(a, b).stream().map(Tramo::metros).toList());
        assertEquals(List.of(ab, gratis, bc), adyacencias.conexiones(b));
        assertTrue(adyacencias.conexiones(aislado).isEmpty());
        assertTrue(adyacencias.entre(a, c).isEmpty());
        assertEquals(List.of(ac), red.adyacencias().entre(a, c));
        assertThrows(UnsupportedOperationException.class, () -> adyacencias.conexiones(b).clear());
    }

    /** Verifica que el cambio de tramo paralelo muestra el peso correcto en ambos sentidos. */
    @Test
    void elCambioDeTramoParaleloMuestraElPesoCorrectoEnAmbosSentidos() {
        var corto = tramo(b, a, 500);
        var antes = new Paso(List.of(ab, ab), a, ab, "Dos tramos del mismo peso");
        var ahora = new Paso(List.of(ab, corto), b, corto, "Se reemplaza uno de los tramos");
        var cambios = ahora.cambiosDesde(antes);
        assertEquals(List.of(ab), cambios.retirados());
        assertEquals(List.of(corto), cambios.incorporados());
        var despues = new Adyacencias(red.nodos(), ahora.visibles());
        assertEquals(List.of(ab, corto), despues.entre(a, b));
        assertEquals(despues.entre(a, b), despues.entre(b, a));
        assertThrows(UnsupportedOperationException.class, () -> despues.entre(b, a).clear());
    }

    /** Verifica que las adyacencias de Bellman-Ford reflejan el reemplazo y la reconstrucción final. */
    @Test
    void lasAdyacenciasDeBellmanFordSiguenElReemplazoYLaReconstruccionFinal() {
        var pasos = new BellmanFord().ejecutar(red, a, c).pasos();
        var mejorado = pasos.stream().filter(p -> bc.equals(p.elegido())).findFirst().orElseThrow();
        var anterior = pasos.get(pasos.indexOf(mejorado) - 1);
        var cambios = mejorado.cambiosDesde(anterior);
        assertEquals(List.of(ac), cambios.retirados());
        assertEquals(List.of(bc), cambios.incorporados());
        var antes = new Adyacencias(red.nodos(), anterior.visibles());
        var despues = new Adyacencias(red.nodos(), mejorado.visibles());
        assertEquals(List.of(ac), antes.conexiones(c));
        assertEquals(List.of(bc), despues.conexiones(c));
        assertTrue(despues.entre(a, c).isEmpty());
        assertEquals(List.of(bc), despues.entre(c, b));
        assertEquals(List.of(bd), pasos.getLast().cambiosDesde(pasos.get(pasos.size() - 2)).retirados());
        assertEquals(List.of(ac), red.adyacencias().entre(c, a));
    }

    /** Verifica que el tramo descartado por Kruskal aparece únicamente en la red completa. */
    @Test
    void elTramoDescartadoPorKruskalSoloPerteneceALaRedCompleta() {
        var pasos = new Kruskal().ejecutar(red, null, null).pasos();
        var descarte = pasos.stream().filter(p -> ac.equals(p.elegido())).findFirst().orElseThrow();
        var cambios = descarte.cambiosDesde(pasos.get(pasos.indexOf(descarte) - 1));
        assertTrue(cambios.retirados().isEmpty());
        assertTrue(cambios.incorporados().isEmpty());
        assertTrue(new Adyacencias(red.nodos(), descarte.visibles()).entre(a, c).isEmpty());
        assertEquals(List.of(ac), red.adyacencias().entre(a, c));
    }

    /** Construye una localidad para una red de prueba. */
    private static Nodo nodo(String nombre) {
        return new Nodo(nombre, "Localidad", new Punto(0, 0), 0, 1);
    }

    /** Crea un tramo de prueba con el mismo peso en ambos sentidos. */
    private static Tramo tramo(Nodo a, Nodo b, int metros) {
        return new Tramo(a, b, List.of(), List.of(), metros, metros, "");
    }
}
