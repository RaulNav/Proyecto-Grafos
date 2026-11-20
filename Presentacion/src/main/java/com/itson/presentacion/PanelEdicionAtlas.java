package com.itson.presentacion;

import com.itson.utilerias.EdicionAtlas;
import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Herramientas de edición que actúan sobre la misma instantánea que el mapa y los algoritmos. */
final class PanelEdicionAtlas extends JPanel {
    private final Supplier<RedCarretera> actual;
    private final Consumer<RedCarretera> guardar;
    private final MapaRed mapa;
    private final JLabel estado = new JLabel();
    private Elemento seleccionado;

    /** Conecta los formularios de edición con el mapa visible. */
    PanelEdicionAtlas(Supplier<RedCarretera> actual, Consumer<RedCarretera> guardar, MapaRed mapa) {
        this.actual = actual;
        this.guardar = guardar;
        this.mapa = mapa;
        setBackground(Presentacion.BLANCO);
        setBorder(new EmptyBorder(18, 14, 12, 14));
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        grupo("Localidades");
        accion("Agregar localidad", this::ubicarLocalidad);
        accion("Eliminar localidad", this::eliminarLocalidad);
        add(Box.createVerticalStrut(14));
        grupo("Colindancias");
        accion("Registrar tramo", this::agregarTramo);
        accion("Modificar distancia o peaje", () -> editarTramo(false));
        accion("Eliminar tramo", () -> editarTramo(true));
        add(Box.createVerticalStrut(12));
        estado.setFont(Presentacion.fuente(Font.PLAIN, 12));
        add(estado);
        indicar("Selecciona una localidad o un tramo en el mapa.");
    }

    /** Añade la cabecera de un grupo de operaciones. */
    private void grupo(String texto) {
        var rotulo = new JLabel(texto);
        rotulo.setFont(Presentacion.fuente(Font.BOLD, 16));
        add(rotulo);
        add(Box.createVerticalStrut(5));
    }

