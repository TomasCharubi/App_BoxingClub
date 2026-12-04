package Interfaces;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Interfaz de Configuración de Yguana Boxing Club.
 * Utiliza como fondo "configuracion_yguana.png" (2688 x 1512).
 * Cuenta con sensores coloreados visibles (MODO_GUIA_SENSORES = true) para que
 * puedas acomodarlos a tu preferencia antes de pasarlos a invisibles y
 * asignarles funciones.
 */
public class Interfaz_Configuracion extends JFrame {

    // =========================================================================
    // MODO GUÍA / AJUSTE DE SENSORES
    // =========================================================================
    private static final boolean MODO_GUIA_SENSORES = false;

    private static final Color COLOR_VERDE_OSCURO = new Color(35, 75, 15);

    // Dimensiones originales de "configuracion_yguana.png"
    private static final double ORIG_WIDTH = 2688.0;
    private static final double ORIG_HEIGHT = 1512.0;

    private final JFrame ventanaPadre;
    private Point mouseClickPoint;

    // Sensores de botones en pantalla
    private JButton btnMinimizar;
    private JButton btnCerrar;
    private JButton btnModificarCliente;
    private JButton btnModificarPrecio;
    private JButton btnEliminarCliente;
    private JButton btnVolver;

    public Interfaz_Configuracion() {
        this(null);
    }

