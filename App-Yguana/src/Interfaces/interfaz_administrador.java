package Interfaces;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.net.URL;

/**
 * Interfaz del panel de gestión de Yguana Boxing Club.
 * Utiliza como fondo "Panel de gestión Yguana Boxing Club.png" (2688 x 1512).
 * Todas las zonas interactivas (minimizar, cerrar y los 6 botones del panel)
 * son invisibles y se adaptan proporcionalmente a la resolución de la ventana.
 */
public class interfaz_administrador extends JFrame {

    // =========================================================================
    // MODO GUÍA / AJUSTE DE SENSORES
    // Cambiá a 'false' cuando termines de acomodarlos para hacerlos 100% invisibles
    // =========================================================================
    private static final boolean MODO_GUIA_SENSORES = false;

    // Paleta verde institucional Yguana Boxing Club
    private static final Color COLOR_VERDE_YGUANA = new Color(145, 225, 25);
    private static final Color COLOR_VERDE_OSCURO = new Color(35, 75, 15);

    // Dimensiones originales de "Panel de gestión Yguana Boxing Club.png"
    private static final double ORIG_WIDTH = 2688.0;
    private static final double ORIG_HEIGHT = 1512.0;

    private JFrame ventanaPadre;
    private Point mouseClickPoint;

    // Botones de control y acciones
    private JButton btnMinimizar;
    private JButton btnCerrar;
    private JButton btnAnadirCliente;
    private JButton btnAbonarCuota;
    private JButton btnInformeRapido;
    private JButton btnInformeGeneral;
    private JButton btnConfiguracion;
    private JButton btnEstadisticas;

    public interfaz_administrador() {
        this(null);
    }

