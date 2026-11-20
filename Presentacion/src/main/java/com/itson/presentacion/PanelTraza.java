package com.itson.presentacion;

import com.itson.algoritmos.AlgoritmoGrafo;
import com.itson.algoritmos.CodigoAlgoritmo;
import com.itson.algoritmos.CodigoAlgoritmo.Documento;
import com.itson.algoritmos.Evaluacion;
import com.itson.algoritmos.Paso;
import com.itson.algoritmos.Resultado;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;

/** Inspector de las instantáneas producidas por el algoritmo seleccionado. */
final class PanelTraza extends JPanel {
    private final JLabel titulo = new JLabel(), posicion = new JLabel(), linea = new JLabel();
    private final JSlider cursor = new JSlider();
    private final JComboBox<String> operacion = new JComboBox<>();
    private final JToggleButton java = new JToggleButton("Java", true), pseudo = new JToggleButton("Pseudocódigo");
    private final JComboBox<Documento> archivo = new JComboBox<>();
    private final JTextArea codigo = new JTextArea(), sustitucion = lectura(2), contenido = lectura(2);
    private final DefaultTableModel modelo = new DefaultTableModel(new String[]{"Variable", "Contenido"}, 0) {
        /** {@inheritDoc} */
        @Override public boolean isCellEditable(int fila, int columna) { return false; }
    };
    private final JTable tabla = new JTable(modelo);
    private final DefaultHighlighter.DefaultHighlightPainter resaltado =
            new DefaultHighlighter.DefaultHighlightPainter(new Color(0xCDE8C9));
    private CodigoAlgoritmo programa;
    private Documento mostrado;
    private AlgoritmoGrafo algoritmo;
    private Resultado resultado;
    private int paso = -1;
    private int inicioActivo = -1;
    private boolean ajustando;

