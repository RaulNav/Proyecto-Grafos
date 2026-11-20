package implementaciones;

import com.itson.algoritmos.RutasEntreCiudades;
import java.io.Console;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.function.Consumer;
import java.util.function.Function;

/** Aplicación de rutas con el menú de la consigna. Añade la interacción con el usuario
 * a las consultas y ediciones de {@link RutasEntreCiudades}, implementadas en el módulo Algoritmos. */
public final class AlgoritmosRutas extends RutasEntreCiudades {
    public static final List<String> OPCIONES = List.of("Agregar una ciudad", "Registrar una colindancia",
            "Modificar distancia o peaje", "Consultar la ruta más corta", "Consultar la ruta más barata",
            "Listar ciudades y colindancias", "Eliminar una colindancia", "Eliminar una ciudad", "Salir");
    public static final String DATOS_INICIALES = "Red de Sonora · 10 ciudades iniciales. "
            + "Las seis colindancias de la figura 1 usan los valores del ejercicio. Las cuatro adicionales usan valores didácticos.";

    private final Function<String, String> leer;
    private final Consumer<String> mostrar;

    /** Crea la aplicación con entrada y salida estándar y ambos grafos vacíos. */
    public AlgoritmosRutas() { this(lectorConsola(), System.out::println); }

    /** Recibe el lector de opciones y la salida del menú académico. */
    public AlgoritmosRutas(Function<String, String> leer, Consumer<String> mostrar) {
        this.leer = leer;
        this.mostrar = mostrar;
    }

    /** Lee mediante la consola del sistema o, en un IDE o tubería, por líneas UTF-8. */
    private static Function<String, String> lectorConsola() {
        Console terminal = System.console();
        if (terminal != null) return pregunta -> terminal.readLine("%s ", pregunta);
        var entrada = new Scanner(System.in, StandardCharsets.UTF_8);
        return pregunta -> {
            System.out.println(pregunta);
            return entrada.hasNextLine() ? entrada.nextLine() : null;
        };
    }

    /** Muestra las nueve opciones y devuelve la selección introducida por el usuario. */
    public int menu() {
        var texto = new StringBuilder();
        for (int i = 0; i < OPCIONES.size(); i++)
            texto.append(i + 1).append(") ").append(OPCIONES.get(i)).append(System.lineSeparator());
        mostrar.accept(texto.toString().stripTrailing());
        String opcion = pedir("Elige una opción del 1 al 9:");
        if (!opcion.matches("[1-9]")) throw new IllegalArgumentException("Escribe un número del 1 al 9.");
        return Integer.parseInt(opcion);
    }

    /** Repite el menú hasta salir o alcanzar el final de la entrada. */
    public void atenderConsola() {
        mostrar.accept("Proyecto Aplicacion de Grafos");
        mostrar.accept(DATOS_INICIALES);
        while (true) {
            try {
                int opcion = menu();
                if (opcion == 9) return;
                ejecutarOpcion(opcion);
            } catch (IllegalArgumentException ex) {
                mostrar.accept(ex.getMessage());
            } catch (NoSuchElementException fin) {
                return;
            }
        }
    }

    /** Solicita los datos de la operación elegida y muestra su resultado. */
    public void ejecutarOpcion(int opcion) {
        switch (opcion) {
            case 1 -> {
                agregarCiudad(pedir("Nombre de la ciudad que deseas registrar:"));
                mostrar.accept("Ciudad registrada.");
            }
            case 2, 3 -> editarColindancia(opcion == 3);
            case 4, 5 -> consultarRuta(opcion == 5);
            case 6 -> listar();
            case 7 -> {
                eliminarColindancia(pedir("Primera ciudad:"), pedir("Segunda ciudad:"));
                mostrar.accept("Colindancia eliminada.");
            }
            case 8 -> {
                eliminarCiudad(pedir("Ciudad que deseas eliminar:"));
                mostrar.accept("Ciudad eliminada.");
            }
            default -> throw new IllegalArgumentException("Selecciona una operación del 1 al 8.");
        }
    }

    /** Lee una línea completa y distingue una respuesta vacía de la cancelación. */
    private String pedir(String pregunta) {
        String respuesta = leer.apply(pregunta);
        if (respuesta == null) throw new NoSuchElementException("Fin de la entrada.");
        return respuesta.strip();
    }

    /** Convierte una medida decimal sin redondear y acepta coma o punto decimal. */
    private BigDecimal cantidad(String pregunta, boolean opcional) {
        String valor = pedir(pregunta);
        if (opcional && valor.isEmpty()) return null;
        if (!valor.matches("-?[0-9]+([.,][0-9]+)?")) throw new IllegalArgumentException("Escribe una cantidad numérica.");
        return new BigDecimal(valor.replace(',', '.'));
    }

    /** Recoge todos los valores antes de insertar o actualizar la colindancia. */
    private void editarColindancia(boolean modificar) {
        String a = pedir("Primera ciudad:"), b = pedir("Segunda ciudad:");
        String instruccion = modificar ? " (Enter conserva el valor actual)" : "";
        BigDecimal km = cantidad("Distancia en km" + instruccion + ":", modificar);
        BigDecimal pesos = cantidad("Peaje en pesos" + instruccion + ":", modificar);
        if (modificar) modificar(a, b, km, pesos);
        else registrar(a, b, km, pesos);
        mostrar.accept(modificar ? "Colindancia modificada." : "Colindancia registrada.");
    }

    /** Ejecuta el criterio solicitado e informa el itinerario y las dos sumas. */
    private void consultarRuta(boolean barata) {
        String a = pedir("Ciudad de origen:"), b = pedir("Ciudad de destino:");
        var ruta = barata ? bellmanFord(a, b) : dijkstra(a, b);
        if (ruta.isEmpty()) {
            mostrar.accept("Sin ruta entre " + a + " y " + b + ".");
            return;
        }
        var r = ruta.orElseThrow();
        mostrar.accept((barata ? "Ruta más barata: " : "Ruta más corta: ") + String.join(" → ", r.ciudades())
                + "\nDistancia: " + decimal(r.kilometros()) + " km\nPeaje: " + decimal(r.pesos()) + " pesos");
    }

    /** Lista también las ciudades aisladas y los tramos cuyo peaje vale cero. */
    private void listar() {
        var ciudades = ciudades();
        var texto = new StringBuilder("Ciudades registradas: ").append(ciudades.size());
        for (String ciudad : ciudades) {
            texto.append("\n").append(ciudad);
            var vecinos = colindancias(ciudad);
            if (vecinos.isEmpty()) texto.append("\n  Sin colindancias.");
            for (var v : vecinos) texto.append("\n  Colinda con ").append(v.ciudad()).append(" · ")
                    .append(decimal(v.kilometros())).append(" km · ").append(decimal(v.pesos())).append(" pesos");
        }
        mostrar.accept(texto.toString());
    }

    /** Presenta la cantidad sin notación científica ni ceros decimales sobrantes. */
    private static String decimal(BigDecimal valor) { return valor.stripTrailingZeros().toPlainString(); }
}
