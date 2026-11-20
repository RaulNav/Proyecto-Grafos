package com.itson.presentacion;

import com.itson.algoritmos.Paso;
import com.itson.algoritmos.Resultado;
import com.itson.utilerias.RedCarretera;
import com.itson.utilerias.RedCarretera.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.ToolTipManager;

/** Mapa vectorial local. Los trazos y la detección de clics usan la misma proyección. */
final class MapaRed extends JPanel {
    private static final double ASPECTO = Math.cos(Math.toRadians(22.8));
    private static final Color PAPEL = new Color(0xF7F7EF);
    private static final Color TERRENO = new Color(0xE2EBDD);
    private static final Color TINTA = new Color(0x203D35);
    private static final Color APAGADO = new Color(0xB5C4B6);
    private RedCarretera red;
    private Consumer<Punto> alUbicar;
    private final Consumer<Elemento> alSeleccionar;
    private final Rectangle2D limites;
    private final Path2D estado;
    private List<Nodo> porPrioridad;
    private double centroX, centroY, zoom = 1;
    private Elemento seleccion;
    private List<Tramo> destacados = List.of();
    private Set<Nodo> nodosActivos = Set.of();
    private Nodo origen, destino;
    private Paso paso;
    private boolean verPesos;
    private final JLabel distanciaFinal = new JLabel();

    /** Activa o desactiva los rótulos de distancia del mapa. */
    void mostrarPesos(boolean mostrar) {
        verPesos = mostrar;
        repaint();
    }

    /** Prepara los tramos del paso y, al terminar, el rótulo de distancia total. */
    void mostrarPaso(Nodo origen, Nodo destino, Paso paso, Resultado resultadoFinal) {
        seleccionar(null, false);
        this.origen = origen;
        this.destino = destino;
        this.paso = paso;
        if (resultadoFinal != null) {
            var metros = resultadoFinal.distanciaTotalMetros();
            distanciaFinal.setText(metros.isPresent() ? "Distancia total · " + RedCarretera.km(metros.getAsLong())
                    : "Distancia total no disponible");
            distanciaFinal.setVisible(true);
        }
        if (paso != null) {
            destacados = paso.visibles();
            for (Tramo t : destacados) {
                nodosActivos.add(t.origen());
                nodosActivos.add(t.destino());
            }
            nodosActivos.add(origen);
            nodosActivos.add(destino);
            nodosActivos.add(paso.actual());
        }
        repaint();
    }