    /** Crea los controles de código, pseudocódigo, evaluaciones y variables. */
    PanelTraza(IntConsumer elegirPaso) {
        super(new BorderLayout(0, 6));
        setBackground(Presentacion.BLANCO);
        setBorder(new EmptyBorder(8, 10, 8, 10));
        titulo.setFont(Presentacion.fuente(Font.BOLD, 17));
        titulo.setForeground(Presentacion.PINO);
        var encabezado = fila();
        encabezado.add(titulo, BorderLayout.WEST);
        encabezado.add(posicion, BorderLayout.EAST);
        var navegacion = fila();
        navegacion.add(encabezado, BorderLayout.NORTH);
        cursor.setOpaque(false);
        cursor.getAccessibleContext().setAccessibleName("Paso del código");
        navegacion.add(cursor, BorderLayout.CENTER);
        var selector = fila();
        var etiqueta = new JLabel("Operación del paso");
        etiqueta.setLabelFor(operacion);
        selector.add(etiqueta, BorderLayout.WEST);
        selector.add(operacion, BorderLayout.CENTER);
        navegacion.add(selector, BorderLayout.SOUTH);
        add(navegacion, BorderLayout.NORTH);

        var grupo = new ButtonGroup();
        grupo.add(java);
        grupo.add(pseudo);
        var modos = new JPanel(new GridLayout(1, 2));
        modos.add(java);
        modos.add(pseudo);
        var herramientas = fila();
        herramientas.add(modos, BorderLayout.WEST);
        herramientas.add(archivo, BorderLayout.CENTER);
        herramientas.add(linea, BorderLayout.EAST);
        archivo.getAccessibleContext().setAccessibleName("Archivo Java");
        codigo.setEditable(false);
        codigo.setTabSize(4);
        codigo.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        codigo.setMargin(new Insets(5, 5, 5, 5));
        codigo.getAccessibleContext().setAccessibleName("Código de la operación");
        var fuente = fila();
        fuente.add(herramientas, BorderLayout.NORTH);
        var visorCodigo = new JScrollPane(codigo);
        visorCodigo.getViewport().addComponentListener(new ComponentAdapter() {
            /** {@inheritDoc} */
            @Override public void componentResized(ComponentEvent e) { centrarInstruccion(); }
        });
        fuente.add(visorCodigo, BorderLayout.CENTER);
        fuente.setMinimumSize(new Dimension(100, 86));
        fuente.setPreferredSize(new Dimension(620, 245));

        var calculo = fila();
        calculo.add(new JLabel("Sustitución con los valores de la ejecución"), BorderLayout.NORTH);
        sustitucion.setBackground(new Color(0xEFF6EC));
        calculo.add(new JScrollPane(sustitucion), BorderLayout.CENTER);
        var datos = fila();
        datos.add(new JLabel("Variables de la operación"), BorderLayout.NORTH);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);
        tabla.setRowHeight(23);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(132);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(520);
        datos.add(new JScrollPane(tabla), BorderLayout.CENTER);
        contenido.getAccessibleContext().setAccessibleName("Contenido completo de la variable seleccionada");
        datos.add(new JScrollPane(contenido), BorderLayout.SOUTH);
        var estado = fila();
        estado.add(calculo, BorderLayout.NORTH);
        estado.add(datos, BorderLayout.CENTER);
        estado.setMinimumSize(new Dimension(100, 135));
        var division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, fuente, estado);
        division.setBorder(null);
        division.setResizeWeight(0.50);
        division.setContinuousLayout(true);
        add(division, BorderLayout.CENTER);

        cursor.addChangeListener(e -> {
            if (!ajustando && resultado != null && cursor.getValue() != paso) elegirPaso.accept(cursor.getValue());
        });
        operacion.addActionListener(e -> {
            if (!ajustando) {
                if (paso >= 0) elegirPaso.accept(paso);
                mostrarOperacion();
            }
        });
        java.addActionListener(e -> mostrarFuente(true));
        pseudo.addActionListener(e -> mostrarFuente(true));
        archivo.addActionListener(e -> { if (!ajustando) mostrarFuente(false); });
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int fila = tabla.getSelectedRow();
                if (fila < 0) {
                    contenido.setText("");
                    return;
                }
                String nombre = (String) modelo.getValueAt(fila, 0);
                String valor = (String) modelo.getValueAt(fila, 1);
                Evaluacion anterior = operacionPrevia();
                String previo = anterior == null ? null : anterior.variables().get(nombre);
                String cambio = previo != null && !previo.equals(valor) ? "\nOperación previa · " + previo : "";
                contenido.setText(nombre + " = " + valor + cambio);
                contenido.setCaretPosition(0);
            }
        });
    }

    /** Carga la fuente y las evaluaciones del paso seleccionado. */
    void mostrar(AlgoritmoGrafo elegido, Resultado ejecucion, int indice) {
        if (elegido == null || (elegido == algoritmo && resultado == ejecucion && paso == indice)) return;
        ajustando = true;
        if (elegido != algoritmo) {
            algoritmo = elegido;
            programa = CodigoAlgoritmo.cargar(elegido);
            archivo.setModel(new DefaultComboBoxModel<>(programa.java().toArray(Documento[]::new)));
            titulo.setText(elegido.nombre());
        }
        resultado = ejecucion;
        paso = indice;
        int cantidad = resultado == null ? 0 : resultado.pasos().size();
        cursor.setMinimum(0);
        cursor.setMaximum(Math.max(0, cantidad - 1));
        cursor.setValue(Math.max(0, paso));
        cursor.setEnabled(cantidad > 1);
        posicion.setText(paso < 0 ? "Pendiente de ejecución" : "Paso " + (paso + 1) + " de " + cantidad);
        operacion.removeAllItems();
        List<Evaluacion> operaciones = actual() == null ? List.of() : actual().evaluaciones();
        var pseudocodigo = programa.pseudocodigo();
        String[] instrucciones = pseudocodigo.texto().split("\n");
        for (int i = 0; i < operaciones.size(); i++) {
            var evaluacion = operaciones.get(i);
            Integer numero = pseudocodigo.lineas().get(evaluacion.marca());
            String nombre = numero == null ? evaluacion.marca() : instrucciones[numero].strip();
            operacion.addItem((i + 1) + " de " + operaciones.size() + " · " + nombre);
        }
        if (!operaciones.isEmpty()) operacion.setSelectedIndex(operaciones.size() - 1);
        operacion.setEnabled(!operaciones.isEmpty());
        if (paso < 0 && archivo.getItemCount() > 0) archivo.setSelectedIndex(0);
        ajustando = false;
        mostrarOperacion();
    }

    /** Obtiene la instantánea elegida si hay una ejecución disponible. */
    private Paso actual() { return resultado == null || paso < 0 ? null : resultado.pasos().get(paso); }

    /** Obtiene la operación seleccionada dentro del paso. */
    private Evaluacion evaluacion() {
        int i = operacion.getSelectedIndex();
        return actual() == null || i < 0 ? null : actual().evaluaciones().get(i);
    }

    /** Localiza la evaluación anterior para comparar las variables. */
    private Evaluacion operacionPrevia() {
        int i = operacion.getSelectedIndex();
        if (i > 0) return actual().evaluaciones().get(i - 1);
        if (paso <= 0) return null;
        var previas = resultado.pasos().get(paso - 1).evaluaciones();
        return previas.isEmpty() ? null : previas.getLast();
    }

    /** Presenta la sustitución y los valores de trabajo de la instrucción activa. */
    private void mostrarOperacion() {
        var evaluacion = evaluacion();
        String texto = evaluacion != null ? evaluacion.sustitucion()
                : actual() == null ? "Ejecuta el algoritmo para inspeccionar sus valores."
                : "Este paso no incluye una sustitución registrada.";
        sustitucion.setText(texto);
        sustitucion.setCaretPosition(0);
        int seleccion = tabla.getSelectedRow();
        Object variable = seleccion < 0 ? null : modelo.getValueAt(seleccion, 0);
        modelo.setRowCount(0);
        Map<String, String> variables = evaluacion != null ? evaluacion.variables()
                : actual() == null ? Map.of() : actual().variables();
        int fila = 0;
        for (var entrada : variables.entrySet()) {
            if (entrada.getKey().equals(variable)) fila = modelo.getRowCount();
            modelo.addRow(new Object[]{entrada.getKey(), entrada.getValue()});
        }
        if (!variables.isEmpty()) tabla.setRowSelectionInterval(fila, fila);
        else contenido.setText("");
        mostrarFuente(true);
    }

    /** Muestra el documento elegido y señala la línea de la operación. */
    private void mostrarFuente(boolean seguirOperacion) {
        if (programa == null) return;
        boolean esJava = java.isSelected();
        archivo.setVisible(esJava);
        var evaluacion = evaluacion();
        if (esJava && seguirOperacion && evaluacion != null) {
            for (Documento doc : programa.java()) {
                if (doc.lineas().containsKey(evaluacion.marca())) {
                    ajustando = true;
                    archivo.setSelectedItem(doc);
                    ajustando = false;
                    break;
                }
            }
        }
        Documento doc = esJava ? (Documento) archivo.getSelectedItem() : programa.pseudocodigo();
        if (doc != mostrado || doc == null) {
            mostrado = doc;
            codigo.setText(doc == null ? "Fuente Java no disponible." : doc.texto());
            codigo.setCaretPosition(0);
        }
        codigo.getHighlighter().removeAllHighlights();
        inicioActivo = -1;
        Integer numero = doc == null || evaluacion == null ? null : doc.lineas().get(evaluacion.marca());
        linea.setText(numero == null ? "" : "Línea " + (numero + 1));
        if (numero != null) {
            try {
                int inicio = codigo.getLineStartOffset(numero);
                codigo.getHighlighter().addHighlight(inicio, codigo.getLineEndOffset(numero), resaltado);
                codigo.setCaretPosition(inicio);
                inicioActivo = inicio;
                SwingUtilities.invokeLater(this::centrarInstruccion);
            } catch (BadLocationException ex) {
                throw new IllegalStateException("Referencia de código fuera del documento", ex);
            }
        }
    }

    /** Desplaza la vista hasta la línea resaltada. */
    private void centrarInstruccion() {
        if (inicioActivo < 0) return;
        var visor = (JViewport) codigo.getParent();
        try {
            var bounds = codigo.modelToView2D(inicioActivo);
            if (bounds == null || visor.getHeight() == 0) return;
            int centro = (int) bounds.getCenterY() - visor.getHeight() / 2;
            int y = Math.clamp(centro, 0, Math.max(0, codigo.getHeight() - visor.getHeight()));
            visor.setViewPosition(new Point(0, y));
        } catch (BadLocationException ex) {
            throw new IllegalStateException("Posición de la instrucción fuera del documento", ex);
        }
    }

    /** Prepara un contenedor para los controles de la traza. */
    private static JPanel fila() {
        var panel = new JPanel(new BorderLayout(6, 3));
        panel.setOpaque(false);
        return panel;
    }

    /** Crea un área de texto de solo lectura con la altura indicada. */
    private static JTextArea lectura(int filas) {
        var texto = new JTextArea(filas, 1);
        texto.setFont(Presentacion.fuente(Font.PLAIN, 13));
        texto.setMargin(new Insets(3, 6, 3, 6));
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        texto.setEditable(false);
        return texto;
    }
}
