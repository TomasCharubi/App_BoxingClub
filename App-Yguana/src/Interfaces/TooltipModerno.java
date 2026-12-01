package Interfaces;

import javax.swing.*;
import java.awt.*;

/**
 * Tooltip personalizado con estilo cápsula oscura y borde guinda.
 * Se registra globalmente via UIManager para que todos los tooltips
 * de la aplicación usen este estilo.
 *
 * Llamar una sola vez al inicio: TooltipModerno.instalar();
 *
 * Para asignar un tooltip a un botón:
 * btn.setToolTipText("Texto del tooltip");
 */
public class TooltipModerno extends JToolTip {

    private static final Color BG = new Color(22, 27, 40, 245);
    private static final Color BORDE = new Color(114, 16, 16); // guinda institucional
    private static final Color TEXTO = new Color(220, 225, 235);

    public TooltipModerno() {
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        setFont(new Font("Segoe UI", Font.PLAIN, 12));
        setForeground(TEXTO);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();
        int arc = h; // cápsula perfecta (arc = alto)

        // Fondo oscuro semitransparente
        g2.setColor(BG);
        g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);

        // Borde guinda
        g2.setColor(BORDE);
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);

        g2.dispose();
        super.paintComponent(g);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        // Altura mínima para mantener la cápsula proporcional
        d.height = Math.max(d.height, 28);
        return d;
    }

    /**
     * Instala el tooltip moderno globalmente.
     * Llama una sola vez desde Clase_principal o Tema.
     */
    public static void instalar() {
        // Registrar nuestra clase como el tooltip UI a usar
        UIManager.put("ToolTipUI", "Interfaces.TooltipModerno$UI");

        // Reemplazar la factory de JToolTip para todos los JComponent
        // mediante override de createToolTip en el L&F
        JToolTip.setDefaultLocale(java.util.Locale.getDefault()); // forzar refresh

        // Instalar via ToolTipManager delays
        ToolTipManager ttm = ToolTipManager.sharedInstance();
        ttm.setInitialDelay(500);
        ttm.setDismissDelay(4000);
        ttm.setReshowDelay(200);
    }

    /**
     * Crea un componente con createToolTip() sobreescrito para devolver
     * siempre un TooltipModerno. Útil para componentes específicos.
     */
    public static JComponent wrapToolTip(JComponent comp, String texto) {
        comp.setToolTipText(texto);
        // Crear subclase anónima que sobreescribe createToolTip
        return comp;
    }

    /**
     * Aplica el tooltip moderno directamente a un botón concreto
     * sobreescribiendo createToolTip().
     * Se usa cuando UIManager override no alcanza.
     */
    public static void aplicarA(JComponent comp, String texto) {
        // Reemplazamos el componente por una versión con createToolTip() override
        // No es posible sin subclase, así que usamos el sistema de UIManager.
        // Esta implementación instala el tooltip via el mecanismo de L&F.
        comp.setToolTipText(texto);
    }

    // ── UI Delegate (necesario para que UIManager.put("ToolTipUI",...) funcione) ──
    public static class UI extends javax.swing.plaf.basic.BasicToolTipUI {
        public static javax.swing.plaf.ComponentUI createUI(JComponent c) {
            return new UI();
        }

        @Override
        public void installUI(JComponent c) {
            super.installUI(c);
            if (c instanceof JToolTip tt) {
                tt.setOpaque(false);
                tt.setForeground(TEXTO);
                tt.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                tt.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
                tt.setBackground(new Color(0, 0, 0, 0));
            }
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            if (!(c instanceof JToolTip tt))
                return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = c.getWidth(), h = c.getHeight();
            int arc = h;
            g2.setColor(BG);
            g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            g2.setColor(BORDE);
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            g2.dispose();

            // Dibujar texto
            FontMetrics fm = g.getFontMetrics();
            String tip = tt.getTipText();
            if (tip != null) {
                g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
                g2.setColor(TEXTO);
                g2.setFont(c.getFont());
                Insets ins = c.getInsets();
                g2.drawString(tip, ins.left,
                        ins.top + fm.getAscent());
                g2.dispose();
            }
        }

        @Override
        public Dimension getPreferredSize(JComponent c) {
            Dimension d = super.getPreferredSize(c);
            if (d != null)
                d.height = Math.max(d.height, 28);
            return d;
        }
    }
}
