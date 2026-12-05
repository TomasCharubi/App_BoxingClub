package Run;

import com.formdev.flatlaf.FlatDarkLaf;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

public class Clase_principal {

    public static void configurarAspectoVisual() {
        // ── Colores institucionales de Yguana Boxing Club ─────────────────────────
        java.awt.Color VERDE_YGUANA = new java.awt.Color(145, 225, 25);
        java.awt.Color VERDE_HOVER = new java.awt.Color(165, 240, 45);
        java.awt.Color VERDE_PRESS = new java.awt.Color(115, 185, 20);
        java.awt.Color FONDO_OSCURO = new java.awt.Color(20, 22, 20);
        java.awt.Color FONDO_PANEL = new java.awt.Color(35, 40, 35);
        java.awt.Color TEXTO_BLANCO = java.awt.Color.WHITE;
        java.awt.Color TEXTO_GRIS = new java.awt.Color(200, 200, 200);
        java.awt.Color BLANCO = new java.awt.Color(80, 80, 80);

        // ── Redondeo global ─────────────────────────────────────────────────────
        UIManager.put("Button.arc", 20);
        UIManager.put("Component.arc", 20);
        UIManager.put("TextComponent.arc", 16);

        // ── Foco estilo institucional ────────────────────────────────────────────
        UIManager.put("Component.focusWidth", 2);
        UIManager.put("Component.innerFocusWidth", 1);
        UIManager.put("Component.focusColor", VERDE_YGUANA);

        // ── Paleta institucional de Yguana Boxing Club ──────────────────────────
        UIManager.put("Panel.background", FONDO_OSCURO);
        UIManager.put("RootPane.background", FONDO_OSCURO);
        UIManager.put("OptionPane.background", FONDO_OSCURO);
        UIManager.put("Label.foreground", TEXTO_BLANCO);
        UIManager.put("Button.background", VERDE_YGUANA);
        UIManager.put("Button.foreground", java.awt.Color.BLACK);
        UIManager.put("Button.hoverBackground", VERDE_HOVER);
        UIManager.put("Button.pressedBackground", VERDE_PRESS);
        UIManager.put("TextField.background", FONDO_PANEL);
        UIManager.put("TextField.foreground", TEXTO_BLANCO);
        UIManager.put("TextField.caretForeground", VERDE_YGUANA);
        UIManager.put("PasswordField.background", FONDO_PANEL);
        UIManager.put("PasswordField.foreground", TEXTO_BLANCO);
        UIManager.put("ComboBox.background", FONDO_PANEL);
        UIManager.put("ComboBox.foreground", TEXTO_BLANCO);
        UIManager.put("ComboBox.buttonBackground", VERDE_YGUANA);
        UIManager.put("List.background", FONDO_PANEL);
        UIManager.put("List.foreground", TEXTO_BLANCO);
        UIManager.put("List.selectionBackground", VERDE_YGUANA);
        UIManager.put("List.selectionForeground", java.awt.Color.BLACK);
        UIManager.put("ScrollBar.thumb", VERDE_YGUANA);
        UIManager.put("ScrollBar.track", FONDO_PANEL);
        UIManager.put("Separator.foreground", BLANCO);
        UIManager.put("TitlePane.background", FONDO_OSCURO);
        UIManager.put("TitlePane.foreground", TEXTO_GRIS);

        // ── ScrollBars con estilo ────────────────────────────────────────────────
        UIManager.put("ScrollBar.showButtons", true);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new java.awt.Insets(2, 2, 2, 2));

        // ── Fuente global ────────────────────────────────────────────────────────
        UIManager.put("defaultFont", new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 14));

        // ── Ícono institucional automático en barra de tareas y ventanas ─────────
        instalarIconoGlobalVentanas();
    }

    private static void instalarIconoGlobalVentanas() {
        try {
            final java.awt.image.BufferedImage icono = Interfaces.ImagenCalidadUtil.cargarImagenOptimizada(
                    "icono_yguana.png", 1.0);
            if (icono == null) {
                return;
            }
            java.awt.Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
                if (event instanceof java.awt.event.WindowEvent we
                        && we.getID() == java.awt.event.WindowEvent.WINDOW_OPENED) {
                    we.getWindow().setIconImage(icono);
                }
            }, java.awt.AWTEvent.WINDOW_EVENT_MASK);
        } catch (Exception ignored) {
        }
    }

    public static void main(String[] args) throws UnsupportedLookAndFeelException {
        // Solución técnica para evitar cierres inesperados (EXCEPTION_ACCESS_VIOLATION
        // en awt.dll)
        // Desactivamos la aceleración por hardware de Direct3D si hay inestabilidad.
        System.setProperty("sun.java2d.d3d", "false");

        UIManager.setLookAndFeel(new FlatDarkLaf());
        configurarAspectoVisual();

        // ── Instalar tooltip moderno globalmente ─────────────────────────────
        UIManager.put("ToolTipUI", "Interfaces.TooltipModerno$UI");
        javax.swing.ToolTipManager.sharedInstance().setInitialDelay(500);
        javax.swing.ToolTipManager.sharedInstance().setDismissDelay(4000);

        // Mostrar pantalla de ingreso INMEDIATAMENTE sin esperar a la BD
        java.awt.EventQueue.invokeLater(() -> {
            Interfaces.Interfaz_ingreso ventana = new Interfaces.Interfaz_ingreso();
            Interfaces.FadeUtil.fadeIn(ventana);
        });

        // Inicializar base de datos local SQLite de Yguana Boxing Club en hilo de fondo
        Thread initThread = new Thread(() -> {
            BaseDatosYguana.inicializar();
        }, "DB-Yguana-Init");
        initThread.setDaemon(true);
        initThread.start();
    }
}