    public interfaz_administrador(JFrame parent) {
        this.ventanaPadre = parent;
        initComponents();
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setSize(ImagenCalidadUtil.obtenerTamanoOptimoVentana());
        setLocationRelativeTo(null);
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 24, 24));

        // ── Imagen de fondo aclarada y renderizada en máxima nitidez HiDPI ───
        final java.awt.image.BufferedImage imgFondo = ImagenCalidadUtil.cargarImagenOptimizada(
                "Panel de gestión Yguana Boxing Club.png", 0.91);
        JPanel panelFondo = ImagenCalidadUtil.crearPanelFondoNitido(imgFondo, 0.14f);
        // Borde verde acorde a Yguana Boxing Club (sin rojo del sistema anterior)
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

        // ── Botones de ventana invisibles sobre los de la imagen (arriba derecha) ──
        btnMinimizar = crearBotonSensor(new Color(255, 255, 0, 110)); // Amarillo translúcido
        btnMinimizar.addActionListener(e -> setState(JFrame.ICONIFIED));
        panelFondo.add(btnMinimizar);

        btnCerrar = crearBotonSensor(new Color(255, 0, 0, 110)); // Rojo translúcido
        btnCerrar.addActionListener(e -> {
            FadeUtil.fadeOut(this, () -> {
                dispose();
                if (ventanaPadre != null) {
                    ventanaPadre.setLocationRelativeTo(null);
                    FadeUtil.fadeIn(ventanaPadre);
                }
            });
        });
        panelFondo.add(btnCerrar);

        // ── 5 Botones sobre la interfaz gráfica de Yguana Boxing Club ─────────
        // 1. AÑADIR CLIENTE (Verde lima translúcido)
        btnAnadirCliente = crearBotonSensor(new Color(0, 255, 120, 100));
        btnAnadirCliente.addActionListener(e -> {
            Interfaz_AnadirCliente ventana = new Interfaz_AnadirCliente(this);
            FadeUtil.transicion(this, ventana);
        });
        panelFondo.add(btnAnadirCliente);

        // 2. ABONAR CUOTA (Azul cian translúcido)
        btnAbonarCuota = crearBotonSensor(new Color(0, 180, 255, 100));
        btnAbonarCuota.addActionListener(e -> {
            Interfaz_AbonarCuota ventana = new Interfaz_AbonarCuota(this);
            FadeUtil.transicion(this, ventana);
        });
        panelFondo.add(btnAbonarCuota);

        // 3. INFORME RÁPIDO (Naranja translúcido)
        btnInformeRapido = crearBotonSensor(new Color(255, 140, 0, 100));
        btnInformeRapido.addActionListener(e -> {
            Interfaz_InformeRapido ventana = new Interfaz_InformeRapido(this);
            FadeUtil.transicion(this, ventana);
        });
        panelFondo.add(btnInformeRapido);

        // 4. INFORME GENERAL (Violeta/Magenta translúcido)
        btnInformeGeneral = crearBotonSensor(new Color(200, 0, 255, 100));
        btnInformeGeneral.addActionListener(e -> {
            Interfaz_InformeGeneral ventana = new Interfaz_InformeGeneral(this);
            FadeUtil.transicion(this, ventana);
        });
        panelFondo.add(btnInformeGeneral);

        // 5. CONFIGURACIÓN (Amarillo oro translúcido)
        btnConfiguracion = crearBotonSensor(new Color(255, 215, 0, 100));
        btnConfiguracion.addActionListener(e -> {
            Interfaz_Configuracion siguiente = new Interfaz_Configuracion(this);
            FadeUtil.transicion(this, siguiente);
        });
        panelFondo.add(btnConfiguracion);

        // 6. ESTADÍSTICAS (Rojo anaranjado translúcido)
        btnEstadisticas = crearBotonSensor(new Color(255, 70, 70, 100));
        btnEstadisticas.addActionListener(e -> {
            Interfaz_Estadisticas ventana = new Interfaz_Estadisticas(this);
            FadeUtil.transicion(this, ventana);
        });
        panelFondo.add(btnEstadisticas);

        // Adaptar posiciones proporcionales al tamaño de ventana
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
     * Crea un botón sensor. Si MODO_GUIA_SENSORES es true, se pinta con un color
     * semitransparente con borde punteado/sólido para que puedas ver exactamente
     * dónde cae cada botón y acomodarlo a tu gusto.
     * Si MODO_GUIA_SENSORES es false, es 100% invisible.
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
     * Posiciona con exactitud milimétrica los sensores invisibles sobre la imagen
     * "Panel de gestión Yguana Boxing Club.png" (2688 x 1512).
     *
     * AQUÍ PODÉS CAMBIAR LAS MEDIDAS A TU PREFERENCIA:
     * - sx y sy escalan proporcionalmente al tamaño actual de la ventana.
     * - Modificá los números dentro de los paréntesis (X * sx), (Y * sy), (Ancho *
     * sx), (Alto * sy).
     */
    private void ajustarPosiciones(int w, int h) {
        double sx = w / ORIG_WIDTH;
        double sy = h / ORIG_HEIGHT;

        // Botones de control de ventana (arriba a la derecha):
        // Minimizar [-] (Amarillo):
        btnMinimizar.setBounds((int) (2427 * sx), (int) (38 * sy), (int) (90 * sx), (int) (87 * sy));
        // Cerrar [X] (Rojo):
        btnCerrar.setBounds((int) (2548 * sx), (int) (38 * sy), (int) (90 * sx), (int) (87 * sy));

        // ── FILA SUPERIOR ─────────────────────────────────────────────────────
        // 1. AÑADIR CLIENTE (Verde claro):
        // (X, Y, Ancho, Alto)
        btnAnadirCliente.setBounds((int) (215 * sx), (int) (521 * sy), (int) (441 * sx), (int) (349 * sy));

        // 2. ABONAR CUOTA (Azul cian):
        btnAbonarCuota.setBounds((int) (769 * sx), (int) (521 * sy), (int) (430 * sx), (int) (349 * sy));

        // 3. INFORME RÁPIDO (Naranja):
        btnInformeRapido.setBounds((int) (1328 * sx), (int) (524 * sy), (int) (419 * sx), (int) (347 * sy));

        // ── FILA INFERIOR ─────────────────────────────────────────────────────
        // 4. INFORME GENERAL (Violeta/Magenta):
        btnInformeGeneral.setBounds((int) (210 * sx), (int) (911 * sy), (int) (449 * sx), (int) (349 * sy));

        // 5. CONFIGURACIÓN (Amarillo oro):
        btnConfiguracion.setBounds((int) (772 * sx), (int) (911 * sy), (int) (433 * sx), (int) (349 * sy));

        // 6. ESTADÍSTICAS (Rojo anaranjado):
        btnEstadisticas.setBounds((int) (1328 * sx), (int) (911 * sy), (int) (425 * sx), (int) (349 * sy));
    }

    @Override
    public void setVisible(boolean b) {
        if (b) {
            setLocationRelativeTo(null);
        }
        super.setVisible(b);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new interfaz_administrador().setVisible(true));
    }
}
