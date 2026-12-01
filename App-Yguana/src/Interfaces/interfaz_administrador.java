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
 * Utiliza como fondo "Panel de gestión Yguana Boxing Club.png" (1672 x 941).
 * Todas las zonas interactivas (minimizar, cerrar y los 5 botones del panel)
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
    private static final double ORIG_WIDTH = 1672.0;
    private static final double ORIG_HEIGHT = 941.0;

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
        setSize(1000, 563); // Relación proporcional exacta 1672:941
        setLocationRelativeTo(null);
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 24, 24));

        // ── Imagen de fondo ──────────────────────────────────────────────────
        ImageIcon fondoIcon = null;
        try {
            URL imgUrl = getClass().getResource("/Imagenes/Panel de gestión Yguana Boxing Club.png");
            if (imgUrl != null) {
                fondoIcon = new ImageIcon(imgUrl);
            } else {
                File file = new File("src/Imagenes/Panel de gestión Yguana Boxing Club.png");
                if (!file.exists()) {
                    file = new File("App-Yguana/src/Imagenes/Panel de gestión Yguana Boxing Club.png");
                }
                if (file.exists()) {
                    fondoIcon = new ImageIcon(file.getAbsolutePath());
                }
            }
        } catch (Exception e) {
            System.err.println("Error al cargar fondo administrador: " + e.getMessage());
        }
        final Image imgFondo = (fondoIcon != null) ? fondoIcon.getImage() : null;

        // ── Panel principal con fondo de alta calidad ────────────────────────
        JPanel panelFondo = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (imgFondo != null) {
                    g2d.drawImage(imgFondo, 0, 0, getWidth(), getHeight(), this);
                } else {
                    g2d.setColor(new Color(20, 25, 20));
                    g2d.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };
        panelFondo.setLayout(null);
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
            System.out.println("Click en Abonar Cuota");
        });
        panelFondo.add(btnAbonarCuota);

        // 3. INFORME RÁPIDO (Naranja translúcido)
        btnInformeRapido = crearBotonSensor(new Color(255, 140, 0, 100));
        btnInformeRapido.addActionListener(e -> {
            System.out.println("Click en Informe Rápido");
        });
        panelFondo.add(btnInformeRapido);

        // 4. INFORME GENERAL (Violeta/Magenta translúcido)
        btnInformeGeneral = crearBotonSensor(new Color(200, 0, 255, 100));
        btnInformeGeneral.addActionListener(e -> {
            System.out.println("Click en Informe General");
        });
        panelFondo.add(btnInformeGeneral);

        // 5. CONFIGURACIÓN (Amarillo oro translúcido)
        btnConfiguracion = crearBotonSensor(new Color(255, 215, 0, 100));
        btnConfiguracion.addActionListener(e -> {
            Interfaz_CambiarContrasena dlg = new Interfaz_CambiarContrasena(this, "YGUANA");
            dlg.setVisible(true);
        });
        panelFondo.add(btnConfiguracion);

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
     * "Panel de gestión Yguana Boxing Club.png" (1672 x 941).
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
        btnMinimizar.setBounds((int) (1498 * sx), (int) (17 * sy), (int) (70 * sx), (int) (59 * sy));
        // Cerrar [X] (Rojo):
        btnCerrar.setBounds((int) (1581 * sx), (int) (17 * sy), (int) (70 * sx), (int) (59 * sy));

        // ── FILA SUPERIOR ─────────────────────────────────────────────────────
        // 1. AÑADIR CLIENTE (Verde claro):
        // (X, Y, Ancho, Alto)
        btnAnadirCliente.setBounds((int) (160 * sx), (int) (320 * sy), (int) (225 * sx), (int) (220 * sy));

        // 2. ABONAR CUOTA (Azul cian):
        btnAbonarCuota.setBounds((int) (500 * sx), (int) (320 * sy), (int) (225 * sx), (int) (220 * sy));

        // 3. INFORME RÁPIDO (Naranja):
        btnInformeRapido.setBounds((int) (845 * sx), (int) (320 * sy), (int) (225 * sx), (int) (220 * sy));

        // ── FILA INFERIOR ─────────────────────────────────────────────────────
        // 4. INFORME GENERAL (Violeta/Magenta):
        btnInformeGeneral.setBounds((int) (320 * sx), (int) (560 * sy), (int) (225 * sx), (int) (220 * sy));

        // 5. CONFIGURACIÓN (Amarillo oro):
        btnConfiguracion.setBounds((int) (685 * sx), (int) (560 * sy), (int) (225 * sx), (int) (220 * sy));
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
