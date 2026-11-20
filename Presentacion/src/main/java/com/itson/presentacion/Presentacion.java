package com.itson.presentacion;

import com.itson.utilerias.AtlasCarretero;
import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.text.Collator;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.Locale;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Ventana principal del atlas y punto de acceso al ejercicio de rutas con peaje. */
public final class Presentacion extends JPanel {
    private static final String NOMBRE_PROYECTO = "Proyecto Aplicacion de Grafos";
    static final Color PINO = new Color(0x183E34);
    private static final Color TEXTO = new Color(0x233D34);
    static final Color SECUNDARIO = new Color(0x53695F);
    private static final Color LINEA = new Color(0xD8DFD5);
    static final Color BLANCO = new Color(0xFDFFFA);
    private static final Color MENTA = new Color(0xDCEBE0);
    private static final String FAMILIA = new Font("Inter", Font.PLAIN, 12).getFamily().equals("Dialog")
            ? "Segoe UI" : "Inter";

    private RedCarretera red;
    private final JLabel conteoRed = etiqueta("", Font.PLAIN, 13, SECUNDARIO);
    private final PanelEdicionAtlas edicion;
    private final MapaRed mapa;
    private final PanelAlgoritmos algoritmos;
    private final PanelReporte reporte;
    private final JTabbedPane vistas = new JTabbedPane();
    private final JTabbedPane modos = new JTabbedPane();
    private final DefaultListModel<Elemento> resultados = new DefaultListModel<>();
    private final JList<Elemento> lista = new JList<>(resultados);
    private final JTextField busqueda = new JTextField() {
        /** {@inheritDoc} */
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (!getText().isEmpty()) return;
            g.setColor(SECUNDARIO);
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            g.drawString(porNodos ? "Buscar una localidad…" : "Buscar una carretera…",
                    2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
        }
    };
    private final JButton carreteras = boton("Carreteras", "Explorar por carretera federal");
    private final JButton nodos = boton("Localidades", "Explorar localidades por población");
    private final JPanel listaTarjetas = new JPanel(new CardLayout());
    private final JLabel tituloDetalle = etiqueta("", Font.BOLD, 17, TEXTO);
    private final JTextArea descripcion = new JTextArea(2, 12);
    private boolean porNodos, sincronizando;

