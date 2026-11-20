package pruebas;

import com.itson.presentacion.Presentacion;
import implementaciones.AlgoritmosRutas;

/** Abre el atlas de San Luis Potosí. El menú académico de consola admite la opción --consola. */
public final class Rutas_00000252825_00000252411_262738 {
    /** La aplicación se inicia desde el método estático main. */
    private Rutas_00000252825_00000252411_262738() {}

    /** Crea el controlador, precarga el grafo y atiende el menú hasta la opción Salir.
     * @param args sin opciones o --atlas para el mapa, o --consola para el menú de terminal
     */
    public static void main(String[] args) {
        if (args.length == 0 || args.length == 1 && args[0].equals("--atlas")) {
            Presentacion.main(new String[0]);
            return;
        }
        if (args.length > 1 || args.length == 1 && !args[0].equals("--consola")) {
            System.err.println("Uso: java -jar \"Proyecto Aplicacion de Grafos.jar\" [--consola | --atlas]");
            return;
        }
        AlgoritmosRutas rutas = new AlgoritmosRutas();
        rutas.precargar();
        rutas.atenderConsola();
    }
}
