package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Prepara los datos y el historial comunes a los recorridos en amplitud y profundidad. */
abstract class Recorrido extends AlgoritmoGrafo {
    static final String VECINOS = "Adyacencias examinadas";
    static final String DESCUBIERTOS = "Localidades descubiertas";

    /** Declara la localidad inicial y los contadores compartidos por los recorridos. */
    Recorrido(String nombre, String descripcion) {
        super(nombre, descripcion, Entradas.ORIGEN, new Complejidad("O(V + E)",
                "Visita una vez cada localidad alcanzable y examina dos adyacencias por tramo de su componente.",
                "Desde una localidad aislada visita un solo nodo en O(1).", VECINOS, DESCUBIERTOS));
    }

    /** {@inheritDoc} */
    @Override
    protected final Resultado calcular(RedCarretera red, Nodo raiz, Nodo destino) {
        var orden = new LinkedHashSet<Nodo>();
        var pasos = new RegistroPasos(complejidad());
        var arbol = new ArrayList<Tramo>();
        pasos.contar(DESCUBIERTOS);
        orden.add(raiz); // @traza recorrido.inicio
        pasos.evaluar("recorrido.inicio", "orden.agregar(" + raiz + ") → {" + raiz + "}",
                Map.of("raiz", raiz, "orden", orden, "arbol", arbol));
        pasos.inicio(raiz);
        recorrer(red, raiz, orden, arbol, pasos);
        String resumen = orden.size() + " nodos visitados desde " + raiz.nombre(); // @traza recorrido.fin
        pasos.evaluar("recorrido.fin", "orden.size() = " + orden.size() + " → " + resumen,
                Map.of("raiz", raiz, "orden", orden, "arbol", arbol, "resumen", resumen));
        pasos.agregar(arbol, null, null, "Orden de visita · "
                + orden.stream().map(Nodo::nombre).collect(Collectors.joining(" → ")));
        long metrosArbol = arbol.stream().mapToLong(Tramo::metros).sum();
        return pasos.resultado(resumen, metrosArbol);
    }

    /** Visita los vecinos en el orden propio del método y registra su árbol. */
    abstract void recorrer(RedCarretera red, Nodo nodo, Set<Nodo> visitados, List<Tramo> arbol, RegistroPasos pasos);
}