    /** Cancela una ubicación pendiente antes de iniciar otra operación. */
    private void accion(String texto, Runnable operacion) {
        var boton = Presentacion.boton(texto, texto);
        boton.setAlignmentX(LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        boton.addActionListener(e -> {
            mapa.elegirUbicacion(null);
            indicar("");
            try { operacion.run(); }
            catch (IllegalArgumentException ex) { indicar(ex.getMessage()); }
        });
        add(boton);
        add(Box.createVerticalStrut(4));
    }

    /** Muestra el estado de la operación dentro de la barra lateral. */
    private void indicar(String mensaje) {
        estado.setText("<html>" + PanelReporte.html(mensaje) + "</html>");
    }

    /** Recuerda el elemento pulsado para preseleccionarlo en los formularios. */
    void seleccionar(Elemento elemento) {
        seleccionado = elemento;
        if (elemento instanceof Nodo n) indicar(n.nombre());
        else if (elemento instanceof Tramo t) indicar(t.origen() + " ↔ " + t.destino() + " · " + t.codigo());
        else indicar("Selecciona una localidad o un tramo en el mapa.");
    }

    /** Selecciona las coordenadas directamente sobre el contorno de San Luis Potosí. */
    private void ubicarLocalidad() {
        indicar("Haz clic dentro de San Luis Potosí para ubicar la localidad.");
        mapa.elegirUbicacion(p -> {
            String nombre = JOptionPane.showInputDialog(this, "Nombre de la localidad:");
            if (nombre == null) { indicar("Registro cancelado."); return; }
            try { aplicar(EdicionAtlas.agregarCiudad(actual.get(), nombre, p), "Localidad registrada."); }
            catch (IllegalArgumentException ex) { indicar(ex.getMessage()); }
        });
    }

    /** Publica la nueva instantánea únicamente después de validar la edición. */
    private void aplicar(RedCarretera nueva, String mensaje) {
        seleccionado = null;
        guardar.accept(nueva);
        indicar(mensaje);
    }

    /** Crea un selector de localidades ordenado por nombre. */
    private JComboBox<Nodo> localidades() {
        var nodos = actual.get().nodos().stream().sorted(Comparator.comparing(Nodo::nombre)).toArray(Nodo[]::new);
        var combo = new JComboBox<>(nodos);
        if (seleccionado instanceof Nodo n) combo.setSelectedItem(n);
        return combo;
    }

    /** Pide confirmación antes de eliminar la localidad y sus conexiones incidentes. */
    private void eliminarLocalidad() {
        var opcion = localidades();
        if (opcion.getItemCount() == 0) { indicar("La red está vacía."); return; }
        if (!confirmar("Eliminar localidad", "Se eliminarán también sus tramos.", opcion)) return;
        aplicar(EdicionAtlas.eliminarCiudad(actual.get(), (Nodo) opcion.getSelectedItem()), "Localidad eliminada.");
    }

    /** Solicita extremos y los dos pesos que emplearán las consultas de ruta. */
    private void agregarTramo() {
        var a = localidades();
        var b = localidades();
        if (a.getItemCount() < 2) { indicar("Se necesitan dos localidades para registrar un tramo."); return; }
        b.setSelectedIndex(a.getSelectedIndex() == 0 ? 1 : 0);
        var km = new JTextField(12);
        var pesos = new JTextField("0");
        if (!confirmar("Registrar tramo", "Origen", a, "Destino", b, "Distancia (km)", km, "Peaje (MXN)", pesos)) return;
        aplicar(EdicionAtlas.agregarTramo(actual.get(), (Nodo) a.getSelectedItem(), (Nodo) b.getSelectedItem(),
                numero(km), numero(pesos)), "Tramo registrado.");
    }

    /** Muestra los corredores paralelos como tramos distintos al modificar o eliminar. */
    private void editarTramo(boolean eliminar) {
        var red = actual.get();
        if (red.tramos().isEmpty()) { indicar("La red está sin tramos."); return; }
        var tramos = new JComboBox<>(red.tramos().toArray(Tramo[]::new));
        tramos.setRenderer(new DefaultListCellRenderer() {
            /** {@inheritDoc} */
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean foco) {
                super.getListCellRendererComponent(l, v, i, sel, foco);
                if (v instanceof Tramo t) setText(t.origen() + " ↔ " + t.destino() + " · " + t.codigo());
                return this;
            }
        });
        if (seleccionado instanceof Tramo t) tramos.setSelectedItem(t);
        var km = new JTextField();
        var pesos = new JTextField();
        Runnable cargar = () -> {
            var t = (Tramo) tramos.getSelectedItem();
            km.setText(BigDecimal.valueOf(t.metros(), 3).stripTrailingZeros().toPlainString());
            pesos.setText(BigDecimal.valueOf(t.centavos(), 2).toPlainString());
        };
        cargar.run();
        tramos.addActionListener(e -> cargar.run());
        boolean aceptar = eliminar ? confirmar("Eliminar tramo", "Se eliminará la conexión seleccionada.", tramos)
                : confirmar("Modificar tramo", "Tramo", tramos, "Distancia (km)", km, "Peaje (MXN)", pesos);
        if (!aceptar) return;
        var t = (Tramo) tramos.getSelectedItem();
        if (eliminar) aplicar(EdicionAtlas.eliminarTramo(red, t), "Tramo eliminado.");
        else aplicar(EdicionAtlas.modificarTramo(red, t, numero(km), numero(pesos)), "Pesos actualizados.");
    }

    /** Muestra los campos del formulario y distingue aceptar de cancelar. */
    private boolean confirmar(String titulo, Object... campos) {
        return JOptionPane.showConfirmDialog(this, campos, titulo, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    /** Admite coma o punto decimal al capturar kilómetros y pesos. */
    private static BigDecimal numero(JTextField campo) {
        String texto = campo.getText().strip().replace(',', '.');
        if (!texto.matches("[0-9]+(\\.[0-9]+)?")) throw new IllegalArgumentException("Escribe una cantidad numérica válida.");
        return new BigDecimal(texto);
    }
}
