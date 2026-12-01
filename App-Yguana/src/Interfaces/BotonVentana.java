package Interfaces;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Componente gráfico estilizado para los botones de control de ventana
 * (Minimizar y Cerrar).
 * Diseño moderno tipo pastilla/cápsula con renderizado vectorial nítido,
 * bordes suaves, micro-sombra y transiciones de color atractivas para máxima
 * visibilidad.
 */
public class BotonVentana extends JButton {

    public enum Tipo {
        MINIMIZAR,
        CERRAR
    }

    private final Tipo tipo;
    private boolean hover = false;
    private boolean pressed = false;

    // ── Paleta de Colores ─────────────────────────────────────────────────────
    // Estado Normal (Reposo): Cápsula blanca satinada con micro-borde y sombra
    private static final Color BG_NORMAL = new Color(255, 255, 255, 235);
    private static final Color BORDE_NORMAL = new Color(200, 212, 228, 220);
    private static final Color SOMBRA_NORMAL = new Color(0, 0, 0, 30);

    // Minimizar
    private static final Color ICONO_MIN_NORMAL = new Color(18, 45, 88);
    private static final Color BG_MIN_HOVER = new Color(25, 60, 110);
    private static final Color BG_MIN_PRESSED = new Color(15, 38, 72);
    private static final Color BORDE_MIN_HOVER = new Color(18, 48, 90);

    // Cerrar
    private static final Color ICONO_CLOSE_NORMAL = new Color(180, 25, 25);
    private static final Color BG_CLOSE_HOVER = new Color(220, 38, 38);
    private static final Color BG_CLOSE_PRESSED = new Color(155, 20, 20);
    private static final Color BORDE_CLOSE_HOVER = new Color(185, 25, 25);

    public BotonVentana(Tipo tipo) {
        this.tipo = tipo;
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setToolTipText(tipo == Tipo.MINIMIZAR ? "Minimizar" : "Cerrar");
        setPreferredSize(new Dimension(42, 34));
        setSize(42, 34);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    pressed = true;
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    public static BotonVentana crearMinimizar(int x, int y) {
        BotonVentana btn = new BotonVentana(Tipo.MINIMIZAR);
        btn.setBounds(x, y, 42, 34);
        return btn;
    }

    public static BotonVentana crearCerrar(int x, int y) {
        BotonVentana btn = new BotonVentana(Tipo.CERRAR);
        btn.setBounds(x, y, 42, 34);
        return btn;
    }

    public static BotonVentana crearMinimizar() {
        return new BotonVentana(Tipo.MINIMIZAR);
    }

    public static BotonVentana crearCerrar() {
        return new BotonVentana(Tipo.CERRAR);
    }

    public Tipo getTipo() {
        return tipo;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int w = getWidth();
        int h = getHeight();
        int pad = 2;
        int bw = w - pad * 2;
        int bh = h - pad * 2 - 1;
        int arc = 10;

        // Micro-sombra inferior para dar volumen y visibilidad sobre cualquier fondo
        if (!hover) {
            g2.setColor(SOMBRA_NORMAL);
            g2.fill(new RoundRectangle2D.Float(pad, pad + 1.5f, bw, bh, arc, arc));
        }

        // Color de fondo y trazo según estado
        Color bg;
        Color border;
        Color iconColor;

        if (tipo == Tipo.CERRAR) {
            if (pressed) {
                bg = BG_CLOSE_PRESSED;
                border = BORDE_CLOSE_HOVER;
                iconColor = Color.WHITE;
            } else if (hover) {
                bg = BG_CLOSE_HOVER;
                border = BORDE_CLOSE_HOVER;
                iconColor = Color.WHITE;
            } else {
                bg = BG_NORMAL;
                border = BORDE_NORMAL;
                iconColor = ICONO_CLOSE_NORMAL;
            }
        } else {
            if (pressed) {
                bg = BG_MIN_PRESSED;
                border = BORDE_MIN_HOVER;
                iconColor = Color.WHITE;
            } else if (hover) {
                bg = BG_MIN_HOVER;
                border = BORDE_MIN_HOVER;
                iconColor = Color.WHITE;
            } else {
                bg = BG_NORMAL;
                border = BORDE_NORMAL;
                iconColor = ICONO_MIN_NORMAL;
            }
        }

        // Pintar cápsula de fondo
        g2.setColor(bg);
        g2.fill(new RoundRectangle2D.Float(pad, pad, bw, bh, arc, arc));

        // Pintar borde sutil
        g2.setColor(border);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(new RoundRectangle2D.Float(pad + 0.6f, pad + 0.6f, bw - 1.2f, bh - 1.2f, arc, arc));

        // Dibujar icono vectorial nítido con trazo redondeado centrado
        g2.setColor(iconColor);
        float cx = w / 2.0f;
        float cy = (h - 1) / 2.0f;

        if (tipo == Tipo.MINIMIZAR) {
            // Guion horizontal estilizado de 14px de ancho
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            float len = 7.0f;
            g2.draw(new Line2D.Float(cx - len, cy, cx + len, cy));
        } else {
            // Cruz "X" estilizada de trazo fino redondeado
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            float r = 5.2f;
            g2.draw(new Line2D.Float(cx - r, cy - r, cx + r, cy + r));
            g2.draw(new Line2D.Float(cx + r, cy - r, cx - r, cy + r));
        }

        g2.dispose();
    }
}
