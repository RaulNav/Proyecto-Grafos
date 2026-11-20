package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import java.util.Objects;

/**
 * Contrato para algoritmos de la red carretera. Cada ejecución produce su propio historial.
 * Para añadir un algoritmo, implementa {@link #calcular} y registra una instancia en
 * {@link CatalogoAlgoritmos#DISPONIBLES}. Las instancias se comparten entre ejecuciones.
 * Para reportar operaciones, declara su {@link Complejidad} al construir el algoritmo
 * y crea un {@link RegistroPasos} local en cada cálculo.
 * Para vincular código y valores, usa la misma marca {@code // @traza clave} en la línea Java
 * y en el recurso {@code NombreDeLaClase.pseudo} del mismo paquete. Registra esa clave con
 * {@link RegistroPasos#evaluar} antes de cerrar el paso.
 */
public abstract class AlgoritmoGrafo {
    private final String nombre;
    private final String descripcion;
    private final Entradas entradas;
    private final Complejidad complejidad;

    /** Define la identidad, los parámetros de entrada y el análisis disponible para el algoritmo. */
    protected AlgoritmoGrafo(String nombre, String descripcion, Entradas entradas) {
        this(nombre, descripcion, entradas, new Complejidad("Sin especificar", "", ""));
    }

    /** Define la identidad, los parámetros de entrada y el análisis disponible para el algoritmo. */
    protected AlgoritmoGrafo(String nombre, String descripcion, Entradas entradas, Complejidad complejidad) {
        this.nombre = Objects.requireNonNull(nombre);
        this.descripcion = Objects.requireNonNull(descripcion);
        this.entradas = Objects.requireNonNull(entradas);
        this.complejidad = Objects.requireNonNull(complejidad);
    }

    /** Devuelve el nombre presentado en el catálogo. */
    public final String nombre() { return nombre; }
    /** Describe el problema que resuelve el método. */
    public final String descripcion() { return descripcion; }
    /** Indica qué nodos debe proporcionar el usuario. */
    public final Entradas entradas() { return entradas; }
    /** Devuelve la cota temporal y las operaciones que se pueden contar. */
    public final Complejidad complejidad() { return complejidad; }

    /** Peso utilizado para interpretar las conexiones y la traza de este algoritmo. */
    public PesoRuta ponderacion() { return PesoRuta.DISTANCIA; }

    /** Valida el alcance, mide la ejecución y devuelve sus pasos y resultado. */
    public final Resultado ejecutar(RedCarretera red, Nodo origen, Nodo destino) {
        Objects.requireNonNull(red);
        if (!entradas.completas(origen, destino)) throw new IllegalArgumentException("Selecciona los nodos requeridos");
        long inicio = System.nanoTime();
        Resultado resultado = calcular(red, entradas == Entradas.SIN_NODOS ? null : origen,
                entradas == Entradas.ORIGEN_Y_DESTINO ? destino : null);
        return new Resultado(resultado.pasos(), resultado.resumen(), System.nanoTime() - inicio, resultado.distanciaTotalMetros());
    }

    /** Los nodos deben proceder de la red. Las entradas omitidas se reciben como {@code null}. */
    protected abstract Resultado calcular(RedCarretera red, Nodo origen, Nodo destino);

    /** {@inheritDoc} */
    @Override public final String toString() { return nombre; }
}
