package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Obtiene un bosque mínimo mediante ordenación y unión de componentes. */
final class Kruskal extends ArbolMinimo {
    private static final String COMPARACIONES = "Comparaciones al ordenar";
    private static final String PROCESADOS = "Tramos evaluados para unión";
    private static final String SALTOS = "Saltos hacia representantes";
    private static final String UNIONES = "Uniones realizadas";

    /** Declara los contadores y el alcance opcional de Kruskal. */
    Kruskal() {
        super("Kruskal", "Ordena los tramos por distancia y une componentes. En una red desconectada obtiene un bosque mínimo.",
                Entradas.COMPONENTE_OPCIONAL, new Complejidad("O(V + E log(E + 2))",
                        "Inicializa los conjuntos y ordena los tramos por peso. Busca dos representantes por tramo y acorta sus caminos con saltos al abuelo.",
                        "Si la componente es pequeña, ordena menos tramos. El filtro aún examina la lista de E tramos de la red.",
                        COMPARACIONES, PROCESADOS, SALTOS, UNIONES));
    }

    /** {@inheritDoc} */
    @Override
    protected Resultado calcular(RedCarretera red, Nodo componente, Nodo destino) {
        var alcance = alcance(red, componente);
        Map<Nodo, Nodo> padres = new HashMap<>();
        alcance.forEach(n -> padres.put(n, n));
        var pasos = new RegistroPasos(complejidad());
        var ordenados = red.tramos().stream().filter(t -> alcance.contains(t.origen())) // @traza kruskal.ordenar
                .sorted((a, b) -> {
                    pasos.contar(COMPARACIONES);
                    return POR_PESO.compare(a, b);
                }).toList();
        pasos.evaluar("kruskal.ordenar", "filtrar y ordenar " + red.tramos().size() + " tramos → "
                + ordenados.size() + " en orden de peso", Map.of("alcance", alcance, "ordenados", ordenados,
                        "padres", padres, "componente", componente == null ? "Toda la red" : componente));
        pasos.valor("Localidades en alcance", alcance.size());
        pasos.valor("Tramos en alcance", ordenados.size());
        pasos.valor("Componentes restantes", alcance.size());
        pasos.agregar(List.of(), componente, null, "Ordenar los tramos de menor a mayor distancia");
        var arbol = new ArrayList<Tramo>();
        for (Tramo t : ordenados) {
            pasos.contar(PROCESADOS);
            pasos.valor("Peso del tramo", t.peso());
            Nodo a = representante(padres, t.origen(), pasos);
            Nodo b = representante(padres, t.destino(), pasos);
            if (a.equals(b)) { // @traza kruskal.ciclo
                pasos.evaluar("kruskal.ciclo", a + " == " + b + " → verdadero; se forma un ciclo",
                        Map.of("t", t, "a", a, "b", b, "padres", padres, "arbol", arbol));
                pasos.agregar(arbol, null, t, "Descartar por ciclo · " + extremos(t) + " · " + t.peso());
            } else {
                padres.put(a, b); // @traza kruskal.unir
                pasos.contar(UNIONES);
                arbol.add(t);
                pasos.evaluar("kruskal.unir", a + " ≠ " + b + " → padres[" + a + "] ← " + b,
                        Map.of("t", t, "a", a, "b", b, "padres", padres, "arbol", arbol));
                pasos.valor("Componentes restantes", alcance.size() - arbol.size());
                pasos.agregar(arbol, null, t, "Unir componentes · " + extremos(t) + " · " + t.peso());
            }
        }
        return terminarArbol(pasos, arbol, alcance.size(), alcance.size() - arbol.size());
    }

    /** Obtiene los nodos de toda la red o de la componente indicada. */
    private static Set<Nodo> alcance(RedCarretera red, Nodo componente) {
        if (componente == null) return new HashSet<>(red.nodos());
        var alcance = new HashSet<Nodo>();
        var cola = new ArrayDeque<Nodo>();
        cola.add(componente);
        alcance.add(componente);
        while (!cola.isEmpty()) {
            Nodo n = cola.remove();
            for (Tramo t : red.conexiones(n)) {
                Nodo vecino = t.vecino(n);
                if (alcance.add(vecino)) cola.add(vecino);
            }
        }
        return alcance;
    }

    /** Busca la raíz del conjunto y acorta el camino hasta ella. */
    private static Nodo representante(Map<Nodo, Nodo> padres, Nodo n, RegistroPasos pasos) {
        while (!n.equals(padres.get(n))) {
            pasos.contar(SALTOS);
            Nodo abuelo = padres.get(padres.get(n));
            padres.put(n, abuelo); // @traza kruskal.acortar
            pasos.evaluar("kruskal.acortar", "padres[" + n + "] ← " + abuelo,
                    Map.of("n", n, "abuelo", abuelo, "padres", padres));
            n = abuelo;
        }
        return n;
    }
}