    /** Conecta las vistas de exploración y ejecución con el mismo atlas. */
    Presentacion(RedCarretera red) {
        super(new BorderLayout());
        this.red = red;
        mapa = new MapaRed(red, this::clicEnMapa);
        reporte = new PanelReporte(red, this::seleccionarPasoReporte);
        algoritmos = new PanelAlgoritmos(red, mapa, reporte, this::mostrarDetalle);
        edicion = new PanelEdicionAtlas(() -> this.red, this::actualizarRed, mapa);
        add(encabezado(), BorderLayout.NORTH);
        modos.setFont(fuente(Font.BOLD, 13));
        modos.addTab("Algoritmos", algoritmos);
        modos.addTab("Explorar", explorador());
        modos.addTab("Editar red", edicion);
        modos.setPreferredSize(new Dimension(304, 500));
        add(modos, BorderLayout.WEST);
        vistas.setFont(fuente(Font.BOLD, 13));
        vistas.addTab("Mapa", areaMapa());
        vistas.addTab("Reporte de complejidad temporal", reporte);
        add(vistas, BorderLayout.CENTER);
        cambiarCatalogo(true);
        algoritmos.dibujar();
        modos.addChangeListener(e -> {
            mapa.elegirUbicacion(null);
            if (enAlgoritmos()) algoritmos.dibujar();
            else {
                algoritmos.pausar();
                vistas.setSelectedIndex(0);
                if (modos.getSelectedComponent() == edicion) edicion.seleccionar(null);
                seleccionar(modos.getSelectedComponent() == edicion ? null : lista.getSelectedValue(), false);
            }
        });
        vistas.addChangeListener(e -> {
            if (vistas.getSelectedComponent() == reporte) {
                modos.setSelectedComponent(algoritmos);
                algoritmos.pausar();
                algoritmos.actualizarReporte();
            }
        });
        registerKeyboardAction(e -> restablecer(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
    }

    /** Indica si la barra lateral está controlando una ejecución. */
    private boolean enAlgoritmos() { return modos.getSelectedComponent() == algoritmos; }

    /** Propaga al historial el paso elegido desde un reporte. */
    private void seleccionarPasoReporte(int indice) { algoritmos.seleccionarPaso(indice); }

    /** Usa la selección geográfica como entrada o como elemento de consulta. */
    private void clicEnMapa(Elemento elemento) {
        if (enAlgoritmos()) {
            if (elemento instanceof Nodo n) algoritmos.elegirEnMapa(n);
        } else {
            seleccionar(elemento, false);
            if (modos.getSelectedComponent() == edicion) edicion.seleccionar(elemento);
        }
    }

    /** Sustituye la red de sesión en todas las vistas y descarta los resultados anteriores a la edición. */
    void actualizarRed(RedCarretera nueva) {
        red = nueva;
        mapa.actualizarRed(nueva);
        reporte.actualizarRed(nueva);
        algoritmos.actualizarRed(nueva);
        filtrar();
        actualizarConteo();
        if (!enAlgoritmos()) seleccionar(null, false);
    }

    /** Muestra el tamaño de la misma instantánea que utiliza el mapa. */
    private void actualizarConteo() {
        conteoRed.setText(red.nodos().size() + " localidades   ·   " + red.tramos().size() + " tramos");
    }

    /** Abre la ventana del atlas en el hilo de eventos de Swing. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                var ventana = new JFrame(NOMBRE_PROYECTO);
                ventana.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
                ventana.setContentPane(new Presentacion(AtlasCarretero.cargar()));
                Rectangle espacio = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
                ventana.setMinimumSize(new Dimension(Math.min(790, espacio.width), Math.min(540, espacio.height)));
                ventana.setSize(Math.min(1280, espacio.width), Math.min(820, espacio.height));
                ventana.setLocationRelativeTo(null);
                ventana.setVisible(true);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(null, ex.getMessage(), "Error al abrir el atlas", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /** Obtiene la tipografía de la aplicación con el estilo y tamaño indicados. */
    static Font fuente(int estilo, int tamano) {
        return new Font(FAMILIA, estilo, tamano);
    }

    /** Crea una etiqueta con los colores y la tipografía requeridos. */
    private static JLabel etiqueta(String texto, int estilo, int tamano, Color color) {
        var l = new JLabel(texto);
        l.setFont(fuente(estilo, tamano));
        l.setForeground(color);
        return l;
    }

    /** Prepara un panel con el fondo y la distribución indicados. */
    private static JPanel panel(LayoutManager layout, Color color) {
        var p = new JPanel(layout);
        p.setBackground(color);
        return p;
    }

    /** Construye un botón con su texto, estilo y descripción accesible. */
    static JButton boton(String texto, String ayuda) {
        var b = new JButton(texto);
        b.setFont(fuente(Font.BOLD, 12));
        b.setForeground(TEXTO);
        b.setBackground(BLANCO);
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINEA),
                new EmptyBorder(6, 10, 6, 10)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setToolTipText(ayuda);
        b.getAccessibleContext().setAccessibleName(ayuda);
        return b;
    }

    /** Presenta el título del proyecto y la procedencia del atlas. */
    private JPanel encabezado() {
        var barra = panel(new BorderLayout(), PINO);
        barra.setBorder(new EmptyBorder(14, 23, 14, 24));
        var marca = panel(new FlowLayout(FlowLayout.LEFT, 0, 0), PINO);
        JLabel logo = new JLabel(new Icon() {
            /** {@inheritDoc} */
            public int getIconWidth() { return 36; }
            /** {@inheritDoc} */
            public int getIconHeight() { return 36; }
            /** {@inheritDoc} */
            public void paintIcon(Component c, Graphics graf, int x, int y) {
                Graphics2D g = (Graphics2D) graf.create();
                g.translate(x,y);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(0xB7D7A7));
                g.fillRoundRect(0,0,35,35,9,9);
                g.setColor(PINO);
                g.setStroke(new BasicStroke(2.5f));
                g.drawPolyline(new int[]{8,17,26},new int[]{24,14,10},3);
                g.drawLine(17,14,24,25);
                for (Point p : new Point[]{new Point(8,24),new Point(17,14),new Point(26,10),new Point(24,25)}) {
                    g.fillOval(p.x-3,p.y-3,6,6);
                }
                g.dispose();
            }
        });
        marca.add(logo);
        var nombre = etiqueta(NOMBRE_PROYECTO, Font.BOLD, 22, Color.WHITE);
        nombre.setBorder(new EmptyBorder(0, 12, 0, 0));
        marca.add(nombre);
        barra.add(marca, BorderLayout.WEST);
        barra.add(etiqueta("San Luis Potosí   /   SICT Datos Viales 2025", Font.BOLD, 11, new Color(0xCCE0CF)), BorderLayout.EAST);
        return barra;
    }

