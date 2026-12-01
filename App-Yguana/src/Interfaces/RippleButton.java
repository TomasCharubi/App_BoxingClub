package Interfaces;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Efecto ripple estilo Material Design.
 * Se puede usar como componente directo (new RippleButton("Texto"))
 * o como animación acoplable a cualquier botón con RippleButton.Animator.
 */
public class RippleButton extends JButton {

    private final Animator animator;

    public RippleButton() {
        this("");
    }

    public RippleButton(String texto) {
        super(texto);
        this.animator = new Animator(this, new Color(255, 255, 255, 90));
    }

    public void setRippleColor(Color color) {
        animator.setColor(color);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        animator.paint(g, 16);
    }

    /**
     * Animador de ripple reutilizable en cualquier botón con paintComponent personalizado.
     */
    public static class Animator {
        private final JComponent comp;
        private Color rippleColor;
        private int rippleX, rippleY, rippleSize;
        private float rippleAlpha = 0f;
        private Timer timer;

        public Animator(JComponent comp, Color rippleColor) {
            this.comp = comp;
            this.rippleColor = rippleColor;
            comp.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    rippleX = e.getX();
                    rippleY = e.getY();
                    int dx = Math.max(rippleX, comp.getWidth() - rippleX);
                    int dy = Math.max(rippleY, comp.getHeight() - rippleY);
                    rippleSize = (int) (Math.sqrt(dx * dx + dy * dy) * 2.2);
                    rippleAlpha = 1f;

                    if (timer != null) timer.stop();
                    timer = new Timer(16, ev -> {
                        rippleAlpha -= 0.045f;
                        if (rippleAlpha <= 0f) {
                            rippleAlpha = 0f;
                            timer.stop();
                        }
                        comp.repaint();
                    });
                    timer.start();
                }
            });
        }

        public void setColor(Color color) {
            this.rippleColor = color;
        }

        public void paint(Graphics g, int arc) {
            if (rippleAlpha <= 0f) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (arc > 0) {
                g2.setClip(new RoundRectangle2D.Float(0, 0, comp.getWidth(), comp.getHeight(), arc, arc));
            } else {
                g2.setClip(0, 0, comp.getWidth(), comp.getHeight());
            }
            int alpha = (int) (rippleColor.getAlpha() * rippleAlpha);
            g2.setColor(new Color(rippleColor.getRed(), rippleColor.getGreen(), rippleColor.getBlue(), alpha));
         
             g2.dispose();
        }
    }
}
