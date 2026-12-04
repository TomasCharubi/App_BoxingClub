package Interfaces;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.net.URL;
import java.util.prefs.Preferences;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class Interfaz_ingreso extends JFrame {

    private static final String ADMIN_USER = "YGUANA";
    private static final String DEFAULT_PASS = "2026";
    private static final String PREF_PASS_KEY = "yguana_admin_pass";

    private final Color COLOR_VERDE = new Color(145, 225, 25);
    private Point mouseClickPoint;

    // Dimensiones originales de Inicio_jpg.png (1672 x 941)
    private static final double ORIG_WIDTH = 1672.0;
    private static final double ORIG_HEIGHT = 941.0;

    // Componentes interactivos transparentes sobre la imagen
    private JTextField txtUsuario;
    private JPasswordField txtPass;
    private JButton btnAcceder;
    private JButton btnCambiarPass;
    private JButton btnMinimizar;
    private JButton btnCerrar;
    private JButton btnVerPass;
    private boolean passVisible = false;

    public Interfaz_ingreso() {
        initComponents();
    }

    /**
     * Obtiene la contraseña vigente del administrador único (por defecto "2026").
     */
    public static String obtenerContrasenaAdmin() {
        Preferences prefs = Preferences.userNodeForPackage(Interfaz_ingreso.class);
        return prefs.get(PREF_PASS_KEY, DEFAULT_PASS);
    }

    /**
     * Actualiza localmente la contraseña del administrador único.
     */
    public static void guardarContrasenaAdmin(String nuevaPass) {
        Preferences prefs = Preferences.userNodeForPackage(Interfaz_ingreso.class);
        prefs.put(PREF_PASS_KEY, nuevaPass);
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setUndecorated(true);
        setSize(ImagenCalidadUtil.obtenerTamanoOptimoVentana());
        setLocationRelativeTo(null);
        setResizable(false);
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 24, 24));

        // Cargar imagen aclarada y renderizar en máxima nitidez multipaso HiDPI
        final java.awt.image.BufferedImage imgFondo = ImagenCalidadUtil.cargarImagenOptimizada("Inicio_jpg.png", 0.85);
        JPanel panelFondo = ImagenCalidadUtil.crearPanelFondoNitido(imgFondo, 0.14f);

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

        // ── Botón Minimizar invisible sobre el botón [-] de la imagen ──────────
        btnMinimizar = crearBotonInvisible("Minimizar");
        btnMinimizar.addActionListener(e -> setState(JFrame.ICONIFIED));
        panelFondo.add(btnMinimizar);

        // ── Botón Cerrar invisible sobre el botón [X] de la imagen ────────────
        btnCerrar = crearBotonInvisible("Cerrar");
        btnCerrar.addActionListener(e -> System.exit(0));
        panelFondo.add(btnCerrar);

        // ── Campo USUARIO (Transparente sobre el recuadro de la imagen) ───────
        txtUsuario = new JTextField();
        txtUsuario.setOpaque(false);
        txtUsuario.setForeground(Color.WHITE);
        txtUsuario.setCaretColor(COLOR_VERDE);
        txtUsuario.addActionListener(e -> ejecutarLogin());
        panelFondo.add(txtUsuario);

        // ── Campo CONTRASEÑA (Transparente sobre el recuadro de la imagen) ────
        txtPass = new JPasswordField();
        txtPass.setOpaque(false);
        txtPass.setForeground(Color.WHITE);
        txtPass.setCaretColor(COLOR_VERDE);
        txtPass.setEchoChar('•');
        txtPass.addActionListener(e -> ejecutarLogin());
        panelFondo.add(txtPass);

        // ── Botón VER / OCULTAR CONTRASEÑA (Invisible sobre el ojo de la imagen) ─
        btnVerPass = crearBotonInvisible("Mostrar / ocultar contraseña");
        btnVerPass.addActionListener(e -> {
            passVisible = !passVisible;
            txtPass.setEchoChar(passVisible ? '\0' : '•');
            txtPass.requestFocus();
        });
        panelFondo.add(btnVerPass);

        // ── Botón ACCEDER (Transparente sobre el botón verde de la imagen) ────
        btnAcceder = crearBotonInvisible(null);
        btnAcceder.addActionListener(e -> ejecutarLogin());
        panelFondo.add(btnAcceder);

        // ── Botón CAMBIAR CONTRASEÑA (Transparente sobre el botón inferior) ───
        btnCambiarPass = crearBotonInvisible(null);
        btnCambiarPass.addActionListener(e -> {
            Interfaz_CambiarContrasena siguiente = new Interfaz_CambiarContrasena(this, ADMIN_USER);
            FadeUtil.transicion(this, siguiente);
        });
        panelFondo.add(btnCambiarPass);

        // Posicionar elementos adaptados proporcionalmente al tamaño de la imagen
        panelFondo.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                ajustarPosiciones(panelFondo.getWidth(), panelFondo.getHeight());
            }
        });

        setContentPane(panelFondo);
        ajustarPosiciones(getWidth(), getHeight());
    }

    private JButton crearBotonInvisible(String tooltip) {
        JButton btn = new JButton();
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        if (tooltip != null) {
            btn.setToolTipText(tooltip);
        }
        return btn;
    }

    /**
     * Calcula la posición exacta de cada elemento en proporción a Inicio_jpg.png
     * (1672 x 941).
     */
    private void ajustarPosiciones(int w, int h) {
        double sx = w / ORIG_WIDTH;
        double sy = h / ORIG_HEIGHT;

        // Botones de ventana de la imagen (arriba derecha)
        btnMinimizar.setBounds((int) (1470 * sx), (int) (17 * sy), (int) (76 * sx), (int) (59 * sy));
        btnCerrar.setBounds((int) (1571 * sx), (int) (17 * sy), (int) (76 * sx), (int) (59 * sy));

        // Fuentes proporcionadas
        int tamanoFuente = Math.max(14, (int) (20 * sy));
        Font fuenteTexto = new Font("Segoe UI", Font.BOLD, tamanoFuente);
        txtUsuario.setFont(fuenteTexto);
        txtPass.setFont(fuenteTexto);

        // Margen izquierdo para no tapar el icono de usuario / candado de la imagen
        int paddingIzquierdo = (int) (82 * sx);
        int paddingDerecho = (int) (16 * sx);
        txtUsuario.setBorder(BorderFactory.createEmptyBorder(0, paddingIzquierdo, 0, paddingDerecho));
        txtPass.setBorder(BorderFactory.createEmptyBorder(0, paddingIzquierdo, 0, paddingDerecho));

        // Campo USUARIO: X=956..1499, Y=338..407
        txtUsuario.setBounds((int) (956 * sx), (int) (338 * sy), (int) (543 * sx), (int) (69 * sy));

        // Campo CONTRASEÑA: X=956..1444, Y=472..542
        txtPass.setBounds((int) (956 * sx), (int) (472 * sy), (int) (488 * sx), (int) (70 * sy));

        // Botón ojo sobre el icono de ojo dibujado en la imagen: X=1445..1498,
        // Y=472..542
        btnVerPass.setBounds((int) (1445 * sx), (int) (472 * sy), (int) (53 * sx), (int) (70 * sy));

        // Botón ACCEDER: X=955..1500, Y=570..646
        btnAcceder.setBounds((int) (955 * sx), (int) (570 * sy), (int) (545 * sx), (int) (76 * sy));

        // Botón CAMBIAR CONTRASEÑA: X=955..1500, Y=665..739
        btnCambiarPass.setBounds((int) (955 * sx), (int) (665 * sy), (int) (545 * sx), (int) (74 * sy));
    }

    private void validarCredenciales(String usuario, String contrasena) throws CredencialesInvalidasException {
        if (usuario.isEmpty()) {
            txtUsuario.requestFocus();
            throw new CredencialesInvalidasException("Por favor ingresá el usuario.");
        }
        if (contrasena.isEmpty()) {
            txtPass.requestFocus();
            throw new CredencialesInvalidasException("Por favor ingresá la contraseña.");
        }
        boolean usuarioValido = ADMIN_USER.equalsIgnoreCase(usuario);
        boolean passValida = usuarioValido && (Run.BaseDatosYguana.verificarLoginAdmin(ADMIN_USER, contrasena)
                || obtenerContrasenaAdmin().equals(contrasena));

        if (!usuarioValido || !passValida) {
            throw new CredencialesInvalidasException(
                    "Usuario o contraseña incorrectos.\nVerificá tus datos e intentá nuevamente.");
        }
    }

    private void ejecutarLogin() {
        String usuario = txtUsuario.getText().trim();
        String contrasena = new String(txtPass.getPassword()).trim();

        try {
            validarCredenciales(usuario, contrasena);
            interfaz_administrador siguiente = new interfaz_administrador(Interfaz_ingreso.this);
            FadeUtil.transicion(Interfaz_ingreso.this, siguiente);
        } catch (CredencialesInvalidasException ex) {
            DialogoUtil.error(Interfaz_ingreso.this, ex.getMessage(), "Acceso Denegado");
        }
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
            new Interfaz_ingreso().setVisible(true);
        });
    }
}