    /** Construye el catálogo filtrable de localidades y carreteras. */
    private JPanel explorador() {
        var lateral = panel(new BorderLayout(), BLANCO);
        lateral.setPreferredSize(new Dimension(272, 500));
        lateral.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, LINEA));
        var filtros = panel(new BorderLayout(0, 14), BLANCO);
        filtros.setBorder(new EmptyBorder(22, 17, 14, 17));
        filtros.add(etiqueta("Explorar la red", Font.BOLD, 20, TEXTO), BorderLayout.NORTH);
        var tabs = panel(new GridLayout(1, 2), BLANCO);
        tabs.add(carreteras);
        tabs.add(nodos);
        carreteras.addActionListener(e -> cambiarCatalogo(false));
        nodos.addActionListener(e -> cambiarCatalogo(true));
        filtros.add(tabs, BorderLayout.CENTER);
        var buscar = panel(new BorderLayout(7, 0), Color.WHITE);
        buscar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINEA),
                new EmptyBorder(6, 8, 6, 6)));
        var lupa = new JLabel(new Icon() {
            /** {@inheritDoc} */
            public int getIconWidth() { return 16; }
            /** {@inheritDoc} */
            public int getIconHeight() { return 16; }
            /** {@inheritDoc} */
            public void paintIcon(Component c, Graphics g, int x, int y) {
                g.setColor(SECUNDARIO);
                g.drawOval(x+1,y+1,9,9);
                g.drawLine(x+9,y+9,x+14,y+14);
            }
        });
        buscar.add(lupa, BorderLayout.WEST);
        busqueda.setBorder(null);
        busqueda.setBackground(Color.WHITE);
        busqueda.setFont(fuente(Font.PLAIN, 13));
        busqueda.getAccessibleContext().setAccessibleName("Buscar en el catálogo");
        busqueda.getDocument().addDocumentListener(new DocumentListener() {
            /** {@inheritDoc} */
            public void insertUpdate(DocumentEvent e) { filtrar(); }
            /** {@inheritDoc} */
            public void removeUpdate(DocumentEvent e) { filtrar(); }
            /** {@inheritDoc} */
            public void changedUpdate(DocumentEvent e) { filtrar(); }
        });
        buscar.add(busqueda, BorderLayout.CENTER);
        filtros.add(buscar, BorderLayout.SOUTH);
        lateral.add(filtros, BorderLayout.NORTH);
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.setBackground(BLANCO);
        lista.setFixedCellHeight(54);
        lista.setCellRenderer((l, valor, indice, elegido, foco) -> fila(valor, elegido, foco));
        lista.getAccessibleContext().setAccessibleName("Resultados del catálogo");
        lista.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !sincronizando && lista.getSelectedValue() != null) {
                seleccionar(lista.getSelectedValue(), true);
            }
        });
        var scroll = new JScrollPane(lista);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, LINEA));
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(32);
        listaTarjetas.add(scroll, "lista");
        var vacio = etiqueta("Sin coincidencias", Font.PLAIN, 14, SECUNDARIO);
        vacio.setVerticalAlignment(SwingConstants.TOP);
        vacio.setBorder(new EmptyBorder(16, 20, 0, 0));
        listaTarjetas.setBackground(BLANCO);
        listaTarjetas.add(vacio, "vacio");
        lateral.add(listaTarjetas, BorderLayout.CENTER);
        return lateral;
    }

    /** Dibuja el símbolo de localidad o carretera usado en el catálogo. */
    private static Icon muestra(Color color, boolean nodo, boolean cuota) {
        return new Icon() {
            /** {@inheritDoc} */
            public int getIconWidth() { return nodo ? 13 : 24; }
            /** {@inheritDoc} */
            public int getIconHeight() { return 16; }
            /** {@inheritDoc} */
            public void paintIcon(Component c, Graphics graf, int x, int y) {
                Graphics2D g = (Graphics2D) graf.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(color);
                if (nodo) {
                    g.setStroke(new BasicStroke(2));
                    g.drawOval(x+2, y+4, 7, 7);
                } else {
                    g.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                            10, cuota ? new float[]{4,4} : null, 0));
                    g.drawLine(x+2, y+8, x+21, y+8);
                }
                g.dispose();
            }
        };
    }

    /** Representa un elemento del listado y su estado de selección. */
    private JLabel fila(Elemento valor, boolean elegido, boolean foco) {
        Color fondo = elegido ? MENTA : BLANCO;
        String titulo;
        String detalle;
        Icon simbolo;
        if (valor instanceof Ruta r) {
            titulo = r.codigo();
            detalle = r.nombre();
            simbolo = muestra(new Color(r.colorRgb()), false, r.cuota());
        } else {
            Nodo n = (Nodo) valor;
            titulo = n.nombre();
            detalle = n.poblacion() < 0 ? n.tipo() : String.format(Locale.forLanguageTag("es-MX"),
                    "%,d habitantes · 2020", n.poblacion());
            simbolo = muestra(PINO, true, false);
        }
        var fila = etiqueta("<html><b>" + PanelReporte.html(titulo) + "</b><br><span style='color:#53695F'>"
                + PanelReporte.html(detalle) + "</span></html>", Font.PLAIN, 13, TEXTO);
        fila.setOpaque(true);
        fila.setBackground(fondo);
        fila.setIcon(simbolo);
        fila.setIconTextGap(10);
        fila.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 3, 1, 0, foco || elegido ? PINO : LINEA),
                new EmptyBorder(3, 12, 3, 6)));
        return fila;
    }

    /** Agrupa el mapa con sus controles, la leyenda y el detalle de la selección. */
    private JPanel areaMapa() {
        var area = panel(new BorderLayout(), BLANCO);
        var superior = panel(new BorderLayout(), BLANCO);
        superior.setBorder(new EmptyBorder(13, 23, 13, 16));
        var titulos = panel(new BorderLayout(0, 1), BLANCO);
        titulos.add(etiqueta("San Luis Potosí", Font.BOLD, 24, TEXTO), BorderLayout.NORTH);
        actualizarConteo();
        titulos.add(conteoRed, BorderLayout.SOUTH);
        superior.add(titulos, BorderLayout.WEST);
        var opciones = panel(new FlowLayout(FlowLayout.RIGHT, 4, 10), BLANCO);
        var menos = boton("−", "Alejar el mapa");
        var mas = boton("+", "Acercar el mapa");
        var todo = boton("Vista estatal", "Mostrar toda la red (Esc)");
        menos.addActionListener(e -> mapa.ampliar(1 / 1.4));
        mas.addActionListener(e -> mapa.ampliar(1.4));
        todo.addActionListener(e -> restablecer());
        opciones.add(menos);
        opciones.add(mas);
        opciones.add(todo);
        superior.add(opciones, BorderLayout.EAST);
        area.add(superior, BorderLayout.NORTH);
        area.add(mapa, BorderLayout.CENTER);
        var pie = panel(new BorderLayout(), BLANCO);
        var leyenda = panel(new FlowLayout(FlowLayout.LEFT, 15, 6), new Color(0xF2F5EC));
        leyenda.setBorder(BorderFactory.createMatteBorder(1,0,1,0,LINEA));
        for (String nombre : new String[]{"Localidad", "Libre", "Cuota"}) {
            JLabel tipo = etiqueta(nombre, Font.PLAIN, 12, TEXTO);
            tipo.setIcon(muestra(PINO, nombre.equals("Localidad"), nombre.equals("Cuota")));
            leyenda.add(tipo);
        }
        var pesos = new JCheckBox("Pesos (km)", true);
        pesos.setFont(fuente(Font.BOLD,12));
        pesos.setOpaque(false);
        pesos.setToolTipText("Distancia por carretera · media de ida y vuelta al décimo de km");
        pesos.addActionListener(e -> mapa.mostrarPesos(pesos.isSelected()));
        mapa.mostrarPesos(true);
        leyenda.add(pesos);
        pie.add(leyenda,BorderLayout.NORTH);
        var detalle = panel(new BorderLayout(0, 3), BLANCO);
        detalle.setBorder(new EmptyBorder(10, 20, 9, 14));
        detalle.add(tituloDetalle, BorderLayout.NORTH);
        descripcion.setFont(fuente(Font.PLAIN, 13));
        descripcion.setForeground(SECUNDARIO);
        descripcion.setBackground(BLANCO);
        descripcion.setEditable(false);
        descripcion.setLineWrap(true);
        descripcion.setWrapStyleWord(true);
        descripcion.getAccessibleContext().setAccessibleName("Detalle del elemento seleccionado");
        var scroll = new JScrollPane(descripcion);
        scroll.setBorder(null);
        detalle.add(scroll, BorderLayout.CENTER);
        pie.add(detalle, BorderLayout.CENTER);
        var fuente = etiqueta("Rutas © OpenStreetMap contributors · OSRM   /   INEGI · SICT",
                Font.PLAIN, 11, SECUNDARIO);
        fuente.setBorder(new EmptyBorder(0,20,7,0));
        pie.add(fuente,BorderLayout.SOUTH);
        area.add(pie, BorderLayout.SOUTH);
        return area;
    }

    /** Alterna entre los catálogos de localidades y carreteras. */
    private void cambiarCatalogo(boolean modoNodos) {
        porNodos = modoNodos;
        for (JButton b : new JButton[]{carreteras, nodos}) {
            boolean actual = b == (modoNodos ? nodos : carreteras);
            b.setBackground(actual ? PINO : BLANCO);
            b.setForeground(actual ? Color.WHITE : SECUNDARIO);
        }
        busqueda.setText("");
        busqueda.setToolTipText(modoNodos ? "Buscar por nombre de localidad" : "Buscar por clave o nombre de carretera");
        filtrar();
    }

    /** Prepara un nombre para comparaciones de búsqueda. */
    private static String normalizar(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    /** Actualiza la lista visible a partir del catálogo y del texto buscado. */
    private void filtrar() {
        String filtro = normalizar(busqueda.getText());
        sincronizando = true;
        Elemento anterior = lista.getSelectedValue();
        resultados.clear();
        if (porNodos) {
            var idioma = Collator.getInstance(Locale.forLanguageTag("es-MX"));
            Comparator<Nodo> orden = Comparator.comparingInt(Nodo::poblacion).reversed().thenComparing(Nodo::nombre, idioma);
            red.nodos().stream().filter(n -> normalizar(n.nombre()).contains(filtro))
                    .sorted(orden).forEach(resultados::addElement);
        } else {
            red.rutas().stream().filter(r -> normalizar(r.codigo() + " " + r.nombre()).contains(filtro)
                            || normalizar(r.codigo().replace(" 0", " ")).contains(filtro))
                    .forEach(resultados::addElement);
        }
        lista.setSelectedValue(anterior, false);
        ((CardLayout)listaTarjetas.getLayout()).show(listaTarjetas, resultados.isEmpty() ? "vacio" : "lista");
        sincronizando = false;
    }

    /** Recupera la vista inicial de la exploración o de la ejecución. */
    private void restablecer() {
        mapa.elegirUbicacion(null);
        if (modos.getSelectedComponent() == edicion) edicion.seleccionar(null);
        mapa.vistaEstatal();
        if (enAlgoritmos()) algoritmos.dibujar();
        else seleccionar(null, false);
    }

    /** Sincroniza la selección del explorador con el mapa y el detalle. */
    private void seleccionar(Elemento elemento, boolean enfocar) {
        mapa.seleccionar(elemento, enfocar);
        if (!enfocar) {
            sincronizando = true;
            lista.clearSelection();
            if (elemento != null) lista.setSelectedValue(elemento, true);
            sincronizando = false;
        }
        String titulo;
        String detalle;
        switch (elemento) {
            case Nodo n -> {
                titulo = n.nombre();
                detalle = n.tipo() + (n.poblacion() < 0 ? "" : String.format(Locale.forLanguageTag("es-MX"),
                        " · %,d habitantes (2020)", n.poblacion())) + "  ·  " + red.conexiones(n).stream()
                        .map(t -> t.vecino(n).nombre() + " (" + t.codigo() + ", " + t.peso() + ", " + t.peaje() + ")")
                        .collect(Collectors.joining("  ·  "));
            }
            case Ruta r -> {
                titulo = r.codigo() + "   ·   " + r.nombre();
                var tramos = red.tramosDe(r);
                long cantidad = tramos.stream().flatMap(t -> java.util.stream.Stream.of(t.origen(), t.destino()))
                        .distinct().count();
                detalle = (r.cuota() ? "Carretera de cuota" : "Carretera libre") + "  ·  "
                        + cantidad + " localidades  ·  " + tramos.size() + " tramos. Selecciona un tramo para ver sus distancias.";
            }
            case Tramo t -> {
                titulo = t.codigo() + "   ·   " + (t.centavos() > 0 ? "Tramo de cuota" : "Tramo libre") + "   ·   " + t.peso() + " · Peaje " + t.peaje() + " MXN";
                detalle = t.origen().nombre() + " → " + t.destino().nombre() + " · ida " + RedCarretera.km(t.idaMetros())
                        + " · vuelta " + RedCarretera.km(t.vueltaMetros()) + ".";
                if (!t.referenciaSICT().isBlank()) detalle += " Referencia SICT entre estaciones: " + t.referenciaSICT() + ".";
            }
            case null -> {
                titulo = "Conexiones de la red";
                detalle = "Selecciona una localidad para ver sus conexiones o un tramo para consultar las distancias de ida y vuelta.";
            }
        }
        mostrarDetalle(titulo, detalle);
    }

    /** Actualiza el título y la descripción de la selección o del resultado. */
    private void mostrarDetalle(String titulo, String detalle) {
        tituloDetalle.setText(titulo);
        tituloDetalle.setToolTipText(titulo);
        descripcion.setText(detalle);
        descripcion.setCaretPosition(0);
    }
}
