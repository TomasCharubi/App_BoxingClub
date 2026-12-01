package Interfaces;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

/**
 * Renderizador visual de pastillas / chips de estado (Badges) para tablas Swing.
 * Convierte textos de estado ("Aprobado", "Pendiente", "Rechazado", "Cancelado", "Sí", "No", etc.)
 * en cápsulas redondeadas elegantes con colores suaves y tipografía contrastante.
 */
public class BadgeRenderer extends DefaultTableCellRenderer {

    // Paletas suaves estilo Design System
    private static final Color VERDE_BG     = new Color(220, 252, 231);
    private static final Color VERDE_BORDE  = new Color(134, 239, 172);
    private static final Color VERDE_TEXTO  = new Color(21, 128, 61);

    private static final Color AMBAR_BG     = new Color(254, 243, 199);
    private static final Color AMBAR_BORDE  = new Color(253, 224, 71);
    private static final Color AMBAR_TEXTO  = new Color(180, 83, 9);

    private static final Color ROJO_BG      = new Color(254, 226, 226);
    private static final Color ROJO_BORDE   = new Color(252, 165, 165);
    private static final Color ROJO_TEXTO   = new Color(185, 28, 28);

    private static final Color SLATE_BG     = new Color(241, 245, 249);
    private static final Color SLATE_BORDE  = new Color(203, 213, 225);
    private static final Color SLATE_TEXTO  = new Color(71, 85, 105);

    private static final Font FUENTE_BADGE = new Font("Segoe UI", Font.BOLD, 11);

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
            boolean isSelected, boolean hasFocus, int row, int column) {

        final String texto = (value != null) ? value.toString().trim() : "";
        if (texto.isEmpty() || "—".equals(texto)) {
            return super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        }

        final Color rowBg = isSelected
                ? table.getSelectionBackground()
                : (row % 2 == 0 ? Color.WHITE : new Color(242, 246, 252));

        return new JPanel() {
            {
                setOpaque(true);
                setBackground(rowBg);
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

                String tLower = texto.toLowerCase();
                Color bgBadge, borderBadge, textBadge;
                String dotSymbol = "● ";

                if (tLower.contains("aprob") || tLower.equals("sí") || tLower.equals("si") || tLower.contains("activo") || tLower.contains("al día")) {
                    bgBadge = VERDE_BG;
                    borderBadge = VERDE_BORDE;
                    textBadge = VERDE_TEXTO;
                } else if (tLower.contains("pendient")) {
                    bgBadge = AMBAR_BG;
                    borderBadge = AMBAR_BORDE;
                    textBadge = AMBAR_TEXTO;
                } else if (tLower.contains("rechaz") || tLower.equals("no") || tLower.contains("inactiv") || tLower.contains("vencid")) {
                    bgBadge = ROJO_BG;
                    borderBadge = ROJO_BORDE;
                    textBadge = ROJO_TEXTO;
                } else {
                    bgBadge = SLATE_BG;
                    borderBadge = SLATE_BORDE;
                    textBadge = SLATE_TEXTO;
                    dotSymbol = "";
                }

                String etiqueta = dotSymbol + texto;

                g2.setFont(FUENTE_BADGE);
                FontMetrics fm = g2.getFontMetrics();

                int badgeW = fm.stringWidth(etiqueta) + 20;
                int badgeH = 22;
                int bx = (getWidth() - badgeW) / 2;
                int by = (getHeight() - badgeH) / 2;

                // Fondo de la cápsula
                g2.setColor(bgBadge);
                g2.fillRoundRect(bx, by, badgeW, badgeH, 12, 12);

                // Borde suave
                g2.setColor(borderBadge);
                g2.setStroke(new BasicStroke(1.0f));
                g2.drawRoundRect(bx, by, badgeW - 1, badgeH - 1, 12, 12);

                // Texto centrado
                g2.setColor(textBadge);
                int ty = by + (badgeH - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(etiqueta, bx + 10, ty);

                g2.dispose();
            }
        };
    }
}