    public Interfaz_Configuracion(JFrame parent) {
        this.ventanaPadre = parent;
        initComponents();
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setSize(ImagenCalidadUtil.obtenerTamanoOptimoVentana());
        setLocationRelativeTo(null);
        setResizable(false);
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 24, 24));

        // ── Imagen de fondo en máxima nitidez HiDPI ──────────────────────────
        final java.awt.image.BufferedImage imgFondo = ImagenCalidadUtil.cargarImagenOptimizada(
                "configuracion_yguana.png", 0.89);
        JPanel panelFondo = ImagenCalidadUtil.crearPanelFondoNitido(imgFondo, 0.15f);
        panelFondo.setBorder(BorderFactory.createLineBorder(COLOR_VERDE_OSCURO, 2, true));

        // Permitir arrastrar la ventana sin marco
        panelFondo.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                mouseClickPoint = e.getPoint();
            }
        });
        panelFondo.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (mouseClickPoint != null) {
                    Point current = e.getLocationOnScreen();
                    setLocation(current.x - mouseClickPoint.x, current.y - mouseClickPoint.y);
                }
            }
        });

        // ── Botones de ventana superiores [-] y [X] ──────────────────────────
        btnMinimizar = crearBotonSensor(new Color(255, 255, 0, 110)); // Amarillo translúcido
        btnMinimizar.addActionListener(e -> setState(JFrame.ICONIFIED));
        panelFondo.add(btnMinimizar);

        btnCerrar = crearBotonSensor(new Color(255, 0, 0, 110)); // Rojo translúcido
        btnCerrar.addActionListener(e -> regresarAlPanel());
        panelFondo.add(btnCerrar);

        // ── 3 Botones centrales de Configuración ─────────────────────────────
        // 1. MODIFICAR CLIENTE (Verde claro): cambia un campo de un cliente
        btnModificarCliente = crearBotonSensor(new Color(0, 255, 120, 100));
        btnModificarCliente.addActionListener(e -> DialogosConfiguracion.modificarCliente(this));
        panelFondo.add(btnModificarCliente);

        // 2. MODIFICAR PRECIO (Azul cian): precio de la cuota (uso futuro)
        btnModificarPrecio = crearBotonSensor(new Color(0, 180, 255, 100));
        btnModificarPrecio.addActionListener(e -> DialogosConfiguracion.modificarPrecio(this));
        panelFondo.add(btnModificarPrecio);

        // 3. ELIMINAR CLIENTE (Naranja): borra al cliente y sus pagos
        btnEliminarCliente = crearBotonSensor(new Color(255, 140, 0, 100));
        btnEliminarCliente.addActionListener(e -> DialogosConfiguracion.eliminarCliente(this));
        panelFondo.add(btnEliminarCliente);

        // ── Botón inferior izquierdo VOLVER (Violeta/Magenta) ────────────────
        btnVolver = crearBotonSensor(new Color(200, 0, 255, 105));
        btnVolver.addActionListener(e -> regresarAlPanel());
        panelFondo.add(btnVolver);

        // ESC para volver al panel administrador
        getRootPane().registerKeyboardAction(
                e -> regresarAlPanel(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        panelFondo.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                ajustarPosiciones(panelFondo.getWidth(), panelFondo.getHeight());
            }
        });

        setContentPane(panelFondo);
        ajustarPosiciones(getWidth(), getHeight());
    }

    /**
     * Crea un botón sensor. Mientras MODO_GUIA_SENSORES sea true, dibuja su
     * recuadro
     * semitransparente coloreado con borde para que puedas ajustarlo visualmente.
     */
    private JButton crearBotonSensor(Color colorGuia) {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                if (MODO_GUIA_SENSORES) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(colorGuia);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.setColor(new Color(colorGuia.getRed(), colorGuia.getGreen(), colorGuia.getBlue(), 255));
                    g2.setStroke(new BasicStroke(2.0f));
                    g2.drawRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 16, 16);
                    g2.dispose();
                }
            }
        };
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setRolloverEnabled(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setToolTipText(null);
        return btn;
    }

    /**
     * Posiciona los sensores sobre "configuracion_yguana.png" (2688 x 1512).
     *
     * AQUÍ PODÉS CAMBIAR LAS MEDIDAS A TU PREFERENCIA:
     * Modificá los 4 números dentro de cada setBounds: (X * sx), (Y * sy), (Ancho *
     * sx), (Alto * sy).
     */
    private void ajustarPosiciones(int w, int h) {
        double sx = w / ORIG_WIDTH;
        double sy = h / ORIG_HEIGHT;

        // Botones de control de ventana (arriba a la derecha):
        // Minimizar [-] (Amarillo):
        btnMinimizar.setBounds((int) (2427 * sx), (int) (37 * sy), (int) (90 * sx), (int) (87 * sy));
        // Cerrar [X] (Rojo):
        btnCerrar.setBounds((int) (2548 * sx), (int) (37 * sy), (int) (90 * sx), (int) (87 * sy));

        // ── 3 BOTONES PRINCIPALES DE CONFIGURACIÓN ────────────────────────────
        // 1. MODIFICAR CLIENTE (Verde claro):
        // (X, Y, Ancho, Alto)
        btnModificarCliente.setBounds((int) (306 * sx), (int) (618 * sy), (int) (554 * sx), (int) (630 * sy));

        // 2. MODIFICAR PRECIO (Azul cian):
        btnModificarPrecio.setBounds((int) (1076 * sx), (int) (620 * sy), (int) (536 * sx), (int) (630 * sy));

        // 3. ELIMINAR CLIENTE (Naranja):
        btnEliminarCliente.setBounds((int) (1836 * sx), (int) (618 * sy), (int) (536 * sx), (int) (630 * sy));

        // ── BOTÓN INFERIOR IZQUIERDO VOLVER (Violeta/Magenta) ─────────────────
        btnVolver.setBounds((int) (57 * sx), (int) (1378 * sy), (int) (288 * sx), (int) (82 * sy));
    }

    private void regresarAlPanel() {
        FadeUtil.fadeOut(this, () -> {
            dispose();
            if (ventanaPadre != null) {
                ventanaPadre.setLocationRelativeTo(null);
                FadeUtil.fadeIn(ventanaPadre);
            }
        });
    }

    @Override
    public void setVisible(boolean b) {
        if (b) {
            setLocationRelativeTo(null);
        }
        super.setVisible(b);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Interfaz_Configuracion().setVisible(true));
    }
}