    /** Carga las geometrías y conecta el desplazamiento, el zoom y la selección. */
    MapaRed(RedCarretera red, Consumer<Elemento> alSeleccionar) {
        this.red = red;
        this.alSeleccionar = alSeleccionar;
        estado = camino(red.contorno());
        estado.closePath();
        limites = estado.getBounds2D();
        actualizarRed(red);
        setBackground(PAPEL);
        setLayout(new FlowLayout(FlowLayout.LEFT, 12, 12));
        distanciaFinal.setOpaque(true);
        distanciaFinal.setBackground(PAPEL);
        distanciaFinal.setForeground(TINTA);
        distanciaFinal.setFont(Presentacion.fuente(Font.BOLD, 15));
        distanciaFinal.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(APAGADO),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        distanciaFinal.setVisible(false);
        add(distanciaFinal);
        setFocusable(true);
        getAccessibleContext().setAccessibleName("Mapa de carreteras federales de San Luis Potosí");
        ToolTipManager.sharedInstance().registerComponent(this);
        var raton = new MouseAdapter() {
            private Point inicio, anterior;
            private boolean arrastrando;
            /** {@inheritDoc} */
            @Override public void mousePressed(MouseEvent e) {
                if (!javax.swing.SwingUtilities.isLeftMouseButton(e)) return;
                requestFocusInWindow();
                inicio = anterior = e.getPoint();
                arrastrando = false;
            }
            /** {@inheritDoc} */
            @Override public void mouseDragged(MouseEvent e) {
                if (inicio == null) return;
                if (!arrastrando && inicio.distance(e.getPoint()) < 4) return;
                arrastrando = true;
                centroX -= (e.getX() - anterior.x) / escala();
                centroY -= (e.getY() - anterior.y) / escala();
                anterior = e.getPoint();
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                repaint();
            }
            /** {@inheritDoc} */
            @Override public void mouseReleased(MouseEvent e) {
                if (inicio == null) return;
                if (!arrastrando && alUbicar != null) {
                    double x = centroX + (e.getX() - getWidth() / 2.0) / escala();
                    double y = centroY + (e.getY() - getHeight() / 2.0) / escala();
                    if (estado.contains(x, y)) {
                        var accion = alUbicar;
                        elegirUbicacion(null);
                        accion.accept(new Punto(x / ASPECTO, -y));
                    } else java.awt.Toolkit.getDefaultToolkit().beep();
                } else if (!arrastrando) alSeleccionar.accept(elementoEn(e.getPoint()));
                inicio = null;
                setCursor(alUbicar == null ? Cursor.getDefaultCursor() : Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
            }
            /** {@inheritDoc} */
            @Override public void mouseMoved(MouseEvent e) {
                setCursor(Cursor.getPredefinedCursor(alUbicar != null ? Cursor.CROSSHAIR_CURSOR : elementoEn(e.getPoint()) == null
                        ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
            }
            /** {@inheritDoc} */
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                ampliar(Math.pow(1.23, -e.getPreciseWheelRotation()), e.getPoint());
            }
        };
        addMouseListener(raton);
        addMouseMotionListener(raton);
        addMouseWheelListener(raton);
        vistaEstatal();
    }

    /** Sustituye la red sin cambiar el zoom, el contorno ni el centro del mapa. */
    void actualizarRed(RedCarretera nueva) {
        red = nueva;
        porPrioridad = red.nodos().stream().sorted(Comparator.comparingInt(Nodo::prioridad)).toList();
        seleccionar(null, false);
    }

    /** Recoge el próximo clic en el estado como coordenada de una ciudad nueva. */
    void elegirUbicacion(Consumer<Punto> accion) {
        alUbicar = accion;
        setCursor(Cursor.getPredefinedCursor(accion == null ? Cursor.DEFAULT_CURSOR : Cursor.CROSSHAIR_CURSOR));
    }

    /** Restaura la escala y el encuadre iniciales del estado. */
    void vistaEstatal() {
        centroX = limites.getCenterX();
        centroY = limites.getCenterY();
        zoom = 1;
        repaint();
    }

    /** Ajusta el zoom alrededor del punto de referencia de la vista. */
    void ampliar(double factor) {
        ampliar(factor, new Point(getWidth() / 2, getHeight() / 2));
    }

    /** Ajusta el zoom alrededor del punto de referencia de la vista. */
    private void ampliar(double factor, Point ancla) {
        double anterior = escala();
        zoom = Math.clamp(zoom * factor, 0.65, 90);
        centroX += (ancla.x - getWidth() / 2.0) * (1 / anterior - 1 / escala());
        centroY += (ancla.y - getHeight() / 2.0) * (1 / anterior - 1 / escala());
        repaint();
    }

    /** Resalta una carretera, localidad o tramo y opcionalmente lo encuadra. */
    void seleccionar(Elemento elemento, boolean enfocar) {
        distanciaFinal.setVisible(false);
        origen = destino = null;
        paso = null;
        seleccion = elemento;
        destacados = switch (elemento) {
            case Ruta r -> red.tramosDe(r);
            case Nodo n -> red.conexiones(n);
            case Tramo t -> List.of(t);
            case null -> List.of();
        };
        nodosActivos = new HashSet<>();
        for (Tramo t : destacados) {
            nodosActivos.add(t.origen());
            nodosActivos.add(t.destino());
        }
        if (enfocar) encuadrarDestacados();
        repaint();
    }

    /** Ajusta la vista a los extremos y tramos destacados por la ejecución. */
    void encuadrarDestacados() {
        if (destacados.isEmpty()) return;
        Rectangle2D caja = null;
        for (Tramo tramo : destacados) {
            Rectangle2D otra = camino(tramo.trazado()).getBounds2D();
            caja = caja == null ? otra : caja.createUnion(otra);
        }
        centroX = caja.getCenterX();
        centroY = caja.getCenterY();
        double ajusteX = (getWidth() - 150) / Math.max(0.05, caja.getWidth());
        double ajusteY = (getHeight() - 90) / Math.max(0.05, caja.getHeight());
        zoom = Math.clamp(Math.min(ajusteX, ajusteY) / escalaBase(), 0.8, 45);
        repaint();
    }

    /** Calcula la escala que permite encajar el contorno en el panel. */
    private double escalaBase() {
        return Math.max(1, Math.min((getWidth() - 88) / limites.getWidth(),
                (getHeight() - 50) / limites.getHeight()));
    }

    /** Combina la escala de encuadre con el zoom elegido. */
    private double escala() { return escalaBase() * zoom; }

    /** Convierte una secuencia de puntos geográficos en un trazado para dibujo. */
    private static Path2D camino(List<Punto> puntos) {
        Path2D path = new Path2D.Double();
        Punto inicio = puntos.getFirst();
        path.moveTo(inicio.lon() * ASPECTO, -inicio.lat());
        for (int i = 1; i < puntos.size(); i++) {
            Punto p = puntos.get(i);
            path.lineTo(p.lon() * ASPECTO, -p.lat());
        }
        return path;
    }

    /** Construye la transformación desde coordenadas geográficas a pantalla. */
    private AffineTransform proyeccion() {
        var a = AffineTransform.getTranslateInstance(getWidth() / 2.0, getHeight() / 2.0);
        a.scale(escala(), escala());
        a.translate(-centroX, -centroY);
        return a;
    }

    /** Proyecta una localidad o punto del trazado al área visible. */
    private Point2D pantalla(Punto p) {
        return new Point2D.Double(getWidth() / 2.0 + (p.lon() * ASPECTO - centroX) * escala(),
                getHeight() / 2.0 + (-p.lat() - centroY) * escala());
    }

    /** Identifica la localidad o el tramo bajo el puntero. */
    private Elemento elementoEn(Point punto) {
        Nodo cerca = null;
        double minimo = 8;
        for (Nodo n : porPrioridad) {
            double d = pantalla(n.punto()).distance(punto);
            if (d < minimo) { minimo = d; cerca = n; }
        }
        if (cerca != null) return cerca;
        Tramo mejor = null;
        minimo = 6;
        for (Tramo t : red.tramos()) {
            Point2D anterior = pantalla(t.origen().punto());
            for (int i = 1; i < t.trazado().size(); i++) {
                Point2D actual = pantalla(t.trazado().get(i));
                double d = Line2D.ptSegDist(anterior.getX(), anterior.getY(),
                        actual.getX(), actual.getY(), punto.x, punto.y);
                if (d < minimo) { minimo = d; mejor = t; }
                anterior = actual;
            }
        }
        return mejor;
    }

    /** {@inheritDoc} */
    @Override public String getToolTipText(MouseEvent e) {
        return switch (elementoEn(e.getPoint())) {
            case Nodo n -> n.nombre();
            case Tramo t -> t.codigo() + " · " + t.origen().nombre() + " — " + t.destino().nombre()
                    + (distanciaFinal.isVisible() ? "" : " · " + t.peso());
            case null, default -> null;
        };
    }

    /** {@inheritDoc} */
    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Shape borde = proyeccion().createTransformedShape(estado);
        g.setColor(TERRENO);
        g.fill(borde);
        cuadricula(g);
        g.setColor(new Color(0x9AAB92));
        g.setStroke(new BasicStroke(1.3f));
        g.draw(borde);
        if (zoom < 2) {
            estadoVecino(g, "Z A C A T E C A S", -102.45, 23.10);
            estadoVecino(g, "N U E V O   L E Ó N", -100.08, 23.88);
            estadoVecino(g, "T A M A U L I P A S", -99.10, 23.15);
            estadoVecino(g, "G U A N A J U A T O", -101.29, 21.38);
            estadoVecino(g, "Q U E R É T A R O", -99.77, 21.22);
        }
        for (Tramo t : red.tramos()) if (!destacados.contains(t)) carretera(g, t, false);
        for (Tramo t : destacados) carretera(g, t, true);
        if (paso != null && paso.elegido() != null) {
            Tramo actual = paso.elegido();
            g.setColor(destacados.contains(actual) ? new Color(0xB96514) : new Color(0xAD3746));
            g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(proyeccion().createTransformedShape(camino(actual.trazado())));
        }
        List<Rectangle> ocupadas = new ArrayList<>();
        if (distanciaFinal.isVisible()) ocupadas.add(distanciaFinal.getBounds());
        for (Nodo n : porPrioridad.reversed()) {
            Point2D p = pantalla(n.punto());
            boolean activo = seleccion == null && paso == null || nodosActivos.contains(n);
            double radio = n == seleccion ? 6.5 : n.prioridad() == 0 ? 4.6 : activo ? 2.7 : 1.6;
            var marca = new Ellipse2D.Double(p.getX()-radio, p.getY()-radio, radio*2, radio*2);
            g.setColor(activo ? Color.WHITE : PAPEL);
            g.fill(marca);
            g.setColor(activo ? TINTA : APAGADO);
            g.setStroke(new BasicStroke(n.prioridad()==0 || n == seleccion ? 2.3f : 1.25f));
            g.draw(marca);
            if (n == seleccion) {
                g.setColor(new Color(0x16816E));
                g.fill(new Ellipse2D.Double(p.getX()-3, p.getY()-3, 6, 6));
            }
            ocupadas.add(marca.getBounds());
        }
        if (origen != null) ocupadas.add(cajaMarcador(g, origen, origen.equals(destino) ? "A/B" : "A"));
        if (destino != null && !destino.equals(origen)) ocupadas.add(cajaMarcador(g,destino,"B"));
        if (seleccion instanceof Nodo n) etiqueta(g, n, ocupadas, true);
        for (Nodo n : porPrioridad) {
            if (n == seleccion || ((seleccion != null || paso != null) && !nodosActivos.contains(n))) continue;
            if (n.prioridad() <= (zoom > 3 || seleccion != null ? 4 : zoom > 1.4 ? 2 : 1)) {
                etiqueta(g, n, ocupadas, n.prioridad() == 0);
            }
        }
        if (!distanciaFinal.isVisible()) {
            if (verPesos) rotulosDePeso(g, ocupadas);
            else rotulosDeRuta(g, ocupadas);
        }
        if (origen != null) marcador(g, origen, origen.equals(destino) ? "A/B" : "A", TINTA);
        if (destino != null && !destino.equals(origen)) marcador(g,destino,"B",new Color(0x784876));
        if (paso != null && paso.actual() != null) {
            Point2D p = pantalla(paso.actual().punto());
            g.setStroke(new BasicStroke(2));
            g.setColor(new Color(0xB96514));
            g.drawOval((int)p.getX()-7,(int)p.getY()-7,14,14);
        }
        norte(g);
        g.dispose();
    }

    /** Dibuja un tramo con el estilo de su corredor y su estado de selección. */
    private void carretera(Graphics2D g, Tramo t, boolean destacado) {
        Shape s = proyeccion().createTransformedShape(camino(t.trazado()));
        boolean activo = destacado || seleccion == null && paso == null;
        Ruta ruta = seleccion instanceof Ruta r && destacado ? r : t.rutas().getFirst();
        float ancho = destacado ? 4 : activo ? 2.5f : 1.3f;
        if (activo) {
            g.setColor(PAPEL);
            g.setStroke(new BasicStroke(ancho + 2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(s);
        }
        g.setColor(!activo ? APAGADO : paso != null ? new Color(0x147663) : new Color(ruta.colorRgb()));
        g.setStroke(new BasicStroke(ancho, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10,
                t.centavos() > 0 ? new float[]{5, 4} : null, 0));
        g.draw(s);
    }

    /** Sitúa el nombre de una localidad considerando el espacio ocupado. */
    private void etiqueta(Graphics2D g, Nodo n, List<Rectangle> ocupadas, boolean forzar) {
        Point2D p = pantalla(n.punto());
        int x = (int)p.getX(), y = (int)p.getY();
        if (!getVisibleRect().contains(x,y)) return;
        g.setFont(Presentacion.fuente(n.prioridad() == 0 || forzar ? Font.BOLD : Font.PLAIN,
                n.prioridad() == 0 ? 14 : 12));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(n.nombre())+6, h = fm.getHeight();
        int[][] posiciones = {{x+7,y-h-2},{x+7,y+3},{x-w-7,y-h-2},{x-w-7,y+3},{x-w/2,y-h-8},{x-w/2,y+8}};
        for (int[] pos : posiciones) {
            Rectangle caja = new Rectangle(pos[0], pos[1], w, h);
            if (!getVisibleRect().contains(caja) || choca(ocupadas,caja)) continue;
            int tx = caja.x+3, ty = caja.y+fm.getAscent();
            Shape letras = g.getFont().createGlyphVector(g.getFontRenderContext(), n.nombre()).getOutline(tx,ty);
            g.setColor(PAPEL);
            g.setStroke(new BasicStroke(3.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(letras);
            g.setColor(TINTA);
            g.fill(letras);
            ocupadas.add(caja);
            return;
        }
        if (forzar) {
            // En un entronque denso, conserva el nombre de la ciudad o del nodo seleccionado.
            int tx = Math.clamp(x-w-12, 3, Math.max(3,getWidth()-w-4));
            int ty = Math.clamp(n == origen || n == destino ? y+h+5 : y-4, h+3, Math.max(h+3,getHeight()-4));
            Rectangle caja = new Rectangle(tx,ty-h+3,w,h);
            g.setColor(PAPEL);
            g.fillRoundRect(caja.x,caja.y,w,h,6,6);
            g.setColor(TINTA);
            g.drawString(n.nombre(),tx+3,ty);
            ocupadas.add(caja);
        }
    }

    /** Comprueba si el rótulo propuesto se superpone con otro. */
    private static boolean choca(List<Rectangle> cajas, Rectangle caja) {
        return cajas.stream().anyMatch(caja::intersects);
    }

    /** Calcula el rectángulo ocupado por la letra del marcador. */
    private Rectangle cajaMarcador(Graphics2D g, Nodo n, String letra) {
        Point2D p = pantalla(n.punto());
        g.setFont(Presentacion.fuente(Font.BOLD,11));
        int w = g.getFontMetrics().stringWidth(letra)+10, x = (int)p.getX(), y = (int)p.getY();
        return new Rectangle(x-w/2,y-23,w,17);
    }

    /** Dibuja un marcador de origen o destino en la localidad indicada. */
    private void marcador(Graphics2D g, Nodo n, String letra, Color color) {
        Rectangle caja = cajaMarcador(g,n,letra);
        Point2D p = pantalla(n.punto());
        g.setColor(color);
        g.fillOval((int)p.getX()-4,(int)p.getY()-4,8,8);
        g.fillRoundRect(caja.x,caja.y,caja.width,caja.height,6,6);
        g.setColor(Color.WHITE);
        g.drawString(letra,caja.x+5,caja.y+13);
    }

    /** Coloca las distancias de los tramos que caben en la vista. */
    private void rotulosDePeso(Graphics2D g, List<Rectangle> ocupadas) {
        g.setFont(Presentacion.fuente(Font.BOLD, 10));
        List<Tramo> candidatos = destacados.isEmpty() ? red.tramos() : destacados;
        for (Tramo t : candidatos) {
            List<Punto> puntos = t.trazado();
            Point2D anterior = pantalla(puntos.getFirst()), centro = anterior;
            double mayor = 0;
            for (int i=1; i<puntos.size(); i++) {
                Point2D p = pantalla(puntos.get(i));
                double largo = anterior.distance(p);
                if (largo > mayor) {
                    mayor = largo;
                    centro = new Point2D.Double((anterior.getX()+p.getX())/2, (anterior.getY()+p.getY())/2);
                }
                anterior = p;
            }
            String texto = t.peso();
            int w = g.getFontMetrics().stringWidth(texto)+8;
            int x = (int)centro.getX(), y = (int)centro.getY();
            for (int offset : new int[]{-8,-25,9,-42,26}) {
                Rectangle caja = new Rectangle(x-w/2,y+offset,w,16);
                if (!getVisibleRect().contains(caja) || choca(ocupadas,caja)) continue;
                g.setStroke(new BasicStroke(1));
                g.setColor(new Color(0x8D9F90));
                if (offset != -8) g.drawLine(x,y,x,caja.y+8);
                g.setColor(PAPEL);
                g.fillRoundRect(caja.x,caja.y,w,16,5,5);
                g.setColor(new Color(0xB9C5B7));
                g.drawRoundRect(caja.x,caja.y,w,16,5,5);
                g.setColor(TINTA);
                g.drawString(texto,caja.x+4,caja.y+12);
                ocupadas.add(caja);
                break;
            }
        }
    }

    /** Coloca las claves de carretera evitando los rótulos existentes. */
    private void rotulosDeRuta(Graphics2D g, List<Rectangle> ocupadas) {
        Set<Ruta> dibujadas = new HashSet<>();
        g.setFont(Presentacion.fuente(Font.BOLD, 10));
        for (Tramo t : seleccion == null ? red.tramos() : destacados) {
            Ruta r = seleccion instanceof Ruta elegida ? elegida : t.rutas().getFirst();
            if (r.clave().isEmpty() || dibujadas.contains(r)) continue;
            Point2D a = pantalla(t.origen().punto()), b = pantalla(t.destino().punto());
            if (a.distance(b) < 56) continue;
            List<Punto> puntos = t.trazado();
            int medio = puntos.size() / 2;
            a = pantalla(puntos.get(medio-1));
            b = pantalla(puntos.get(medio));
            String clave = r.clave();
            int w = g.getFontMetrics().stringWidth(clave) + 10;
            Rectangle caja = new Rectangle((int)((a.getX()+b.getX()-w)/2),
                    (int)((a.getY()+b.getY())/2)-8, w, 16);
            if (!getVisibleRect().contains(caja) || choca(ocupadas, caja)) continue;
            g.setColor(PAPEL);
            g.fillRoundRect(caja.x,caja.y,w,16,6,6);
            g.setStroke(new BasicStroke(1));
            g.setColor(new Color(r.colorRgb()));
            g.drawRoundRect(caja.x,caja.y,w,16,6,6);
            g.drawString(clave,caja.x+5,caja.y+12);
            ocupadas.add(caja);
            dibujadas.add(r);
        }
    }

    /** Dibuja las referencias geográficas del fondo. */
    private void cuadricula(Graphics2D g) {
        double paso = zoom > 15 ? 0.05 : zoom > 4 ? 0.1 : 0.5;
        double izq = (centroX - getWidth() / (2*escala())) / ASPECTO;
        double sup = -centroY + getHeight() / (2*escala());
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(85,108,83,23));
        for (double lon = Math.ceil(izq/paso)*paso; lon < izq+getWidth()/escala()/ASPECTO; lon+=paso) {
            int x = (int)pantalla(new Punto(lon,0)).getX();
            g.drawLine(x,0,x,getHeight());
        }
        for (double lat = Math.floor(sup/paso)*paso; lat > sup-getHeight()/escala(); lat-=paso) {
            int y = (int)pantalla(new Punto(0,lat)).getY();
            g.drawLine(0,y,getWidth(),y);
        }
    }

    /** Sitúa el nombre de un estado vecino en sus coordenadas de referencia. */
    private void estadoVecino(Graphics2D g, String nombre, double lon, double lat) {
        Point2D p = pantalla(new Punto(lon,lat));
        g.setFont(Presentacion.fuente(Font.PLAIN,10));
        g.setColor(new Color(0x77836E));
        g.drawString(nombre,(int)p.getX()-g.getFontMetrics().stringWidth(nombre)/2,(int)p.getY());
    }

    /** Dibuja la indicación de orientación en el mapa. */
    private void norte(Graphics2D g) {
        int x = getWidth()-30;
        g.setColor(TINTA);
        g.setFont(Presentacion.fuente(Font.BOLD,11));
        g.drawString("N",x-4,22);
        g.fillPolygon(new int[]{x,x-5,x,x+5},new int[]{28,46,42,46},4);
    }
}
