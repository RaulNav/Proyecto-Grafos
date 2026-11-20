package com.itson.presentacion;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.function.IntConsumer;
import javax.swing.JPanel;
import javax.swing.ToolTipManager;

/** Serie de valores medidos en los mismos pasos que reproduce el mapa. */
final class GraficaOperaciones extends JPanel {
    private static final int IZQUIERDA = 53, DERECHA = 22, ARRIBA = 16, ABAJO = 29;
    private long[] valores = {};
    private long maximo;
    private int seleccionado;
    private String metrica = "";

    /** Prepara la gráfica y vincula las selecciones con el historial de pasos. */
    GraficaOperaciones(IntConsumer elegir) {
        setBackground(new Color(0xF2F7F2));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(250, 146));
        ToolTipManager.sharedInstance().registerComponent(this);
        addMouseListener(new MouseAdapter() {
            /** {@inheritDoc} */
            @Override public void mousePressed(MouseEvent e) {
                if (valores.length > 0) elegir.accept(indice(e.getX()));
            }
        });
    }

    /** Sustituye las mediciones representadas y recalcula la escala vertical. */
    void serie(String metrica, long[] valores) {
        this.metrica = metrica;
        this.valores = valores;
        maximo = 0;
        for (long valor : valores) maximo = Math.max(valor, maximo);
        getAccessibleContext().setAccessibleName("Gráfica por paso de " + metrica);
        repaint();
    }

    /** Resalta el punto que corresponde al paso elegido. */
    void seleccionar(int indice) {
        seleccionado = indice;
        repaint();
    }

    /** Calcula el ancho del área de trazado entre los márgenes. */
    private int ancho() { return Math.max(1, getWidth() - IZQUIERDA - DERECHA); }
    /** Calcula la altura disponible para representar los valores. */
    private int alto() { return Math.max(1, getHeight() - ARRIBA - ABAJO); }
    /** Convierte un índice de paso a una coordenada horizontal. */
    private int x(int i) { return IZQUIERDA + (int) Math.round((double) i * ancho() / Math.max(1, valores.length - 1)); }
    /** Convierte una medición a la coordenada vertical de la gráfica. */
    private int y(long valor) { return ARRIBA + alto() - (int) Math.round((double) valor / Math.max(1, maximo) * alto()); }
    /** Localiza el paso más cercano a la coordenada horizontal del puntero. */
    private int indice(int x) {
        return Math.clamp((int) Math.round((double) (x - IZQUIERDA) * (valores.length - 1) / ancho()), 0, valores.length - 1);
    }

    /** {@inheritDoc} */
    @Override public String getToolTipText(MouseEvent e) {
        if (valores.length == 0) return null;
        int i = indice(e.getX());
        return "Paso " + (i + 1) + " · " + metrica + " = " + valores[i] + " · Clic para seleccionar";
    }

    /** {@inheritDoc} */
    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (valores.length == 0) return;
        var g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setFont(Presentacion.fuente(Font.PLAIN, 11));
        long[] niveles = {0, maximo / 2, maximo};
        long anterior = -1;
        for (long nivel : niveles) {
            if (nivel == anterior) continue;
            anterior = nivel;
            int y = y(nivel);
            g.setColor(new Color(0xCBD9D0));
            g.drawLine(IZQUIERDA, y, IZQUIERDA + ancho(), y);
            g.setColor(Presentacion.SECUNDARIO);
            String texto = Long.toString(nivel);
            g.drawString(texto, IZQUIERDA - g.getFontMetrics().stringWidth(texto) - 8, y + 4);
        }
        int pie = getHeight() - 8;
        g.drawString("1", IZQUIERDA - 2, pie);
        if (valores.length > 1) g.drawString(Integer.toString(valores.length), x(valores.length - 1) - 6, pie);
        g.drawString("Paso", IZQUIERDA + ancho() / 2 - 12, pie);

        var linea = new Path2D.Double();
        linea.moveTo(x(0), y(valores[0]));
        for (int i = 1; i < valores.length; i++) linea.lineTo(x(i), y(valores[i]));
        g.setColor(new Color(0x247761));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(linea);
        if (seleccionado >= 0 && seleccionado < valores.length) {
            int x = x(seleccionado), y = y(valores[seleccionado]);
            g.setColor(new Color(0xA47434));
            g.setStroke(new BasicStroke(1));
            g.drawLine(x, ARRIBA, x, y(0));
            g.fillOval(x - 5, y - 5, 10, 10);
        }
        g.dispose();
    }
}
