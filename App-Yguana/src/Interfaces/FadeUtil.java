package Interfaces;

import javax.swing.*;
import java.awt.*;

/**
 * Utilidad para transiciones de fade-in y fade-out en ventanas.
 * Usa setOpacity() + Swing Timer para animar suavemente la opacidad.
 *
 * Uso:
 *   FadeUtil.fadeIn(ventana);
 *   FadeUtil.fadeOut(ventana, () -> { dispose(); otraVentana.setVisible(true); });
 */
public class FadeUtil {

    private static final int DURACION_MS  = 200;  // duración total del fade
    private static final int INTERVALO_MS = 16;   // ~60 fps
    private static final int PASOS = DURACION_MS / INTERVALO_MS;

    /**
     * Hace aparecer la ventana con un efecto de fade-in suave.
     * La ventana debe estar INVISIBLE antes de llamar a este método.
     */
    public static void fadeIn(Window ventana) {
        // Verificar soporte de opacidad
        if (!GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice()
                .isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.TRANSLUCENT)) {
            ventana.setVisible(true);
            return;
        }

        ventana.setOpacity(0f);
        ventana.setVisible(true);

        final float[] opacidad = {0f};
        Timer timer = new Timer(INTERVALO_MS, null);
        timer.addActionListener(e -> {
            opacidad[0] += 1f / PASOS;
            if (opacidad[0] >= 1f) {
                opacidad[0] = 1f;
                timer.stop();
            }
            try { ventana.setOpacity(opacidad[0]); } catch (Exception ignored) {}
        });
        timer.start();
    }

    /**
     * Hace desaparecer la ventana con un efecto de fade-out suave,
     * y ejecuta la acción {@code alTerminar} cuando el fade termina.
     */
    public static void fadeOut(Window ventana, Runnable alTerminar) {
        if (!GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice()
                .isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.TRANSLUCENT)) {
            if (alTerminar != null) alTerminar.run();
            return;
        }

        final float[] opacidad = {1f};
        Timer timer = new Timer(INTERVALO_MS, null);
        timer.addActionListener(e -> {
            opacidad[0] -= 1f / PASOS;
            if (opacidad[0] <= 0f) {
                opacidad[0] = 0f;
                timer.stop();
                try { ventana.setOpacity(1f); } catch (Exception ignored) {}
                if (alTerminar != null) alTerminar.run();
                return;
            }
            try { ventana.setOpacity(opacidad[0]); } catch (Exception ignored) {}
        });
        timer.start();
    }

    /**
     * Variante que oculta la ventana origen con fade-out,
     * luego muestra la ventana destino con fade-in.
     */
    public static void transicion(Window origen, Window destino) {
        fadeOut(origen, () -> {
            origen.setVisible(false);
            fadeIn(destino);
        });
    }
}

