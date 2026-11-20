package grafosMatriz;

import grafosComun.GrafoNoDirigido;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Matriz simétrica de capacidad fija. Las celdas vacías se representan con null.
 * @param <V> tipo de las etiquetas de vértice
 */
public final class MatrixNoDiGraph<V> implements GrafoNoDirigido<V> {
    private final BigDecimal[][] matriz;
    private final Map<V, Integer> indices = new LinkedHashMap<>();
    private final BitSet ocupados = new BitSet();

    /** Reserva la matriz cuadrada para el número máximo de vértices indicado. */
    public MatrixNoDiGraph(int capacidad) {
        if (capacidad < 1) throw new IllegalArgumentException("Capacidad inválida.");
        matriz = new BigDecimal[capacidad][capacidad];
    }

    /** {@inheritDoc} */
    @Override public List<V> vertices() { return List.copyOf(indices.keySet()); }

    /** Localiza la fila y columna asignadas a la etiqueta. */
    private int indice(V vertice) {
        Integer i = indices.get(vertice);
        if (i == null) throw new IllegalArgumentException("Ciudad sin registrar: " + vertice);
        return i;
    }

    /** {@inheritDoc} */
    @Override public void agregarVertice(V vertice) {
        Objects.requireNonNull(vertice);
        if (indices.containsKey(vertice)) throw new IllegalArgumentException("La ciudad ya existe.");
        int i = ocupados.nextClearBit(0);
        if (i >= matriz.length) throw new IllegalArgumentException("Se alcanzó el límite de " + matriz.length + " ciudades.");
        indices.put(vertice, i);
        ocupados.set(i);
    }

    /** {@inheritDoc} */
    @Override public void eliminarVertice(V vertice) {
        int i = indice(vertice);
        Arrays.fill(matriz[i], null);
        for (var fila : matriz) fila[i] = null;
        indices.remove(vertice);
        ocupados.clear(i);
    }

    /** {@inheritDoc} */
    @Override public void ponerArista(V origen, V destino, BigDecimal peso) {
        GrafoNoDirigido.validarArista(origen, destino, peso);
        int a = indice(origen), b = indice(destino);
        matriz[a][b] = peso;
        matriz[b][a] = peso;
    }

    /** {@inheritDoc} */
    @Override public void quitarArista(V origen, V destino) {
        int a = indice(origen), b = indice(destino);
        matriz[a][b] = null;
        matriz[b][a] = null;
    }

    /** {@inheritDoc} */
    @Override public BigDecimal peso(V origen, V destino) { return matriz[indice(origen)][indice(destino)]; }

    /** {@inheritDoc} */
    @Override public Map<V, BigDecimal> vecinos(V vertice) {
        var fila = matriz[indice(vertice)];
        var vecinos = new LinkedHashMap<V, BigDecimal>();
        indices.forEach((v, j) -> { if (fila[j] != null) vecinos.put(v, fila[j]); });
        return Collections.unmodifiableMap(vecinos);
    }
}
