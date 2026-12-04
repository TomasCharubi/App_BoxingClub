package Interfaces;

import Run.BaseDatosYguana;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.net.URL;

/**
 * Interfaz a pantalla completa (1000 x 563) para cambiar la contraseña del
 * administrador único de Yguana Boxing Club.
 * Utiliza como fondo "cambiar_contraseña.jpg" (2752 x 1536) con JPasswordFields
 * y botones 100% invisibles posicionados milimétricamente sobre el diseño.
 */
public class Interfaz_CambiarContrasena extends JFrame {

    // Cambiar a true solo si se desea visualizar con color las cajas de los
    // sensores
    private static final boolean MODO_GUIA_SENSORES = false;

    private static final double ORIG_WIDTH = 2752.0;
    private static final double ORIG_HEIGHT = 1536.0;

    private static final Color COLOR_VERDE_OSCURO = new Color(35, 75, 15);
    private static final Color COLOR_VERDE_NEON = new Color(145, 225, 25);

    private final JFrame ventanaPadre;
    private final String usuarioDni;
    private Point mouseClickPoint;

    // Campos de contraseña invisibles sobre los 3 recuadros oscuros
    private JPasswordField txtActual;
    private JPasswordField txtNueva;
    private JPasswordField txtConfirmar;

    // Botones invisibles sobre los 3 iconos de ojo para ver/ocultar cada clave
    private JButton btnVerActual;
    private JButton btnVerNueva;
    private JButton btnVerConfirmar;
    private boolean verActual = false;
    private boolean verNueva = false;
    private boolean verConfirmar = false;

    // Botones invisibles de control de ventana y acciones inferiores
    private JButton btnMinimizar;
    private JButton btnCerrar;
    private JButton btnCancelar;
    private JButton btnGuardar;

    public Interfaz_CambiarContrasena() {
        this(null, BaseDatosYguana.ADMIN_USUARIO_DEFAULT);
    }

