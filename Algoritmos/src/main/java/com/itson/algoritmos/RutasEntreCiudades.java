package com.itson.algoritmos;

import com.itson.utilerias.PrecargaSonora;
import grafosLista.ListNoDiGraph;
import grafosMatriz.MatrixNoDiGraph;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Mantiene la topología común a la matriz de distancias y las listas de peajes.
 * Cada consulta o edición opera sobre una sola versión de ambos grafos. */
public class RutasEntreCiudades {
    private final MatrixNoDiGraph<String> distancias = new MatrixNoDiGraph<>(50);
    private final ListNoDiGraph<String> peajes = new ListNoDiGraph<>();

    /** Una ciudad vecina y los dos pesos del tramo que conduce a ella. */
    public record Colindancia(String ciudad, BigDecimal kilometros, BigDecimal pesos) {}

    /** Camino en orden de visita y suma de ambos pesos sobre exactamente ese camino. */
    public record Itinerario(List<String> ciudades, BigDecimal kilometros, BigDecimal pesos) {
        /** Impide que un consumidor modifique el camino devuelto. */
        public Itinerario { ciudades = List.copyOf(ciudades); }
    }

    /** Crea los dos grafos vacíos; la precarga es una operación explícita del arranque. */
    public RutasEntreCiudades() {}

    /** Registra las diez ciudades y sus colindancias sobre una red vacía. */
    public synchronized void precargar() {
        if (!ciudades().isEmpty()) throw new IllegalStateException("La red ya contiene ciudades.");
        PrecargaSonora.CIUDADES.forEach(this::agregarCiudad);
        for (var t : PrecargaSonora.TRAMOS) {
            registrar(t.origen(), t.destino(), BigDecimal.valueOf(t.kilometros()), BigDecimal.valueOf(t.pesos()));
        }
    }

    /** Devuelve los nombres registrados, incluidos los de las ciudades aisladas. */
    public synchronized List<String> ciudades() { return distancias.vertices(); }

