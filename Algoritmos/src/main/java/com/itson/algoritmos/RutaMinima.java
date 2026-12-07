package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Tramo;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reconstrucción de la ruta a partir de los costos y predecesores obtenidos por cada método. */
abstract class RutaMinima extends AlgoritmoGrafo {
    /** Declara que el cálculo requiere origen y destino, y registra su complejidad. */
    RutaMinima(String nombre, String descripcion, Complejidad complejidad) {
        super(nombre, descripcion, Entradas.ORIGEN_Y_DESTINO, complejidad);
    }

    /** {@inheritDoc} */
    @Override
    protected final Resultado calcular(RedCarretera red, Nodo origen, Nodo destino) {
        var pasos = new RegistroPasos(complejidad());
        String unidad = ponderacion().unidad();
        pasos.valor("Costo inicial", ponderacion().formato(0));
        Map<Nodo, Long> costos = new HashMap<>();
        Map<Nodo, Tramo> previo = new LinkedHashMap<>();
        costos.put(origen, 0L); // @traza ruta.inicio
        pasos.evaluar("ruta.inicio", "costos[" + origen + "] ← 0 " + unidad,
                Map.of("origen", origen, "destino", destino, "costos (" + unidad + ")", costos, "previo", previo));
        pasos.inicio(origen);
        if (!origen.equals(destino)) buscar(red, origen, destino, costos, previo, pasos);

        if (!costos.containsKey(destino)) { // @traza ruta.inalcanzable
            pasos.evaluar("ruta.inalcanzable", "costos contiene " + destino + " → falso",
                    Map.of("destino", destino, "costos (" + unidad + ")", costos, "previo", previo));
            String mensaje = "Sin ruta entre " + origen.nombre() + " y " + destino.nombre()
                    + " en la red representada.";
            pasos.agregar(List.of(), null, null, mensaje);
            return pasos.resultado(mensaje);
        }

        var ruta = new ArrayDeque<Tramo>();
        var nombres = new ArrayDeque<String>();
        Nodo n = destino;
        nombres.add(n.nombre());
        while (!n.equals(origen)) {
            Tramo t = previo.get(n);
            ruta.addFirst(t); // @traza ruta.reconstruir
            pasos.evaluar("ruta.reconstruir", "ruta.agregarAlInicio(previo[" + n + "]) → " + Evaluacion.contenido(t),
                    Map.of("n", n, "t", t, "ruta", ruta, "previo", previo));
            n = t.vecino(n);
            nombres.addFirst(n.nombre());
        }
        pasos.evaluar("ruta.resultado", "costos[" + destino + "] = " + costos.get(destino)
                + " " + unidad + "; ruta.size() = " + ruta.size(), Map.of("origen", origen, "destino", destino,
                        "costos (" + unidad + ")", costos, "previo", previo, "ruta", ruta, "nombres", nombres));
        long metros = ruta.stream().mapToLong(Tramo::metros).sum();
        long centavos = ruta.stream().mapToLong(Tramo::centavos).sum();
        String nombreRuta = ponderacion() == PesoRuta.PEAJE ? "Ruta más barata" : "Ruta mínima";
        String tramos = ruta.size() + (ruta.size() == 1 ? " tramo" : " tramos");
        String resumen = nombreRuta + " · " + RedCarretera.km(metros) + " · " + tramos; // @traza ruta.resultado
        pasos.valor("Distancia al destino", RedCarretera.km(metros));
        pasos.valor("Peaje total", RedCarretera.moneda(centavos));
        pasos.agregar(List.copyOf(ruta), destino, null, String.join(" → ", nombres));
        return pasos.resultado(resumen, metros);
    }

    /** Determina costos y predecesores para reconstruir el camino hasta el destino. */
    abstract void buscar(RedCarretera red, Nodo origen, Nodo destino, Map<Nodo, Long> costos,
                         Map<Nodo, Tramo> previo, RegistroPasos pasos);
}
