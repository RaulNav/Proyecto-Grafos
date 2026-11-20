package com.itson.presentacion;

import com.itson.algoritmos.AlgoritmoGrafo;
import com.itson.algoritmos.Paso;
import com.itson.algoritmos.Resultado;
import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.Nodo;
import java.awt.*;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.IntConsumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.DefaultCaret;
import javax.swing.text.View;

/** Presenta el análisis temporal, las instrucciones evaluadas y las adyacencias. */
final class PanelReporte extends JPanel {
    private static final String VISIBLES = "Tramos visibles en el mapa";
    private RedCarretera red;
    private final IntConsumer elegirPaso;
    private final JEditorPane cabecera = texto(), detalle = texto(), teoria = texto();
    private final JComboBox<String> metrica = new JComboBox<>();
    private final JSlider cursor = new JSlider();
    private final GraficaOperaciones grafica;
    private final JTabbedPane secciones = new JTabbedPane();
    private final PanelTraza traza;
    private PanelAdyacencias adyacencias;
    private final JPanel selector = new JPanel(new BorderLayout(8, 0));
    private final JLabel rotulo = new JLabel();
    private AlgoritmoGrafo algoritmo;
    private Nodo origen, destino;
    private Resultado resultado;
    private int indice = -1;
    private boolean ajustando;

