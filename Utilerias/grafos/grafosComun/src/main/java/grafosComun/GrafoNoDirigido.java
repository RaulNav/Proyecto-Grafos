package grafosComun;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Grafo simple, ponderado y no dirigido. Un peso cero es una arista válida. 
 * @param <V> tipo de las etiquetas de vértice
 */
public interface GrafoNoDirigido<V> {
    /** Devuelve los vértices en orden de registro. */
    List<V> vertices();

    /** Copia los vecinos del vértice y el peso de cada conexión. */
    Map<V, BigDecimal> vecinos(V vertice);

    /** Consulta un par registrado; devuelve null cuando no existe la arista. */
    BigDecimal peso(V origen, V destino);

    /** Inserta un vértice aislado con etiqueta única. */
    void agregarVertice(V vertice);

    /** Elimina el vértice y todas sus aristas incidentes. */
    void eliminarVertice(V vertice);

    /** Inserta o actualiza el mismo peso en los dos sentidos. */
    void ponerArista(V origen, V destino, BigDecimal peso);

    /** Retira la conexión entre dos vértices conservando los vértices. */
    void quitarArista(V origen, V destino);

    /** Comprueba las condiciones comunes de las dos representaciones. */
    static void validarArista(Object origen, Object destino, BigDecimal peso) {
        if (origen.equals(destino)) throw new IllegalArgumentException("Se requieren dos ciudades diferentes.");
        if (peso == null || peso.signum() < 0) throw new IllegalArgumentException("El peso debe ser cero o positivo.");
    }
}
