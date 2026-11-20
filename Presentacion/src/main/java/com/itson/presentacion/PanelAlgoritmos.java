package com.itson.presentacion;

import com.itson.algoritmos.AlgoritmoGrafo;
import com.itson.algoritmos.CatalogoAlgoritmos;
import com.itson.algoritmos.Entradas;
import com.itson.algoritmos.Paso;
import com.itson.algoritmos.Resultado;
import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import java.awt.*;
import java.util.Comparator;
import java.util.function.BiConsumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Gestiona las entradas y la reproducción del historial del algoritmo seleccionado. */
final class PanelAlgoritmos extends JPanel {
    private RedCarretera red;
    private final MapaRed mapa;
    private final PanelReporte reporte;
    private final BiConsumer<String,String> detalle;
    private final JComboBox<AlgoritmoGrafo> metodo = new JComboBox<>(
            CatalogoAlgoritmos.DISPONIBLES.toArray(AlgoritmoGrafo[]::new));
    private final JComboBox<Nodo> origen, destino;
    private final JLabel rotuloOrigen = new JLabel();
    private final JPanel filaOrigen;
    private final JPanel filaDestino;
    private final JLabel ayuda = new JLabel();
    private final JButton ejecutar = Presentacion.boton("Ejecutar", "Ejecutar el algoritmo seleccionado");
    private final JButton anterior = Presentacion.boton("‹", "Paso anterior");
    private final JButton avanzar = Presentacion.boton("›", "Paso siguiente");
    private final JButton reproducir = Presentacion.boton("Reproducir", "Reproducir o pausar los pasos");
    private final JButton finaliza = Presentacion.boton("Final", "Saltar al resultado final");
    private final JLabel contador = new JLabel("Pasos");
    private final DefaultListModel<Paso> historial = new DefaultListModel<>();
    private final JList<Paso> pasos = new JList<>(historial);
    private final Timer reloj = new Timer(650, e -> irA(pasos.getSelectedIndex()+1));
    private Resultado resultado;
    private boolean ajustando;

