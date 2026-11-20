package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

/** Contadores acumulados y valores de trabajo de una sola ejecución. Cada paso toma una copia. */
public final class RegistroPasos {
    private final List<Paso> pasos = new ArrayList<>();
    private final Map<String, Long> contadores = new LinkedHashMap<>();
    private final Map<String, String> variables = new LinkedHashMap<>();
    private final List<Evaluacion> pendientes = new ArrayList<>();

    /** Inicializa en cero los contadores declarados por el algoritmo. */
    public RegistroPasos(Complejidad complejidad) {
        complejidad.operaciones().forEach(nombre -> contadores.put(nombre, 0L));
    }

    /** Incrementa el contador acumulado de una operación declarada. */
    public void contar(String operacion) {
        contadores.compute(operacion, (nombre, anterior) -> {
            if (anterior == null) throw new IllegalArgumentException("Operación sin declarar: " + nombre);
            return anterior + 1;
        });
    }

    /** Guarda el valor de una variable para la próxima instantánea. */
    public void valor(String nombre, Object valor) {
        variables.put(nombre, valor.toString());
    }

    /** Abre el historial en la localidad inicial con el conjunto de tramos vacío. */
    public void inicio(Nodo nodo) {
        agregar(List.of(), nodo, null, "Inicio en " + nodo.nombre());
    }

    /** Captura la sustitución de la instrucción marcada en la fuente y el pseudocódigo. */
    public void evaluar(String marca, String sustitucion, Map<String, ?> locales) {
        pendientes.add(Evaluacion.capturar(marca, sustitucion, locales));
    }

    /** Cierra el paso con los contadores, las variables y las evaluaciones pendientes. */
    public void agregar(List<Tramo> visibles, Nodo actual, Tramo elegido, String descripcion) {
        pasos.add(new Paso(visibles, actual, elegido, descripcion, contadores, variables, pendientes));
        pendientes.clear();
    }

    /** Devuelve el número de pasos cerrados hasta el momento. */
    public int cantidad() { return pasos.size(); }

    /** Entrega el historial y el resumen con la distancia total cuando se proporciona. */
    public Resultado resultado(String resumen) { return new Resultado(pasos, resumen); }

    /** Entrega el historial y el resumen con la distancia total cuando se proporciona. */
    public Resultado resultado(String resumen, long distanciaTotalMetros) {
        return new Resultado(pasos, resumen, 0L, OptionalLong.of(distanciaTotalMetros));
    }
}