    /** Normaliza la escritura para buscar sin distinguir mayúsculas ni acentos. */
    private static String clave(String nombre) {
        String clave = Normalizer.normalize(nombre.strip(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        return clave.equals("cd. obregon") || clave.equals("ciudad obregon") ? "obregon" : clave;
    }

    /** Resuelve el nombre introducido al rótulo que se guardó en los grafos. */
    private String ciudad(String nombre) {
        String clave = clave(nombre);
        return ciudades().stream().filter(c -> clave(c).equals(clave)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Ciudad sin registrar: " + nombre));
    }

    /** Inserta una ciudad aislada en ambas representaciones, hasta un máximo de 50. */
    public synchronized void agregarCiudad(String nombre) {
        String rotulo = nombre.strip().replaceAll("\\s+", " ");
        String clave = clave(rotulo);
        if (rotulo.isEmpty()) throw new IllegalArgumentException("Escribe el nombre de la ciudad.");
        if (ciudades().stream().anyMatch(c -> clave(c).equals(clave)))
            throw new IllegalArgumentException("La ciudad ya existe: " + rotulo);
        distancias.agregarVertice(rotulo);
        peajes.agregarVertice(rotulo);
    }

    /** Elimina la ciudad con todas sus colindancias de los dos grafos. */
    public synchronized void eliminarCiudad(String nombre) {
        String c = ciudad(nombre);
        distancias.eliminarVertice(c);
        peajes.eliminarVertice(c);
    }

    /** Registra una conexión nueva con distancia positiva y peaje en pesos y centavos. */
    public synchronized void registrar(String a, String b, BigDecimal km, BigDecimal pesos) {
        String origen = ciudad(a), destino = ciudad(b);
        if (distancias.peso(origen, destino) != null) throw new IllegalArgumentException("La colindancia ya está registrada.");
        guardar(origen, destino, km, pesos);
    }

    /** Actualiza una conexión existente. Un peso nulo conserva el valor anterior. */
    public synchronized void modificar(String a, String b, BigDecimal km, BigDecimal pesos) {
        String origen = ciudad(a), destino = ciudad(b);
        if (distancias.peso(origen, destino) == null) throw new IllegalArgumentException("Las ciudades no son colindantes.");
        guardar(origen, destino, km == null ? distancias.peso(origen, destino) : km,
                pesos == null ? peajes.peso(origen, destino) : pesos);
    }

    /** Valida ambos pesos y extremos antes de realizar la primera escritura. */
    private void guardar(String a, String b, BigDecimal km, BigDecimal pesos) {
        if (a.equals(b)) throw new IllegalArgumentException("Se requieren dos ciudades diferentes.");
        if (km == null || km.signum() <= 0) throw new IllegalArgumentException("La distancia debe ser positiva.");
        if (pesos == null || pesos.signum() < 0 || pesos.stripTrailingZeros().scale() > 2)
            throw new IllegalArgumentException("El peaje debe ser cero o positivo, con hasta dos decimales.");
        distancias.ponerArista(a, b, km);
        peajes.ponerArista(a, b, pesos);
    }

    /** Elimina los dos pesos de una colindancia y conserva las ciudades. */
    public synchronized void eliminarColindancia(String origen, String destino) {
        String a = ciudad(origen), b = ciudad(destino);
        if (distancias.peso(a, b) == null) throw new IllegalArgumentException("Las ciudades no son colindantes.");
        distancias.quitarArista(a, b);
        peajes.quitarArista(a, b);
    }

    /** Lista los vecinos con kilómetros y peajes en pesos; una ciudad aislada devuelve una lista vacía. */
    public synchronized List<Colindancia> colindancias(String nombre) {
        String a = ciudad(nombre);
        return peajes.vecinos(a).entrySet().stream()
                .map(e -> new Colindancia(e.getKey(), distancias.peso(a, e.getKey()), e.getValue())).toList();
    }

    /** Dijkstra sobre la matriz: fija el vértice pendiente de menor distancia y relaja su fila.
     * @return camino de menor distancia, o vacío si las ciudades están desconectadas
     */
    public synchronized Optional<Itinerario> dijkstra(String origen, String destino) {
        String a = ciudad(origen), b = ciudad(destino);
        var pendientes = new LinkedHashSet<>(ciudades());
        var costos = new HashMap<String, BigDecimal>();
        var previos = new HashMap<String, String>();
        costos.put(a, BigDecimal.ZERO);
        while (!pendientes.isEmpty()) {
            String menor = null;
            for (String v : pendientes) {
                if (costos.containsKey(v) && (menor == null || costos.get(v).compareTo(costos.get(menor)) < 0)) menor = v;
            }
            if (menor == null || menor.equals(b)) break;
            pendientes.remove(menor);
            for (var vecino : distancias.vecinos(menor).entrySet()) {
                relajar(menor, vecino.getKey(), vecino.getValue(), costos, previos);
            }
        }
        return reconstruir(a, b, previos);
    }

    /** Bellman-Ford sobre las listas: recorre ambos sentidos hasta V-1 veces o hasta que cesen las mejoras.
     * @return camino de menor cuota total, o vacío si las ciudades están desconectadas
     */
    public synchronized Optional<Itinerario> bellmanFord(String origen, String destino) {
        String a = ciudad(origen), b = ciudad(destino);
        var listas = new LinkedHashMap<String, Map<String, BigDecimal>>();
        for (String v : peajes.vertices()) listas.put(v, peajes.vecinos(v));
        var costos = new HashMap<String, BigDecimal>();
        var previos = new HashMap<String, String>();
        costos.put(a, BigDecimal.ZERO);
        for (int pasada = 1; pasada < listas.size(); pasada++) {
            boolean cambio = false;
            for (var fila : listas.entrySet()) {
                if (!costos.containsKey(fila.getKey())) continue;
                for (var vecino : fila.getValue().entrySet()) {
                    if (relajar(fila.getKey(), vecino.getKey(), vecino.getValue(), costos, previos)) cambio = true;
                }
            }
            if (!cambio) break;
        }
        return reconstruir(a, b, previos);
    }

    /** Actualiza el costo y el predecesor únicamente cuando encuentra una mejora estricta. */
    private static boolean relajar(String a, String b, BigDecimal peso, Map<String, BigDecimal> costos,
                                    Map<String, String> previos) {
        BigDecimal candidato = costos.get(a).add(peso);
        BigDecimal anterior = costos.get(b);
        if (anterior != null && candidato.compareTo(anterior) >= 0) return false;
        costos.put(b, candidato);
        previos.put(b, a);
        return true;
    }

    /** Recorre los predecesores y suma distancia y peaje de cada tramo utilizado. */
    private Optional<Itinerario> reconstruir(String origen, String destino, Map<String, String> previos) {
        var camino = new ArrayDeque<String>();
        BigDecimal km = BigDecimal.ZERO, pesos = BigDecimal.ZERO;
        String actual = destino;
        camino.addFirst(actual);
        while (!actual.equals(origen)) {
            String previo = previos.get(actual);
            if (previo == null) return Optional.empty();
            km = km.add(distancias.peso(previo, actual));
            pesos = pesos.add(peajes.peso(previo, actual));
            camino.addFirst(previo);
            actual = previo;
        }
        return Optional.of(new Itinerario(List.copyOf(camino), km, pesos));
    }
}
