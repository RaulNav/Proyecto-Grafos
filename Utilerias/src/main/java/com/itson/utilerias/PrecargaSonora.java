package com.itson.utilerias;

import java.util.List;

/** Datos del ejercicio de Sonora. Las primeras seis colindancias proceden de la figura 1.
 * Las cuatro restantes son datos didácticos editables para completar las diez ciudades. */
public final class PrecargaSonora {
    /** Una colindancia no dirigida, con distancia en km y peaje en pesos mexicanos. */
    public record Colindancia(String origen, String destino, int kilometros, int pesos) {}

    public static final List<String> CIUDADES = List.of("Obregón", "Navojoa", "Empalme", "Guaymas",
            "San Carlos", "Hermosillo", "Huatabampo", "Santa Ana", "Magdalena de Kino", "Nogales");

    public static final List<Colindancia> TRAMOS = List.of(
            new Colindancia("Obregón", "Navojoa", 70, 80),
            new Colindancia("Obregón", "Empalme", 110, 70),
            new Colindancia("Empalme", "Guaymas", 13, 0),
            new Colindancia("Empalme", "Hermosillo", 139, 85),
            new Colindancia("Guaymas", "Hermosillo", 135, 75),
            new Colindancia("Guaymas", "San Carlos", 20, 0),
            new Colindancia("Navojoa", "Huatabampo", 39, 0),
            new Colindancia("Hermosillo", "Santa Ana", 165, 100),
            new Colindancia("Santa Ana", "Magdalena de Kino", 21, 0),
            new Colindancia("Magdalena de Kino", "Nogales", 88, 70));

    /** Agrupa únicamente los datos iniciales de la aplicación de rutas. */
    private PrecargaSonora() {}
}
