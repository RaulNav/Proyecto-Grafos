package com.itson.utilerias;

import java.math.BigDecimal;
import java.util.List;

/** Grafo no dirigido entre localidades, con recorridos medidos en ambos sentidos. */
public final class RedCarretera {
    /** Coordenadas geográficas en grados de longitud y latitud. */
    public record Punto(double lon, double lat) {}
    /** Entidad del atlas que admite selección desde el catálogo o el mapa. */
    public sealed interface Elemento permits Nodo, Ruta, Tramo {}

    /** Localidad con su nombre, ubicación, tipo y datos de población. */
    public record Nodo(String nombre, String tipo, Punto punto, int prioridad, int poblacion) implements Elemento {
        /** {@inheritDoc} */
        @Override public String toString() { return nombre; }
    }

    /** Corredor identificado por clave de carretera y color de representación. */
    public record Ruta(String clave, String nombre, int colorRgb) implements Elemento {
        /** Indica si la clave del corredor corresponde a una carretera de cuota. */
        public boolean cuota() { return clave.endsWith("D"); }
        /** Forma el identificador del corredor con el prefijo MEX. */
        public String codigo() { return clave.isEmpty() ? nombre : "MEX " + clave; }
    }

    /** Conexión entre dos localidades con recorridos medidos en los dos sentidos. */
    public record Tramo(Nodo origen, Nodo destino, List<Ruta> rutas, List<Punto> trazado,
                        int idaMetros, int vueltaMetros, String referenciaSICT, int metros, int centavos) implements Elemento {
        /** Conserva la media de ida y vuelta al décimo de kilómetro para las mediciones del atlas. */
        public Tramo(Nodo origen, Nodo destino, List<Ruta> rutas, List<Punto> trazado,
                     int idaMetros, int vueltaMetros, String referenciaSICT) {
            this(origen, destino, rutas, trazado, idaMetros, vueltaMetros, referenciaSICT,
                    (int) (Math.round(((long) idaMetros + vueltaMetros) / 200.0) * 100), 0);
        }
        /** Conserva copias de los corredores y del trazado geográfico. */
        public Tramo {
            rutas = List.copyOf(rutas);
            trazado = List.copyOf(trazado);
            if (metros < 0 || centavos < 0) throw new IllegalArgumentException("Los pesos deben ser positivos o cero.");
        }

        /** Forma la identificación de las carreteras que comparten el tramo. */
        public String codigo() {
            if (rutas.size() == 1) return rutas.getFirst().codigo();
            return "MEX " + String.join(" / ", rutas.stream().map(Ruta::clave).toList());
        }

        /** Obtiene el extremo opuesto de un tramo incidente. */
        public Nodo vecino(Nodo desde) {
            if (origen.equals(desde)) return destino;
            if (destino.equals(desde)) return origen;
            throw new IllegalArgumentException("El nodo no pertenece al tramo");
        }

        /** Formatea el peaje para un automóvil en pesos mexicanos. */
        public String peaje() { return moneda(centavos); }
        /** Formatea la distancia simétrica en kilómetros. */
        public String peso() { return km(metros()); }
        /** Indica si alguno de sus corredores es de cuota. */
        public boolean cuota() { return rutas.stream().anyMatch(Ruta::cuota); }
    }

    private final List<Ruta> rutas;
    private final List<Nodo> nodos;
    private final List<Tramo> tramos;
    private final List<Punto> contorno;
    private final Adyacencias adyacencias;

    /** Fija el catálogo, las geometrías y el índice de conexiones de la red. */
    public RedCarretera(List<Nodo> nodos, List<Tramo> tramos, List<Ruta> rutas, List<Punto> contorno) {
        this.nodos = List.copyOf(nodos);
        this.tramos = List.copyOf(tramos);
        this.rutas = List.copyOf(rutas);
        this.contorno = List.copyOf(contorno);
        adyacencias = new Adyacencias(this.nodos, this.tramos);
    }

    /** Devuelve las localidades del atlas en orden de registro. */
    public List<Nodo> nodos() { return nodos; }
    /** Devuelve el catálogo de corredores carreteros. */
    public List<Ruta> rutas() { return rutas; }
    /** Devuelve las conexiones físicas de la red. */
    public List<Tramo> tramos() { return tramos; }
    /** Devuelve los puntos que delimitan el estado. */
    public List<Punto> contorno() { return contorno; }
    /** Devuelve las conexiones agrupadas por vértice y por par. */
    public Adyacencias adyacencias() { return adyacencias; }

    /** Consulta los tramos incidentes de una localidad. */
    public List<Tramo> conexiones(Nodo nodo) {
        return adyacencias.conexiones(nodo);
    }

    /** Filtra los tramos que pertenecen al corredor indicado. */
    public List<Tramo> tramosDe(Ruta ruta) {
        return tramos.stream().filter(t -> t.rutas().contains(ruta)).toList();
    }

    /** Convierte centavos a pesos sin usar aritmética de punto flotante. */
    public static String moneda(long centavos) { return "$" + BigDecimal.valueOf(centavos, 2).toPlainString(); }

    /** Convierte metros a un rótulo en kilómetros con precisión decimal. */
    public static String km(long metros) {
        return BigDecimal.valueOf(metros, 3).stripTrailingZeros().toPlainString() + " km";
    }
}
