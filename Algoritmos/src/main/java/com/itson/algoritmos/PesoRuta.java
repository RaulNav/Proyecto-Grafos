package com.itson.algoritmos;

import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Tramo;

/** Unidad de trabajo de un algoritmo y conversión para sus reportes. */
public enum PesoRuta {
    DISTANCIA("m", "km"), PEAJE("centavos", "MXN");

    private final String unidad, unidadVisible;

    /** Asocia la unidad exacta de cálculo con la que se muestra al usuario. */
    PesoRuta(String unidad, String unidadVisible) { this.unidad = unidad; this.unidadVisible = unidadVisible; }
    /** Unidad de los valores almacenados en la tabla de variables. */
    public String unidad() { return unidad; }
    /** Unidad de los valores mostrados en la matriz. */
    public String unidadVisible() { return unidadVisible; }
    /** Peso exacto de la conexión según el criterio elegido. */
    public long valor(Tramo t) { return this == PEAJE ? t.centavos() : t.metros(); }
    /** Expresa el costo acumulado en kilómetros o pesos mexicanos. */
    public String formato(long valor) { return this == PEAJE ? RedCarretera.moneda(valor) : RedCarretera.km(valor); }
}
