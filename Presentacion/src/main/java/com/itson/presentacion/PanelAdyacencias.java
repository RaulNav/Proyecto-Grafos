package com.itson.presentacion;

import com.itson.algoritmos.AlgoritmoGrafo;
import com.itson.algoritmos.Paso;
import com.itson.algoritmos.PesoRuta;
import com.itson.algoritmos.Resultado;
import com.itson.utilerias.Adyacencias;
import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import com.itson.utilerias.RedCarretera.Tramo;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;

/** Matriz y lista del mismo grafo ponderado, sincronizadas con el historial del mapa. */
final class PanelAdyacencias extends JPanel {
    /** Tipo de modificación de una conexión y color asociado en el reporte. */
    private enum Cambio {
        ALTA("Incorporado", 0xD3ECDD), BAJA("Retirado", 0xF8DBD5),
        REEMPLAZO("Reemplazado", 0xDFDFF5), EXAMEN("Examinado", 0xF9E9BE);
        final String texto;
        final Color fondo;
        /** Asocia la etiqueta del cambio con su color de resaltado. */
        Cambio(String texto, int rgb) { this.texto = texto; fondo = new Color(rgb); }
    }

    private final RedCarretera red;
    private final List<Nodo> nodos;
    private final Map<Nodo, Integer> indices = new HashMap<>();
    private final Map<Point, Cambio> marcas = new LinkedHashMap<>();
    private final JLabel tituloMatriz = new JLabel();
    private final JLabel titulo = new JLabel(), posicion = new JLabel(), dimension = new JLabel();
    private final JToggleButton completa = new JToggleButton("Red completa"), parcial = new JToggleButton("Tramos del paso");
    private final JSlider cursor = new JSlider();
    private final JTextArea novedades = new JTextArea(3, 10);
    private final JTable matriz, lista;
    private final String[] vecinos;
    private final CeldaVecinos celdaVecinos = new CeldaVecinos();
    private Adyacencias adyacencias;
    private AlgoritmoGrafo algoritmo;
    private Resultado resultado;
    private int indice = -1;
    private boolean ajustando, fijarCompleta;

    /** Construye las dos representaciones y conecta su cursor al historial común. */
    PanelAdyacencias(RedCarretera red, IntConsumer elegirPaso) {
        super(new BorderLayout(0, 7));
        this.red = red;
        nodos = red.nodos();
        adyacencias = red.adyacencias();
        vecinos = new String[nodos.size()];
        for (int i = 0; i < nodos.size(); i++) indices.put(nodos.get(i), i);
        setBackground(Presentacion.BLANCO);
        setBorder(new EmptyBorder(8, 10, 8, 10));
        titulo.setFont(Presentacion.fuente(Font.BOLD, 17));
        titulo.setForeground(Presentacion.PINO);
        var cabecera = fila();
        cabecera.add(titulo, BorderLayout.WEST);
        cabecera.add(posicion, BorderLayout.EAST);
        var modos = new JPanel(new GridLayout(1, 2));
        var grupo = new ButtonGroup();
        grupo.add(completa);
        grupo.add(parcial);
        modos.add(completa);
        modos.add(parcial);
        completa.setToolTipText("Ver todas las carreteras de la red de entrada");
        parcial.setToolTipText("Ver las conexiones que aparecen destacadas en el mapa en este paso");
        var opciones = fila();
        opciones.add(modos, BorderLayout.WEST);
        opciones.add(dimension, BorderLayout.EAST);
        var controles = fila();
        controles.add(cabecera, BorderLayout.NORTH);
        controles.add(cursor, BorderLayout.CENTER);
        controles.add(opciones, BorderLayout.SOUTH);
        cursor.setOpaque(false);
        cursor.getAccessibleContext().setAccessibleName("Paso de las adyacencias");
        add(controles, BorderLayout.NORTH);

        matriz = crearMatriz();
        var scrollMatriz = new JScrollPane(matriz);
        var rotulos = new JList<>(nodos.toArray(Nodo[]::new));
        rotulos.setFixedCellHeight(matriz.getRowHeight());
        rotulos.setFixedCellWidth(155);
        rotulos.setSelectionModel(matriz.getSelectionModel());
        rotulos.setCellRenderer(new DefaultListCellRenderer() {
            /** {@inheritDoc} */
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean foco) {
                super.getListCellRendererComponent(l, v, i, sel, foco);
                setText(rotuloNodo(i));
                setToolTipText(v.toString());
                setFont(Presentacion.fuente(Font.PLAIN, 12));
                return this;
            }
        });
        scrollMatriz.setRowHeaderView(rotulos);
        scrollMatriz.setCorner(ScrollPaneConstants.UPPER_LEFT_CORNER, new JLabel("  Localidad"));
        var cuadroMatriz = seccion(tituloMatriz, scrollMatriz, "0 en la diagonal · — sin tramo");

