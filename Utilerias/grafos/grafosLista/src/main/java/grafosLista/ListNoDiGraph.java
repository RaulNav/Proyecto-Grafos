package grafosLista;

import grafosComun.GrafoNoDirigido;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Listas de adyacencia que conservan el orden de registro y los pesos exactos.
 * @param <V> tipo de las etiquetas de vértice
 */
public final class ListNoDiGraph<V> implements GrafoNoDirigido<V> {
    private final Map<V, Map<V, BigDecimal>> listas = new LinkedHashMap<>();

    /** Crea un grafo sin vértices ni aristas. */
    public ListNoDiGraph() {}

    /** {@inheritDoc} */
    @Override public List<V> vertices() { return List.copyOf(listas.keySet()); }

    /** Obtiene la lista interna del vértice o señala una etiqueta desconocida. */
    private Map<V, BigDecimal> lista(V vertice) {
        var lista = listas.get(vertice);
        if (lista == null) throw new IllegalArgumentException("Ciudad sin registrar: " + vertice);
        return lista;
    }

    /** {@inheritDoc} */
    @Override public void agregarVertice(V vertice) {
        Objects.requireNonNull(vertice);
        if (listas.putIfAbsent(vertice, new LinkedHashMap<>()) != null)
            throw new IllegalArgumentException("La ciudad ya existe.");
    }

    /** {@inheritDoc} */
    @Override public void eliminarVertice(V vertice) {
        for (V vecino : lista(vertice).keySet()) lista(vecino).remove(vertice);
        listas.remove(vertice);
    }

    /** {@inheritDoc} */
    @Override public void ponerArista(V origen, V destino, BigDecimal peso) {
        GrafoNoDirigido.validarArista(origen, destino, peso);
        var a = lista(origen);
        var b = lista(destino);
        a.put(destino, peso);
        b.put(origen, peso);
    }

    /** {@inheritDoc} */
    @Override public void quitarArista(V origen, V destino) {
        var a = lista(origen);
        var b = lista(destino);
        a.remove(destino);
        b.remove(origen);
    }

    /** {@inheritDoc} */
    @Override public BigDecimal peso(V origen, V destino) {
        lista(destino);
        return lista(origen).get(destino);
    }

    /** {@inheritDoc} */
    @Override public Map<V, BigDecimal> vecinos(V vertice) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(lista(vertice)));
    }
}
