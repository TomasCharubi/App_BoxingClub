package Interfaces;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Utilidad centralizada de diálogos personalizados para el Polideportivo UNSE.
 * Reemplaza JOptionPane con diálogos de estilo oscuro/premium coherentes
 * con el diseño visual del resto de la aplicación.
 */
public class DialogoUtil {

    // ── Colores del design system ────────────────────────────────────────────────
    private static final Color BG_TOP       = new Color(28, 34, 48);
    private static final Color BG_BOT       = new Color(16, 20, 29);
    private static final Color COLOR_GUINDA = new Color(114, 16, 16);
    private static final Color COLOR_ERROR  = new Color(239, 68, 68);
    private static final Color COLOR_WARN   = new Color(245, 158, 11);
    private static final Color COLOR_INFO   = new Color(59, 130, 246);
    private static final Color COLOR_OK     = new Color(34, 197, 94);
    private static final Color TEXT_BODY    = new Color(203, 213, 225);
    private static final Color TEXT_TITLE   = Color.WHITE;

    // ── Tipos de diálogo ─────────────────────────────────────────────────────────
    public static final int ERROR       = 0;
    public static final int ADVERTENCIA = 1;
    public static final int INFO        = 2;
    public static final int EXITO       = 3;

    // ── API pública ──────────────────────────────────────────────────────────────

    /** Muestra un diálogo de error (borde rojo). */
    public static void error(Window padre, String mensaje, String titulo) {
        mostrar(padre, mensaje, titulo, ERROR);
    }

    /** Muestra un diálogo de advertencia (borde amarillo/naranja). */
    public static void advertencia(Window padre, String mensaje, String titulo) {
        mostrar(padre, mensaje, titulo, ADVERTENCIA);
    }

    /** Muestra un diálogo informativo (borde azul). */
    public static void info(Window padre, String mensaje, String titulo) {
        mostrar(padre, mensaje, titulo, INFO);
    }

    /** Muestra un diálogo de éxito (borde verde). */
    public static void exito(Window padre, String mensaje, String titulo) {
        mostrar(padre, mensaje, titulo, EXITO);
    }

    /**
     * Diálogo de confirmación Sí/No estilizado.
     * @return true si el usuario eligió "Sí".
     */
    public static boolean confirmar(Window padre, String mensaje, String titulo) {
        boolean[] resultado = {false};

        JDialog dlg = crearDialogo(padre, titulo);
        dlg.setSize(480, 260);
        dlg.setLocationRelativeTo(padre);

        Color acento = COLOR_WARN;

        JPanel panel = crearPanel(acento);

        JLabel lblTit = new JLabel(titulo, SwingConstants.CENTER);
        lblTit.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTit.setForeground(TEXT_TITLE);
        lblTit.setBounds(20, 20, 440, 24);
        panel.add(lblTit);

        JLabel lblMsg = new JLabel(
                "<html><center>" + mensaje.replace("\n", "<br>") + "</center></html>",
                SwingConstants.CENTER);
        lblMsg.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblMsg.setForeground(TEXT_BODY);
        lblMsg.setBounds(20, 50, 440, 115);
        panel.add(lblMsg);

        JButton btnSi = crearBoton("Sí", acento);
        btnSi.setBounds(105, 185, 125, 38);
        btnSi.addActionListener(e -> { resultado[0] = true; dlg.dispose(); });
        panel.add(btnSi);

        JButton btnNo = crearBotonSecundario("No");
        btnNo.setBounds(250, 185, 125, 38);
        btnNo.addActionListener(e -> dlg.dispose());
        panel.add(btnNo);

        dlg.setContentPane(panel);
        dlg.setVisible(true);
        return resultado[0];
    }

    // ── Implementación interna ───────────────────────────────────────────────────