    public Interfaz_CambiarContrasena(JFrame parent, String usuarioDni) {
        this.ventanaPadre = parent;
        this.usuarioDni = (usuarioDni != null && !usuarioDni.isBlank())
                ? usuarioDni
                : BaseDatosYguana.ADMIN_USUARIO_DEFAULT;
        initComponents();
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setSize(ImagenCalidadUtil.obtenerTamanoOptimoVentana());
        setLocationRelativeTo(null);
        setResizable(false);
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 24, 24));

        // ── Cargar imagen 2.7K aclarada con escalado multipaso sin pixelado ──
        final java.awt.image.BufferedImage imgFondo = ImagenCalidadUtil.cargarImagenOptimizada(
                "cambiar_contraseña.jpg", 0.86);
        JPanel panelFondo = ImagenCalidadUtil.crearPanelFondoNitido(imgFondo, 0.16f);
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

        // ── Botones superiores de ventana [-] y [X] ──────────────────────────
        btnMinimizar = crearBotonInvisible(new Color(255, 255, 0, 100));
        btnMinimizar.addActionListener(e -> setState(JFrame.ICONIFIED));
        panelFondo.add(btnMinimizar);

        btnCerrar = crearBotonInvisible(new Color(255, 0, 0, 100));
        btnCerrar.addActionListener(e -> volverAVentanaAnterior());
        panelFondo.add(btnCerrar);

        // ── 3 Campos de contraseña invisibles ────────────────────────────────
        txtActual = crearCampoPassInvisible();
        txtNueva = crearCampoPassInvisible();
        txtConfirmar = crearCampoPassInvisible();

        // Navegación natural con Enter
        txtActual.addActionListener(e -> txtNueva.requestFocusInWindow());
        txtNueva.addActionListener(e -> txtConfirmar.requestFocusInWindow());
        txtConfirmar.addActionListener(e -> ejecutarCambio());

        panelFondo.add(txtActual);
        panelFondo.add(txtNueva);
        panelFondo.add(txtConfirmar);

        // ── 3 Botones invisibles sobre los ojos para mostrar / ocultar ───────
        btnVerActual = crearBotonInvisible(new Color(0, 200, 255, 100));
        btnVerActual.addActionListener(e -> {
            verActual = !verActual;
            txtActual.setEchoChar(verActual ? '\0' : '•');
            txtActual.requestFocusInWindow();
        });
        panelFondo.add(btnVerActual);

        btnVerNueva = crearBotonInvisible(new Color(0, 200, 255, 100));
        btnVerNueva.addActionListener(e -> {
            verNueva = !verNueva;
            txtNueva.setEchoChar(verNueva ? '\0' : '•');
            txtNueva.requestFocusInWindow();
        });
        panelFondo.add(btnVerNueva);

        btnVerConfirmar = crearBotonInvisible(new Color(0, 200, 255, 100));
        btnVerConfirmar.addActionListener(e -> {
            verConfirmar = !verConfirmar;
            txtConfirmar.setEchoChar(verConfirmar ? '\0' : '•');
            txtConfirmar.requestFocusInWindow();
        });
        panelFondo.add(btnVerConfirmar);

        // ── Botones inferiores CANCELAR y GUARDAR ────────────────────────────
        btnCancelar = crearBotonInvisible(new Color(255, 120, 0, 100));
        btnCancelar.addActionListener(e -> volverAVentanaAnterior());
        panelFondo.add(btnCancelar);

        btnGuardar = crearBotonInvisible(new Color(0, 255, 100, 100));
        btnGuardar.addActionListener(e -> ejecutarCambio());
        panelFondo.add(btnGuardar);

        // Tecla ESC para cancelar y volver
        getRootPane().registerKeyboardAction(
                e -> volverAVentanaAnterior(),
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

    private JPasswordField crearCampoPassInvisible() {
        JPasswordField f = new JPasswordField() {
            @Override
            protected void paintComponent(Graphics g) {
                if (MODO_GUIA_SENSORES) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(new Color(0, 220, 100, 75));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        f.setOpaque(false);
        f.setBackground(new Color(0, 0, 0, 0));
        f.setForeground(Color.WHITE);
        f.setCaretColor(COLOR_VERDE_NEON);
        f.setEchoChar('•');
        f.setSelectionColor(new Color(145, 225, 25, 110));
        f.setSelectedTextColor(Color.BLACK);
        f.setToolTipText(null);
        return f;
    }

    private JButton crearBotonInvisible(Color colorGuia) {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                if (MODO_GUIA_SENSORES) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(colorGuia);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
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
     * Posiciona milimétricamente cada componente invisible sobre "cambiar_contraseña.jpg" (2752 x 1536).
     */
    private void ajustarPosiciones(int w, int h) {
        double sx = w / ORIG_WIDTH;
        double sy = h / ORIG_HEIGHT;

        // 1. Botones de control de ventana [-] y [X] (arriba derecha)
        btnMinimizar.setBounds((int) (2515 * sx), (int) (26 * sy), (int) (93 * sx), (int) (89 * sy));
        btnCerrar.setBounds((int) (2640 * sx), (int) (26 * sy), (int) (92 * sx), (int) (89 * sy));

        // 2. Tipografía y márgenes de los 3 campos (respetando el candado y la línea '|' en X=847)
        int tamanoFuente = Math.max(14, (int) (32 * sy));
        Font fuentePass = new Font("Segoe UI", Font.BOLD, tamanoFuente);
        int padIzq = (int) (135 * sx); // 740 + 135 = 875 (a la derecha del separador vertical '|')
        int padDer = (int) (18 * sx);

        JPasswordField[] campos = { txtActual, txtNueva, txtConfirmar };
        for (JPasswordField c : campos) {
            c.setFont(fuentePass);
            c.setBorder(BorderFactory.createEmptyBorder(0, padIzq, 0, padDer));
        }

        // Coordenadas exactas de las 3 cajas y sus respectivos botones de ojo:
        // Caja 1 (CONTRASEÑA ACTUAL):    X=740..1914 (W=1174), Y=554..655 (H=101) | Ojo: X=1915..2010 (W=95)
        txtActual.setBounds((int) (740 * sx), (int) (554 * sy), (int) (1174 * sx), (int) (101 * sy));
        btnVerActual.setBounds((int) (1915 * sx), (int) (554 * sy), (int) (95 * sx), (int) (101 * sy));

        // Caja 2 (NUEVA CONTRASEÑA):     X=740..1914 (W=1174), Y=762..863 (H=101) | Ojo: X=1915..2010 (W=95)
        txtNueva.setBounds((int) (740 * sx), (int) (762 * sy), (int) (1174 * sx), (int) (101 * sy));
        btnVerNueva.setBounds((int) (1915 * sx), (int) (762 * sy), (int) (95 * sx), (int) (101 * sy));

        // Caja 3 (CONFIRMAR CONTRASEÑA): X=740..1914 (W=1174), Y=971..1073 (H=102) | Ojo: X=1915..2010 (W=95)
        txtConfirmar.setBounds((int) (740 * sx), (int) (971 * sy), (int) (1174 * sx), (int) (102 * sy));
        btnVerConfirmar.setBounds((int) (1915 * sx), (int) (971 * sy), (int) (95 * sx), (int) (102 * sy));

        // 3. Botones inferiores CANCELAR y GUARDAR:
        // CANCELAR: X=941..1353  (W=412), Y=1204..1317 (H=113)
        // GUARDAR:  X=1394..1815 (W=421), Y=1204..1317 (H=113)
        btnCancelar.setBounds((int) (941 * sx), (int) (1204 * sy), (int) (412 * sx), (int) (113 * sy));
        btnGuardar.setBounds((int) (1394 * sx), (int) (1204 * sy), (int) (421 * sx), (int) (113 * sy));
    }

    // ── Lógica de validación y actualización segura ──────────────────────────

    private void ejecutarCambio() {
        String actual = new String(txtActual.getPassword()).trim();
        String nueva = new String(txtNueva.getPassword()).trim();
        String confirmar = new String(txtConfirmar.getPassword()).trim();

        if (actual.isEmpty()) {
            DialogoUtil.advertencia(this, "Por favor ingresá la contraseña actual.", "Campo requerido");
            txtActual.requestFocusInWindow();
            return;
        }
        if (nueva.isEmpty()) {
            DialogoUtil.advertencia(this, "Por favor ingresá la nueva contraseña.", "Campo requerido");
            txtNueva.requestFocusInWindow();
            return;
        }
        if (confirmar.isEmpty()) {
            DialogoUtil.advertencia(this, "Por favor confirmá la nueva contraseña.", "Campo requerido");
            txtConfirmar.requestFocusInWindow();
            return;
        }
        if (!nueva.equals(confirmar)) {
            DialogoUtil.advertencia(this,
                    "La nueva contraseña y su confirmación no coinciden.",
                    "Error de confirmación");
            txtConfirmar.requestFocusInWindow();
            return;
        }
        if (nueva.length() < 4) {
            DialogoUtil.advertencia(this,
                    "La nueva contraseña debe tener al menos 4 caracteres.",
                    "Contraseña débil");
            txtNueva.requestFocusInWindow();
            return;
        }
        if (nueva.equals(actual)) {
            DialogoUtil.advertencia(this,
                    "La nueva contraseña debe ser diferente a la actual.",
                    "Sin cambios");
            txtNueva.requestFocusInWindow();
            return;
        }

        try {
            boolean actualOk = BaseDatosYguana.verificarLoginAdmin(usuarioDni, actual)
                    || Interfaz_ingreso.obtenerContrasenaAdmin().equals(actual);
            if (!actualOk) {
                throw new CredencialesInvalidasException("La contraseña actual ingresada es incorrecta.");
            }

            BaseDatosYguana.actualizarContrasenaAdmin(usuarioDni, nueva);
            Interfaz_ingreso.guardarContrasenaAdmin(nueva);

            DialogoUtil.exito(this,
                    "Contraseña actualizada correctamente con cifrado PBKDF2 + Salt.\n"
                            + "Ya podés ingresar con tu nueva clave.",
                    "Contraseña Actualizada");

            volverAVentanaAnterior();
        } catch (CredencialesInvalidasException ex) {
            DialogoUtil.error(this, ex.getMessage(), "Contraseña incorrecta");
            txtActual.requestFocusInWindow();
        }
    }

    private void volverAVentanaAnterior() {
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
        SwingUtilities.invokeLater(() -> {
            BaseDatosYguana.inicializar();
            new Interfaz_CambiarContrasena().setVisible(true);
        });
    }
}
