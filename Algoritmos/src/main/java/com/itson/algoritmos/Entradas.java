package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera.Nodo;

/** Nodos que admite un algoritmo al ejecutarse sobre la red. */
public enum Entradas {
    SIN_NODOS, COMPONENTE_OPCIONAL, ORIGEN, ORIGEN_Y_DESTINO;

    /** Indica si se eligieron los nodos necesarios para este tipo de ejecución. */
    public boolean completas(Nodo origen, Nodo destino) {
        return switch (this) {
            case SIN_NODOS, COMPONENTE_OPCIONAL -> true;
            case ORIGEN -> origen != null;
            case ORIGEN_Y_DESTINO -> origen != null && destino != null;
        };
    }
}