        lista = crearLista();
        lista.setSelectionModel(matriz.getSelectionModel());
        var cuadroLista = seccion(new JLabel("Lista de adyacencia"), new JScrollPane(lista), null);
        var division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, cuadroMatriz, cuadroLista);
        division.setBorder(null);
        division.setResizeWeight(0.55);
        division.setContinuousLayout(true);
        add(division, BorderLayout.CENTER);
        novedades.setEditable(false);
        novedades.setLineWrap(true);
        novedades.setWrapStyleWord(true);
        novedades.setFont(Presentacion.fuente(Font.PLAIN, 13));
        novedades.setBackground(new Color(0xF0F5EF));
        novedades.setBorder(new EmptyBorder(4, 6, 4, 6));
        novedades.getAccessibleContext().setAccessibleName("Cambios respecto al paso anterior");
        add(new JScrollPane(novedades), BorderLayout.SOUTH);
        completa.addActionListener(e -> { fijarCompleta = true; actualizar(); });
        parcial.addActionListener(e -> { fijarCompleta = false; actualizar(); });
        cursor.addChangeListener(e -> {
            if (!ajustando && resultado != null && cursor.getValue() != indice) elegirPaso.accept(cursor.getValue());
        });
        matriz.getSelectionModel().addListSelectionListener(e -> {
            int fila = matriz.getSelectedRow();
            if (fila >= 0 && !e.getValueIsAdjusting()) {
                lista.scrollRectToVisible(lista.getCellRect(fila, 0, true));
                int col = Math.max(0, matriz.getSelectedColumn());
                matriz.scrollRectToVisible(matriz.getCellRect(fila, col, true));
            }
        });
        actualizar();
    }

    /** Selecciona la ejecución y el paso que se representarán. */
    void mostrar(AlgoritmoGrafo elegido, Resultado ejecucion, int paso) {
        if (algoritmo == elegido && resultado == ejecucion && indice == paso) return;
        if (resultado != ejecucion) fijarCompleta = false;
        algoritmo = elegido;
        resultado = ejecucion;
        indice = paso;
        actualizar();
    }

    /** Reconstruye las vistas de la red completa o de los tramos del paso elegido. */
    private void actualizar() {
        boolean hayPaso = resultado != null && indice >= 0;
        boolean mostrarPaso = hayPaso && !fijarCompleta;
        Paso paso = hayPaso ? resultado.pasos().get(indice) : null;
        tituloMatriz.setText("Matriz de adyacencia · " + ponderacion().unidadVisible());
        matriz.getAccessibleContext().setAccessibleName(tituloMatriz.getText());
        titulo.setText(algoritmo == null ? "" : algoritmo.nombre());
        posicion.setText(hayPaso ? "Paso " + (indice + 1) + " de " + resultado.pasos().size() : "Red de entrada");
        ajustando = true;
        cursor.setMaximum(hayPaso ? resultado.pasos().size() - 1 : 0);
        cursor.setValue(Math.max(0, indice));
        cursor.setEnabled(hayPaso && cursor.getMaximum() > 0);
        ajustando = false;
        parcial.setEnabled(hayPaso);
        (mostrarPaso ? parcial : completa).setSelected(true);
        adyacencias = mostrarPaso ? new Adyacencias(nodos, paso.visibles()) : red.adyacencias();
        int tramos = mostrarPaso ? paso.visibles().size() : red.tramos().size();
        dimension.setText(nodos.size() + (nodos.size() == 1 ? " localidad" : " localidades")
                + " · " + tramos + (tramos == 1 ? " tramo" : " tramos"));
        marcas.clear();
        Adyacencias anteriores = null;
        if (mostrarPaso) {
            Paso previo = indice > 0 ? resultado.pasos().get(indice - 1) : null;
            anteriores = new Adyacencias(nodos, previo == null ? List.of() : previo.visibles());
            mostrarCambios(paso, previo, anteriores);
        } else {
            novedades.setText("La red de entrada contiene todos los tramos en ambos sentidos. "
                    + (hayPaso ? "Elige «Tramos del paso» para seguir las conexiones destacadas en el mapa."
                               : "Ejecuta un algoritmo para seguir los cambios paso a paso."));
        }
        novedades.setCaretPosition(0);
        for (int i = 0; i < nodos.size(); i++) {
            Nodo nodo = nodos.get(i);
            var actuales = adyacencias.conexiones(nodo);
            vecinos[i] = describirVecinos(nodo, actuales);
            if (anteriores != null && !anteriores.conexiones(nodo).equals(actuales)) {
                vecinos[i] = "Antes   " + describirVecinos(nodo, anteriores.conexiones(nodo)) + "\nAhora   " + vecinos[i];
            }
        }
        if (!nodos.isEmpty()) {
            ((AbstractTableModel) matriz.getModel()).fireTableRowsUpdated(0, nodos.size() - 1);
            ((AbstractTableModel) lista.getModel()).fireTableRowsUpdated(0, nodos.size() - 1);
        }
        ajustarFilas();
        if (mostrarPaso) enfocar(paso);
        else if (!hayPaso) matriz.clearSelection();
    }

    /** Usa la misma unidad de ponderación que la ejecución mostrada. */
    private PesoRuta ponderacion() { return algoritmo == null ? PesoRuta.DISTANCIA : algoritmo.ponderacion(); }

    /** Formatea el peso de la arista en la unidad activa. */
    private String peso(Tramo t) { return ponderacion().formato(ponderacion().valor(t)); }

    /** Forma la lista de vecinos con el peso de cada tramo incidente. */
    private String describirVecinos(Nodo nodo, List<Tramo> tramos) {
        if (tramos.isEmpty()) return "Sin vecinos";
        return tramos.stream().map(t -> t.vecino(nodo) + " (" + peso(t) + ")").collect(Collectors.joining("  ·  "));
    }

    /** Presenta los pesos de las conexiones paralelas en una celda. */
    private String pesos(List<Tramo> tramos) {
        if (tramos.isEmpty()) return "—";
        return tramos.stream().map(this::peso).collect(Collectors.joining(" / "));
    }

    /** Compara dos pasos y describe los pesos incorporados, retirados o reemplazados. */
    private void mostrarCambios(Paso paso, Paso previo, Adyacencias anteriores) {
        var cambios = paso.cambiosDesde(previo);
        for (Tramo t : cambios.retirados()) marcas.put(par(t), Cambio.BAJA);
        for (Tramo t : cambios.incorporados()) {
            marcas.merge(par(t), Cambio.ALTA, (existente, alta) -> existente == Cambio.ALTA ? alta : Cambio.REEMPLAZO);
        }
        var texto = new StringBuilder(paso.descripcion());
        marcas.forEach((par, cambio) -> {
            Nodo a = nodos.get(par.x), b = nodos.get(par.y);
            texto.append("\n").append(cambio.texto).append(" · ").append(a).append(" ↔ ").append(b)
                    .append(" · ").append(pesos(anteriores.entre(a, b))).append(" → ").append(pesos(adyacencias.entre(a, b)));
        });
        Tramo elegido = paso.elegido();
        if (elegido != null && !paso.visibles().contains(elegido)) {
            marcas.putIfAbsent(par(elegido), Cambio.EXAMEN);
            texto.append("\nExaminado · ").append(elegido.origen()).append(" ↔ ").append(elegido.destino())
                    .append(" · ").append(peso(elegido));
        }
        if (previo != null && cambios.incorporados().isEmpty() && cambios.retirados().isEmpty()) {
            texto.append("\nLas adyacencias coinciden con el paso anterior.");
        }
        novedades.setText(texto.toString());
    }

    /** Obtiene una clave de celda compartida por ambos sentidos de un tramo. */
    private Point par(Tramo t) {
        int a = indices.get(t.origen()), b = indices.get(t.destino());
        return new Point(Math.min(a, b), Math.max(a, b));
    }

    /** Lleva la matriz a la localidad y al tramo activos. */
    private void enfocar(Paso paso) {
        Tramo elegido = paso.elegido();
        Nodo nodo = paso.actual();
        if (nodo == null && elegido != null) nodo = elegido.origen();
        if (nodo == null) {
            matriz.clearSelection();
            return;
        }
        int fila = indices.get(nodo);
        int col = elegido == null || !(nodo.equals(elegido.origen()) || nodo.equals(elegido.destino()))
                ? fila : indices.get(elegido.vecino(nodo));
        matriz.changeSelection(fila, col, false, false);
        matriz.scrollRectToVisible(matriz.getCellRect(fila, col, true));
    }

    /** Configura una tabla simétrica con los pesos de la representación elegida. */
    private JTable crearMatriz() {
        var modelo = new AbstractTableModel() {
            /** {@inheritDoc} */
            public int getRowCount() { return nodos.size(); }
            /** {@inheritDoc} */
            public int getColumnCount() { return nodos.size(); }
            /** {@inheritDoc} */
            public String getColumnName(int col) { return rotuloNodo(col); }
            /** {@inheritDoc} */
            public Object getValueAt(int fila, int col) {
                var tramos = adyacencias.entre(nodos.get(fila), nodos.get(col));
                if (tramos.isEmpty()) return fila == col ? "0" : "—";
                return tramos.stream().map(t -> peso(t).replace(" km", "").replace("$", ""))
                        .collect(Collectors.joining(" / "));
            }
        };
        var tabla = new JTable(modelo) {
            /** {@inheritDoc} */
            @Override public String getToolTipText(MouseEvent e) {
                int fila = rowAtPoint(e.getPoint()), col = columnAtPoint(e.getPoint());
                if (fila < 0 || col < 0) return null;
                var tramos = adyacencias.entre(nodos.get(fila), nodos.get(col));
                String pesos = tramos.isEmpty() ? "sin tramo" : pesos(tramos);
                var cambio = cambio(fila, col);
                return nodos.get(fila) + " ↔ " + nodos.get(col) + " · " + pesos
                        + (cambio == null ? "" : " · " + cambio.texto);
            }
        };
        tabla.setTableHeader(new JTableHeader(tabla.getColumnModel()) {
            /** {@inheritDoc} */
            @Override public String getToolTipText(MouseEvent e) {
                int col = columnAtPoint(e.getPoint());
                return col >= 0 ? rotuloNodo(col) : null;
            }
        });
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tabla.setCellSelectionEnabled(true);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(23);
        tabla.getAccessibleContext().setAccessibleName("Matriz de adyacencia ponderada en kilómetros");
        var fuenteCabecera = tabla.getTableHeader().getFontMetrics(tabla.getTableHeader().getFont());
        for (var columna : java.util.Collections.list(tabla.getColumnModel().getColumns())) {
            int ancho = fuenteCabecera.stringWidth(columna.getHeaderValue().toString()) + 16;
            columna.setPreferredWidth(Math.min(165, Math.max(70, ancho)));
        }
        tabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            /** {@inheritDoc} */
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int i, int j) {
                super.getTableCellRendererComponent(t, v, sel, foco, i, j);
                setHorizontalAlignment(CENTER);
                var marca = cambio(i, j);
                setBackground(marca != null ? marca.fondo : sel ? t.getSelectionBackground() : Presentacion.BLANCO);
                setForeground(marca != null ? Presentacion.PINO : sel ? t.getSelectionForeground() :
                        "—".equals(v) ? Presentacion.SECUNDARIO : Presentacion.PINO);
                setFont(Presentacion.fuente(marca == null ? Font.PLAIN : Font.BOLD, 12));
                return this;
            }
        });
        return tabla;
    }

    /** Busca la marca de modificación correspondiente al par de índices. */
    private Cambio cambio(int fila, int col) { return marcas.get(new Point(Math.min(fila, col), Math.max(fila, col))); }

    /** Construye la tabla que enumera los vecinos de cada localidad. */
    private JTable crearLista() {
        var tabla = new JTable(new AbstractTableModel() {
            /** {@inheritDoc} */
            public int getRowCount() { return nodos.size(); }
            /** {@inheritDoc} */
            public int getColumnCount() { return 2; }
            /** {@inheritDoc} */
            public String getColumnName(int col) { return col == 0 ? "Localidad" : "Vecinos y pesos"; }
            /** {@inheritDoc} */
            public Object getValueAt(int i, int j) { return j == 0 ? rotuloNodo(i) : vecinos[i]; }
        });
        tabla.getAccessibleContext().setAccessibleName("Lista de adyacencia ponderada");
        tabla.setFillsViewportHeight(true);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(175);
        var columna = tabla.getColumnModel().getColumn(1);
        columna.setPreferredWidth(550);
        columna.setCellRenderer(celdaVecinos);
        columna.addPropertyChangeListener(e -> { if ("width".equals(e.getPropertyName())) ajustarFilas(); });
        return tabla;
    }

    /** Adapta la altura de cada fila al texto antes y después del cambio. */
    private void ajustarFilas() {
        if (lista == null) return;
        int ancho = Math.max(20, lista.getColumnModel().getColumn(1).getWidth() - 3);
        for (int i = 0; i < vecinos.length; i++) {
            celdaVecinos.setText(vecinos[i]);
            celdaVecinos.setSize(ancho, Short.MAX_VALUE);
            int alto = Math.max(24, celdaVecinos.getPreferredSize().height + 2);
            if (lista.getRowHeight(i) != alto) lista.setRowHeight(i, alto);
        }
    }

    /** Combina la posición de la localidad y su nombre. */
    private String rotuloNodo(int i) { return (i + 1) + " · " + nodos.get(i).nombre(); }

    /** Renderiza el contenido multilínea de una fila de vecinos. */
    private static final class CeldaVecinos extends JTextArea implements TableCellRenderer {
        /** Configura el ajuste de líneas y los márgenes de la celda. */
        CeldaVecinos() {
            setLineWrap(true);
            setWrapStyleWord(true);
            setFont(Presentacion.fuente(Font.PLAIN, 12));
            setBorder(new EmptyBorder(3, 5, 3, 5));
        }
        /** {@inheritDoc} */
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int i, int j) {
            setText(v.toString());
            setBackground(sel ? t.getSelectionBackground() : Presentacion.BLANCO);
            setForeground(sel ? t.getSelectionForeground() : Presentacion.PINO);
            return this;
        }
    }

    /** Prepara un contenedor transparente para los controles de la vista. */
    private static JPanel fila() {
        var panel = new JPanel(new BorderLayout(6, 3));
        panel.setOpaque(false);
        return panel;
    }

    /** Asocia el título y la leyenda de cada representación con su tabla. */
    private static JPanel seccion(JLabel etiqueta, JScrollPane scroll, String leyenda) {
        var panel = fila();
        etiqueta.setFont(Presentacion.fuente(Font.BOLD, 14));
        etiqueta.setLabelFor(scroll.getViewport().getView());
        var cabecera = fila();
        cabecera.add(etiqueta, BorderLayout.WEST);
        if (leyenda != null) {
            var ayuda = new JLabel(leyenda);
            ayuda.setFont(Presentacion.fuente(Font.PLAIN, 12));
            cabecera.add(ayuda, BorderLayout.EAST);
        }
        panel.add(cabecera, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.setMinimumSize(new Dimension(120, 70));
        panel.setPreferredSize(new Dimension(540, 220));
        return panel;
    }
}