    /** Conecta los selectores y los controles de reproducción con el mapa y el reporte. */
    PanelAlgoritmos(RedCarretera red, MapaRed mapa, PanelReporte reporte, BiConsumer<String,String> detalle) {
        super(new BorderLayout(0, 9));
        this.mapa = mapa;
        this.reporte = reporte;
        this.detalle = detalle;
        this.red = red;
        setBackground(Presentacion.BLANCO);
        setBorder(new EmptyBorder(14, 14, 8, 14));
        var form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        origen = selector(red, true);
        destino = selector(red, false);
        form.add(campo(new JLabel("Algoritmo"),metodo));
        filaOrigen = campo(rotuloOrigen, origen);
        form.add(filaOrigen);
        filaDestino = campo(new JLabel("B · Destino"),destino);
        form.add(filaDestino);
        ayuda.setFont(Presentacion.fuente(Font.PLAIN,12));
        ayuda.setForeground(Presentacion.SECUNDARIO);
        ayuda.setAlignmentX(LEFT_ALIGNMENT);
        form.add(ayuda);
        form.add(Box.createVerticalStrut(8));
        ejecutar.setBackground(Presentacion.PINO);
        ejecutar.setForeground(Color.WHITE);
        ejecutar.setAlignmentX(LEFT_ALIGNMENT);
        ejecutar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        form.add(ejecutar);
        form.add(Box.createVerticalStrut(12));
        var controles = new JPanel(new BorderLayout());
        controles.setOpaque(false);
        controles.setAlignmentX(LEFT_ALIGNMENT);
        contador.setFont(Presentacion.fuente(Font.BOLD,13));
        controles.add(contador,BorderLayout.NORTH);
        var acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 3));
        acciones.setOpaque(false);
        for (JButton b : new JButton[]{anterior,reproducir,avanzar,finaliza}) acciones.add(b);
        controles.add(acciones,BorderLayout.CENTER);
        form.add(controles);
        add(form, BorderLayout.NORTH);

        pasos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        pasos.setFont(Presentacion.fuente(Font.PLAIN,12));
        pasos.setFixedCellHeight(27);
        pasos.setSelectionBackground(new Color(0xDCEBE0));
        pasos.setSelectionForeground(Presentacion.PINO);
        pasos.setCellRenderer(new DefaultListCellRenderer() {
            /** {@inheritDoc} */
            @Override public Component getListCellRendererComponent(JList<?> l,Object v,int i,boolean sel,boolean foco) {
                super.getListCellRendererComponent(l,(i+1) + ".  " + v,i,sel,foco);
                setToolTipText(v.toString());
                return this;
            }
        });
        var scroll = new JScrollPane(pasos);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(Presentacion.BLANCO);
        add(scroll, BorderLayout.CENTER);
        pasos.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !ajustando && pasos.getSelectedIndex() >= 0) {
                reloj.stop();
                dibujar();
            }
        });
        metodo.addActionListener(e -> configurar());
        origen.addActionListener(e -> { if (!ajustando) invalidarResultado(); });
        destino.addActionListener(e -> { if (!ajustando) invalidarResultado(); });
        ejecutar.addActionListener(e -> calcular());
        anterior.addActionListener(e -> { reloj.stop(); irA(pasos.getSelectedIndex()-1); });
        avanzar.addActionListener(e -> { reloj.stop(); irA(pasos.getSelectedIndex()+1); });
        finaliza.addActionListener(e -> { reloj.stop(); irA(historial.size()-1); });
        reproducir.addActionListener(e -> {
            if (reloj.isRunning()) reloj.stop();
            else {
                if (pasos.getSelectedIndex() == historial.size()-1) irA(0);
                reloj.start();
            }
            actualizarControles();
        });
        configurar();
    }

    /** Agrupa el nombre de un parámetro y su selector en el formulario. */
    private JPanel campo(JLabel nombre, JComboBox<?> selector) {
        var p = new JPanel(new BorderLayout(0,3));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setBorder(new EmptyBorder(0,0,8,0));
        nombre.setFont(Presentacion.fuente(Font.BOLD,12));
        nombre.setLabelFor(selector);
        selector.setFont(Presentacion.fuente(Font.PLAIN,13));
        selector.setBackground(Color.WHITE);
        p.add(nombre,BorderLayout.NORTH);
        p.add(selector,BorderLayout.SOUTH);
        return p;
    }

    /** Crea la lista de localidades disponibles como entrada del algoritmo. */
    private JComboBox<Nodo> selector(RedCarretera red, boolean primero) {
        var combo = new JComboBox<Nodo>();
        cargarLocalidades(combo, red, null);
        combo.setMaximumRowCount(16);
        combo.setRenderer(new DefaultListCellRenderer() {
            /** {@inheritDoc} */
            @Override public Component getListCellRendererComponent(JList<?> l,Object v,int i,boolean sel,boolean foco) {
                String rotulo = v == null ? (primero && elegido().entradas() == Entradas.COMPONENTE_OPCIONAL
                        ? "Toda la red" : "Selecciona una localidad…") : ((Nodo)v).nombre();
                return super.getListCellRendererComponent(l,rotulo,i,sel,foco);
            }
        });
        return combo;
    }

    /** Repuebla un selector y conserva su localidad si sigue en la red. */
    private static void cargarLocalidades(JComboBox<Nodo> combo, RedCarretera red, Nodo anterior) {
        combo.removeAllItems();
        combo.addItem(null);
        red.nodos().stream().sorted(Comparator.comparingInt(Nodo::poblacion).reversed()
                .thenComparing(Nodo::nombre)).forEach(combo::addItem);
        combo.setSelectedItem(anterior != null && red.nodos().contains(anterior) ? anterior : null);
    }

    /** Descarta el historial de la red anterior sin perder la selección del algoritmo. */
    void actualizarRed(RedCarretera nueva) {
        red = nueva;
        ajustando = true;
        cargarLocalidades(origen, red, (Nodo) origen.getSelectedItem());
        cargarLocalidades(destino, red, (Nodo) destino.getSelectedItem());
        ajustando = false;
        invalidarResultado();
        actualizarReporte();
    }

    /** Obtiene el algoritmo seleccionado actualmente. */
    private AlgoritmoGrafo elegido() { return (AlgoritmoGrafo) metodo.getSelectedItem(); }
    /** Obtiene el origen o la componente según las entradas del algoritmo. */
    private Nodo a() { return elegido().entradas() == Entradas.SIN_NODOS ? null : (Nodo) origen.getSelectedItem(); }
    /** Obtiene el destino cuando lo requiere el cálculo. */
    private Nodo b() { return elegido().entradas() == Entradas.ORIGEN_Y_DESTINO ? (Nodo) destino.getSelectedItem() : null; }

    /** Ajusta los campos y la ayuda al algoritmo seleccionado. */
    private void configurar() {
        Entradas entradas = elegido().entradas();
        rotuloOrigen.setText(entradas == Entradas.COMPONENTE_OPCIONAL ? "Componente (opcional)" : "A · Localidad inicial");
        filaOrigen.setVisible(entradas != Entradas.SIN_NODOS);
        filaDestino.setVisible(entradas == Entradas.ORIGEN_Y_DESTINO);
        if (entradas == Entradas.COMPONENTE_OPCIONAL) {
            ajustando = true;
            origen.setSelectedIndex(0);
            ajustando = false;
        }
        String instruccion = switch (entradas) {
            case ORIGEN_Y_DESTINO -> "Elige A y B en las listas o en el mapa.";
            case ORIGEN -> "Elige la localidad inicial en la lista o el mapa.";
            case COMPONENTE_OPCIONAL -> "Elige toda la red o selecciona una localidad.";
            case SIN_NODOS -> "El algoritmo se ejecuta sobre toda la red.";
        };
        ayuda.setText("<html>" + instruccion + "</html>");
        invalidarResultado();
        revalidate();
    }

    /** Usa la localidad seleccionada para completar origen o destino. */
    void elegirEnMapa(Nodo n) {
        Entradas entradas = elegido().entradas();
        if (entradas == Entradas.SIN_NODOS) return;
        if (entradas == Entradas.ORIGEN_Y_DESTINO && a() != null && b() == null) destino.setSelectedItem(n);
        else {
            ajustando = true;
            if (entradas == Entradas.ORIGEN_Y_DESTINO) destino.setSelectedIndex(0);
            origen.setSelectedItem(n);
            ajustando = false;
            invalidarResultado();
        }
    }

    /** Descarta el historial que corresponde a las entradas anteriores. */
    private void invalidarResultado() {
        reloj.stop();
        resultado = null;
        historial.clear();
        dibujar();
    }

    /** Detiene la reproducción en el paso visible. */
    void pausar() {
        reloj.stop();
        actualizarControles();
    }

    /** Ejecuta el algoritmo y comienza a mostrar su historial. */
    private void calcular() {
        reloj.stop();
        resultado = elegido().ejecutar(red, a(), b());
        historial.clear();
        historial.addAll(resultado.pasos());
        reloj.start();
        irA(0);
    }

    /** Activa un paso válido y actualiza las vistas asociadas. */
    private void irA(int i) {
        if (resultado == null || i < 0 || i >= historial.size()) return;
        if (i == historial.size()-1) reloj.stop();
        ajustando = true;
        pasos.setSelectedIndex(i);
        pasos.ensureIndexIsVisible(i);
        ajustando = false;
        dibujar();
        if (i == historial.size()-1) mapa.encuadrarDestacados();
    }

    /** Pausa el avance automático y navega al paso indicado. */
    void seleccionarPaso(int indice) {
        reloj.stop();
        irA(indice);
    }

    /** Envía al reporte las entradas y el índice actuales. */
    void actualizarReporte() {
        reporte.mostrar(elegido(), a(), b(), resultado, pasos.getSelectedIndex());
    }

    /** Habilita las acciones que admite el estado de la ejecución. */
    private void actualizarControles() {
        int i = pasos.getSelectedIndex();
        boolean listo = resultado != null && i >= 0;
        ejecutar.setEnabled(elegido().entradas().completas(a(), b()));
        anterior.setEnabled(listo && i>0);
        avanzar.setEnabled(listo && i<historial.size()-1);
        finaliza.setEnabled(avanzar.isEnabled());
        reproducir.setEnabled(listo && historial.size() > 1);
        reproducir.setText(reloj.isRunning() ? "Pausar" : "Reproducir");
        contador.setText(listo ? "Paso " + (i+1) + " de " + historial.size() : "Pasos");
    }

    /** Sincroniza mapa, reporte y detalle inferior con la selección. */
    void dibujar() {
        actualizarControles();
        if (reporte.isVisible()) actualizarReporte();
        Paso p = pasos.getSelectedValue();
        boolean ultimo = p != null && pasos.getSelectedIndex() == historial.size() - 1;
        mapa.mostrarPaso(a(), b(), p, ultimo ? resultado : null);
        if (p == null) {
            detalle.accept(elegido().nombre(), elegido().descripcion());
        } else {
            String titulo = ultimo ? resultado.resumen() : elegido().nombre() + " · " + contador.getText();
            String info = p.descripcion();
            if (ultimo && p.variables().containsKey("Peaje total")) info += "   ·   Peaje total " + p.variables().get("Peaje total") + " MXN";
            if (ultimo && info.equals(titulo)) info = "Los tramos del resultado aparecen en verde.";
            detalle.accept(titulo,info);
        }
    }
}