    private static void mostrar(Window padre, String mensaje, String titulo, int tipo) {
        Color acento = switch (tipo) {
            case ERROR       -> COLOR_ERROR;
            case ADVERTENCIA -> COLOR_WARN;
            case EXITO       -> COLOR_OK;
            default          -> COLOR_INFO;
        };

        JDialog dlg = crearDialogo(padre, titulo);
        dlg.setSize(480, 260);
        dlg.setLocationRelativeTo(padre);

        JPanel panel = crearPanel(acento);

        // Ícono según tipo
        JPanel ico = crearIcono(tipo, acento);
        ico.setBounds(20, 18, 36, 36);
        panel.add(ico);

        JLabel lblTit = new JLabel(titulo, SwingConstants.LEFT);
        lblTit.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTit.setForeground(TEXT_TITLE);
        lblTit.setBounds(65, 20, 395, 24);
        panel.add(lblTit);

        // Separador
        JSeparator sep = new JSeparator();
        sep.setForeground(new Color(255, 255, 255, 25));
        sep.setBounds(20, 56, 440, 1);
        panel.add(sep);

        JLabel lblMsg = new JLabel(
                "<html><div style='width:420px; line-height: 1.35;'>" + mensaje.replace("\n", "<br>") + "</div></html>",
                SwingConstants.LEFT);
        lblMsg.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblMsg.setForeground(TEXT_BODY);
        lblMsg.setBounds(20, 64, 440, 120);
        panel.add(lblMsg);

        JButton btnOk = crearBoton("Aceptar", acento);
        btnOk.setBounds(170, 195, 140, 38);
        btnOk.addActionListener(e -> dlg.dispose());
        panel.add(btnOk);

        dlg.setContentPane(panel);
        dlg.setVisible(true);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────────

    private static JDialog crearDialogo(Window padre, String titulo) {
        JDialog dlg;
        if (padre instanceof Frame f) {
            dlg = new JDialog(f, titulo, true);
        } else if (padre instanceof Dialog d) {
            dlg = new JDialog(d, titulo, true);
        } else {
            dlg = new JDialog((Frame) null, titulo, true);
        }
        dlg.setUndecorated(true);
        dlg.setBackground(new Color(0, 0, 0, 0));
        return dlg;
    }

    private static JPanel crearPanel(Color acento) {
        return new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, BG_TOP, 0, getHeight(), BG_BOT));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g2.setColor(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 160));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 20, 20);
                g2.dispose();
            }
        };
    }

    private static JPanel crearIcono(int tipo, Color acento) {
        return new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                // Círculo de fondo
                g2.setColor(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 35));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 90));
                g2.setStroke(new BasicStroke(1.8f));
                g2.drawOval(1, 1, getWidth() - 2, getHeight() - 2);

                // Símbolo interior
                g2.setColor(acento);
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = getWidth() / 2, cy = getHeight() / 2;
                switch (tipo) {
                    case ERROR -> {
                        g2.drawLine(cx - 7, cy - 7, cx + 7, cy + 7);
                        g2.drawLine(cx + 7, cy - 7, cx - 7, cy + 7);
                    }
                    case ADVERTENCIA -> {
                        g2.drawLine(cx, cy - 9, cx, cy + 2);
                        g2.fillOval(cx - 2, cy + 6, 4, 4);
                    }
                    case EXITO -> {
                        g2.drawLine(cx - 8, cy, cx - 2, cy + 7);
                        g2.drawLine(cx - 2, cy + 7, cx + 8, cy - 6);
                    }
                    default -> {
                        g2.drawLine(cx, cy - 9, cx, cy - 5);
                        g2.drawLine(cx, cy - 1, cx, cy + 9);
                    }
                }
                g2.dispose();
            }
        };
    }

    private static JButton crearBoton(String texto, Color acento) {
        JButton btn = new JButton(texto) {
            private boolean hover = false;
            private final RippleButton.Animator ripple = new RippleButton.Animator(this, new Color(255, 255, 255, 120));
            {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { hover = true;  repaint(); }
                    @Override public void mouseExited (MouseEvent e) { hover = false; repaint(); }
                });
            }
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = hover ? acento.brighter() : acento;
                g2.setColor(base);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                if (hover) {
                    g2.setColor(new Color(255, 255, 255, 30));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                }
                g2.dispose();
                super.paintComponent(g);
                ripple.paint(g, 12);
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private static JButton crearBotonSecundario(String texto) {
        JButton btn = new JButton(texto) {
            private boolean hover = false;
            private final RippleButton.Animator ripple = new RippleButton.Animator(this, new Color(255, 255, 255, 80));
            {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { hover = true;  repaint(); }
                    @Override public void mouseExited (MouseEvent e) { hover = false; repaint(); }
                });
            }
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(hover ? new Color(70, 80, 100) : new Color(50, 60, 80));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(new Color(100, 116, 139));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
                ripple.paint(g, 12);
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(new Color(203, 213, 225));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }
}