    /** Crea las secciones del reporte y vincula la selección de pasos. */
    PanelReporte(RedCarretera red, IntConsumer elegirPaso) {
        super(new BorderLayout());
        this.red = red;
        this.elegirPaso = elegirPaso;
        grafica = new GraficaOperaciones(elegirPaso);
        traza = new PanelTraza(elegirPaso);
        adyacencias = new PanelAdyacencias(red, elegirPaso);
        var cuerpo = new Cuerpo();
        cuerpo.setBackground(Presentacion.BLANCO);
        cuerpo.setBorder(new EmptyBorder(10, 16, 14, 16));
        selector.setOpaque(false);
        rotulo.setFont(Presentacion.fuente(Font.BOLD, 14));
        rotulo.setLabelFor(metrica);
        metrica.setBackground(Presentacion.BLANCO);
        metrica.setFont(Presentacion.fuente(Font.PLAIN, 12));
        selector.add(rotulo, BorderLayout.WEST);
        selector.add(metrica, BorderLayout.CENTER);
        cursor.setOpaque(false);
        cursor.getAccessibleContext().setAccessibleName("Paso del reporte");
        cursor.setToolTipText("Seleccionar un paso de la ejecución");
        for (JComponent parte : List.of(cabecera, selector, grafica, cursor, detalle, teoria)) {
            cuerpo.add(parte);
        }
        var scroll = new JScrollPane(cuerpo, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        secciones.addTab("Análisis temporal", scroll);
        secciones.addTab("Código y variables", traza);
        secciones.addTab("Adyacencias", adyacencias);
        add(secciones, BorderLayout.CENTER);
        secciones.addChangeListener(e -> actualizarSeccion());
        cursor.addChangeListener(e -> {
            if (!ajustando && resultado != null && cursor.getValue() != indice) elegirPaso.accept(cursor.getValue());
        });
        metrica.addActionListener(e -> { if (!ajustando && resultado != null) actualizarSerie(); });
    }

    /** Invalida los resultados de la topología anterior y reconstruye las dimensiones de la matriz. */
    void actualizarRed(RedCarretera nueva) {
        red = nueva;
        algoritmo = null;
        resultado = null;
        indice = -1;
        int tab = secciones.indexOfComponent(adyacencias);
        adyacencias = new PanelAdyacencias(nueva, elegirPaso);
        secciones.setComponentAt(tab, adyacencias);
    }

    /** Actualiza el análisis con los parámetros, el resultado y el paso elegidos. */
    void mostrar(AlgoritmoGrafo elegido, Nodo a, Nodo b, Resultado ejecucion, int paso) {
        boolean cambio = algoritmo != elegido || !Objects.equals(origen, a) || !Objects.equals(destino, b)
                || resultado != ejecucion;
        if (cambio) {
            algoritmo = elegido;
            origen = a;
            destino = b;
            resultado = ejecucion;
            indice = -1;
            configurar();
        }
        if (resultado != null && paso >= 0 && paso != indice) {
            indice = paso;
            ajustando = true;
            cursor.setValue(indice);
            ajustando = false;
            grafica.seleccionar(indice);
            mostrarDetalle();
        }
        actualizarSeccion();
    }

    /** Entrega la instantánea actual a la sección visible. */
    private void actualizarSeccion() {
        if (secciones.getSelectedComponent() == traza) traza.mostrar(algoritmo, resultado, indice);
        if (secciones.getSelectedComponent() == adyacencias) adyacencias.mostrar(algoritmo, resultado, indice);
    }

    /** Describe las entradas, la cota y los datos medidos en la ejecución. */
    private void configurar() {
        var analisis = algoritmo.complejidad();
        String entradas = switch (algoritmo.entradas()) {
            case SIN_NODOS -> "Toda la red";
            case COMPONENTE_OPCIONAL -> origen == null ? "Toda la red" : "Componente de " + nombre(origen);
            case ORIGEN -> "Origen · " + nombre(origen);
            case ORIGEN_Y_DESTINO -> "Origen · " + nombre(origen) + " &nbsp; → &nbsp; Destino · " + nombre(destino);
        };
        String datos = "V = " + red.nodos().size() + " localidades &nbsp; · &nbsp; E = " + red.tramos().size() + " tramos";
        String peaje = resultado == null ? null : resultado.pasos().getLast().variables().get("Peaje total");
        String medicion = resultado == null ? "" : "<p><b>Resultado</b> &nbsp; " + html(resultado.resumen())
                + (peaje == null ? "" : " &nbsp; · &nbsp; Peaje " + html(peaje) + " MXN")
                + "</p><p><b>Tiempo medido</b> &nbsp; " + String.format(Locale.forLanguageTag("es-MX"), "%.3f ms",
                        resultado.duracionNanos() / 1_000_000.0)
                + " &nbsp; · &nbsp; " + resultado.pasos().size() + " pasos registrados</p>";
        contenido(cabecera, "<h1>" + html(algoritmo.nombre()) + "</h1><p><b>Entradas</b> &nbsp; " + entradas
                + "</p><p>" + datos + " en la red</p><p><b>Peor caso del algoritmo</b> &nbsp; "
                + html(analisis.orden()) + "</p>" + medicion);
        String historial = "";
        if (resultado != null) {
            long referencias = resultado.pasos().stream().mapToLong(p -> p.visibles().size()).sum();
            historial = "<p><b>Historial de esta ejecución</b> &nbsp; S = " + resultado.pasos().size()
                    + " pasos y R = " + referencias + " referencias a tramos visibles sumadas entre ellos. "
                    + "A la copia de estas listas se suma la captura de las variables de cada operación. "
                    + "Ese trabajo crece con el tamaño de las colecciones y de los textos registrados.</p>";
        }
        contenido(teoria, "<h2>Análisis temporal</h2><p><b>Proceso</b> &nbsp; " + html(algoritmo.descripcion())
                + "</p><p>" + html(analisis.fundamento()) + "</p>"
                + (analisis.casoFavorable().isBlank() ? "" : "<p><b>Terminación y alcance</b> &nbsp; "
                        + html(analisis.casoFavorable()) + "</p>")
                + historial + "<p>La cota considera la red ya cargada y acceso promedio constante a mapas y conjuntos. "
                + "El tiempo medido incluye el cálculo, los contadores, las sustituciones y las copias de los valores de trabajo. "
                + "El dibujo del mapa y la reproducción se realizan después de la medición.</p>");
        boolean listo = resultado != null;
        for (JComponent parte : List.of(selector, grafica, cursor)) parte.setVisible(listo);
        ajustando = true;
        Object anterior = metrica.getSelectedItem();
        metrica.removeAllItems();
        if (listo) {
            var operaciones = resultado.pasos().getLast().contadores().keySet();
            rotulo.setText(operaciones.isEmpty() ? "Valor por paso" : "Conteo acumulado");
            operaciones.forEach(metrica::addItem);
            if (operaciones.isEmpty()) metrica.addItem(VISIBLES);
            if (operaciones.contains(anterior)) metrica.setSelectedItem(anterior);
            cursor.setMinimum(0);
            cursor.setMaximum(resultado.pasos().size() - 1);
            cursor.setEnabled(cursor.getMaximum() > 0);
            actualizarSerie();
        } else {
            contenido(detalle, "<h2>Medir una ejecución</h2><p>Selecciona las entradas en Algoritmos y pulsa "
                    + "<b>Ejecutar</b> para inspeccionar las operaciones y los valores de cada paso.</p>");
        }
        ajustando = false;
        revalidate();
    }

    /** Extrae del historial los valores de la métrica seleccionada. */
    private void actualizarSerie() {
        String seleccion = (String) metrica.getSelectedItem();
        boolean soloVisibles = resultado.pasos().getLast().contadores().isEmpty();
        long[] valores = new long[resultado.pasos().size()];
        for (int i = 0; i < valores.length; i++) {
            Paso paso = resultado.pasos().get(i);
            valores[i] = soloVisibles ? paso.visibles().size() : paso.contadores().getOrDefault(seleccion, 0L);
        }
        grafica.serie(seleccion, valores);
    }

    /** Presenta los datos del paso bajo el cursor. */
    private void mostrarDetalle() {
        var pasos = resultado.pasos();
        var paso = pasos.get(indice);
        var texto = new StringBuilder("<h2>Paso ").append(indice + 1).append(" de ").append(pasos.size())
                .append("</h2><p>").append(html(paso.descripcion())).append("</p>");
        if (!paso.contadores().isEmpty()) {
            texto.append("<table width='100%' cellspacing='0' cellpadding='3'><tr><th align='left'>Operación</th>")
                    .append("<th>En el paso</th><th>Acumulado</th><th>Total final</th></tr>");
            paso.contadores().forEach((nombre, valor) -> {
                long previo = indice == 0 ? 0 : pasos.get(indice - 1).contadores().getOrDefault(nombre, 0L);
                texto.append("<tr><td>").append(html(nombre)).append("</td><td align='center'>").append(valor - previo)
                        .append("</td><td align='center'>").append(valor).append("</td><td align='center'>")
                        .append(pasos.getLast().contadores().get(nombre)).append("</td></tr>");
            });
            texto.append("</table>");
        }
        texto.append("<p><b>Valores de trabajo</b></p><p>");
        if (paso.actual() != null) texto.append("Localidad actual · ").append(nombre(paso.actual())).append("<br>");
        if (paso.elegido() != null) {
            var tramo = paso.elegido();
            texto.append("Tramo · ").append(nombre(tramo.origen())).append(" — ").append(nombre(tramo.destino()))
                    .append(" (").append(html(algoritmo.ponderacion().formato(algoritmo.ponderacion().valor(tramo)))).append(")<br>");
        }
        paso.variables().forEach((k, v) -> texto.append(html(k)).append(" · ").append(html(v)).append("<br>"));
        texto.append("Tramos visibles · ").append(paso.visibles().size()).append("</p>");
        contenido(detalle, texto.toString());
    }

    /** Formatea el nombre de una localidad seleccionada u omitida. */
    private static String nombre(Nodo n) { return n == null ? "Por seleccionar" : html(n.nombre()); }
    /** Escapa texto dinámico antes de insertarlo en el reporte HTML. */
    static String html(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Crea un panel HTML de lectura para el informe. */
    private static JEditorPane texto() {
        var editor = new JEditorPane("text/html", "");
        editor.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, true);
        editor.setFont(Presentacion.fuente(Font.PLAIN, 13));
        editor.setBorder(null);
        editor.setOpaque(false);
        editor.setEditable(false);
        editor.setMinimumSize(new Dimension(1, 1));
        ((DefaultCaret) editor.getCaret()).setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
        return editor;
    }

    /** Sustituye el contenido de una sección del informe. */
    private static void contenido(JEditorPane editor, String cuerpo) {
        editor.setText("<html><head><style>body {color:#233d34; margin:0} "
                + "h1 {font-size:20pt; color:#183e34; margin:0 0 4px 0} "
                + "h2 {font-size:13pt; color:#183e34; margin:7px 0 4px 0} "
                + "p {margin:2px 0 4px 0} th {background-color:#dcebe0; color:#183e34} "
                + "td {background-color:#f2f6f1}</style></head><body>" + cuerpo + "</body></html>");
    }

    /** Contenedor desplazable que adapta el informe al ancho disponible. */
    private static final class Cuerpo extends JPanel implements Scrollable {
        /** Prepara las secciones para su distribución vertical. */
        Cuerpo() { super(null); }

        // Los bloques de texto se miden con el ancho del visor para que envuelvan las líneas.
        /** Calcula el tamaño de las secciones a partir del ancho disponible. */
        private int distribuir(int ancho, boolean colocar) {
            var margen = getInsets();
            int disponible = Math.max(1, ancho - margen.left - margen.right);
            int y = margen.top;
            for (Component parte : getComponents()) {
                if (!parte.isVisible()) continue;
                int alto;
                if (parte instanceof JEditorPane editor) {
                    View vista = editor.getUI().getRootView(editor);
                    vista.setSize(disponible, Integer.MAX_VALUE);
                    alto = (int) Math.ceil(vista.getPreferredSpan(View.Y_AXIS)) + 2;
                } else {
                    alto = parte.getPreferredSize().height;
                }
                if (colocar) parte.setBounds(margen.left, y, disponible, alto);
                y += alto + 7;
            }
            return y + margen.bottom;
        }

        /** {@inheritDoc} */
        @Override public void doLayout() { distribuir(getWidth(), true); }
        /** {@inheritDoc} */
        @Override public Dimension getPreferredSize() {
            int ancho = getParent() instanceof JViewport visor ? visor.getExtentSize().width : 720;
            return new Dimension(ancho, distribuir(Math.max(ancho, 100), false));
        }
        /** {@inheritDoc} */
        public Dimension getPreferredScrollableViewportSize() { return new Dimension(720, 600); }
        /** {@inheritDoc} */
        public int getScrollableUnitIncrement(Rectangle r, int orientacion, int direccion) { return 18; }
        /** {@inheritDoc} */
        public int getScrollableBlockIncrement(Rectangle r, int orientacion, int direccion) { return Math.max(18, r.height - 18); }
        /** {@inheritDoc} */
        public boolean getScrollableTracksViewportWidth() { return true; }
        /** {@inheritDoc} */
        public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
