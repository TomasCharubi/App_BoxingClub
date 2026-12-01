package Interfaces;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Diálogo modal para cambiar la contraseña del administrador de Yguana Boxing Club.
 * Solicita la contraseña actual, la nueva y su confirmación.
 * Se integra con DatabaseManager para actualizar el hash PBKDF2.
 */
public class Interfaz_CambiarContrasena extends JDialog {

    private static final Color COLOR_PRIMARIO  = new Color(114, 16, 16);
    private static final Color COLOR_HOVER     = new Color(145, 22, 22);
    private static final Color COLOR_FONDO     = new Color(28, 28, 28);
    private static final Color COLOR_PANEL     = new Color(40, 40, 40);
    private static final Color COLOR_BORDE     = new Color(90, 10, 10);
    private static final Color COLOR_TEXTO     = new Color(230, 230, 230);
    private static final Color COLOR_PLACEHOLDER = new Color(130, 130, 130);
    private static final Font  FUENTE_TITULO   = new Font("Segoe UI", Font.BOLD, 18);
    private static final Font  FUENTE_LABEL    = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font  FUENTE_CAMPO    = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font  FUENTE_BTN      = new Font("Segoe UI", Font.BOLD, 13);

    private final String usuarioDni;        // DNI/usuario del admin (ej: "YGUANA")
    private JPasswordField txtActual;
    private JPasswordField txtNueva;
    private JPasswordField txtConfirmar;

    // -------------------------------------------------------------------------
    public Interfaz_CambiarContrasena(JFrame parent, String usuarioDni) {
        super(parent, "Cambiar Contraseña", true);
        this.usuarioDni = usuarioDni;
        initComponents();
    }

    // -------------------------------------------------------------------------
    private void initComponents() {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setSize(460, 400);
        setLocationRelativeTo(getOwner());
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 20, 20));

        // ── Panel raíz con borde redondeado ───────────────────────────────────
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(COLOR_FONDO);
        root.setBorder(BorderFactory.createLineBorder(COLOR_BORDE, 2));
        setContentPane(root);

        // ── Barra de título personalizada ─────────────────────────────────────
        JPanel barraTitle = new JPanel(new BorderLayout());
        barraTitle.setBackground(COLOR_BORDE);
        barraTitle.setPreferredSize(new Dimension(0, 42));
        barraTitle.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 8));

        JLabel lblTitulo = new JLabel("🔑  Cambiar Contraseña — Yguana Boxing Club");
        lblTitulo.setFont(FUENTE_TITULO);
        lblTitulo.setForeground(Color.WHITE);
        barraTitle.add(lblTitulo, BorderLayout.CENTER);

        JButton btnX = new JButton("✕");
        btnX.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnX.setForeground(Color.WHITE);
        btnX.setBackground(COLOR_BORDE);
        btnX.setBorderPainted(false);
        btnX.setFocusPainted(false);
        btnX.setContentAreaFilled(false);
        btnX.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnX.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btnX.setForeground(new Color(255, 100, 100)); }
            @Override public void mouseExited(MouseEvent e)  { btnX.setForeground(Color.WHITE); }
        });
        btnX.addActionListener(e -> dispose());
        barraTitle.add(btnX, BorderLayout.EAST);

        // Arrastrar ventana desde la barra
        Point[] drag = { null };
        barraTitle.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { drag[0] = e.getPoint(); }
        });
        barraTitle.addMouseMotionListener(new MouseAdapter() {
            @Override public void mouseDragged(MouseEvent e) {
                if (drag[0] != null) {
                    Point s = e.getLocationOnScreen();
                    setLocation(s.x - drag[0].x, s.y - drag[0].y);
                }
            }
        });

        root.add(barraTitle, BorderLayout.NORTH);

        // ── Formulario central ────────────────────────────────────────────────
        JPanel form = new JPanel();
        form.setBackground(COLOR_FONDO);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createEmptyBorder(24, 36, 20, 36));

        txtActual    = crearCampoPass("Contraseña actual");
        txtNueva     = crearCampoPass("Nueva contraseña");
        txtConfirmar = crearCampoPass("Confirmar nueva contraseña");

        form.add(crearFila("Contraseña actual",    txtActual,    "🔒"));
        form.add(Box.createVerticalStrut(14));
        form.add(crearFila("Nueva contraseña",     txtNueva,     "🔑"));
        form.add(Box.createVerticalStrut(14));
        form.add(crearFila("Confirmar contraseña", txtConfirmar, "✔"));
        form.add(Box.createVerticalStrut(28));

        // ── Botones ───────────────────────────────────────────────────────────
        JPanel panelBtns = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        panelBtns.setBackground(COLOR_FONDO);

        JButton btnCancelar = crearBoton("Cancelar", false);
        btnCancelar.addActionListener(e -> dispose());

        JButton btnGuardar = crearBoton("Guardar", true);
        btnGuardar.addActionListener(e -> ejecutarCambio());

        // Enter en cualquier campo confirma
        KeyAdapter enterKey = new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) ejecutarCambio();
            }
        };
        txtActual.addKeyListener(enterKey);
        txtNueva.addKeyListener(enterKey);
        txtConfirmar.addKeyListener(enterKey);

        panelBtns.add(btnCancelar);
        panelBtns.add(btnGuardar);
        form.add(panelBtns);

        root.add(form, BorderLayout.CENTER);

        // ── Pie con info ──────────────────────────────────────────────────────
        JLabel lblInfo = new JLabel("La nueva contraseña se guardará de forma segura (PBKDF2 + Salt).", SwingConstants.CENTER);
        lblInfo.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblInfo.setForeground(COLOR_PLACEHOLDER);
        lblInfo.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        root.add(lblInfo, BorderLayout.SOUTH);
    }

    // ── Lógica de cambio ──────────────────────────────────────────────────────
    private void ejecutarCambio() {
        String actual    = new String(txtActual.getPassword()).trim();
        String nueva     = new String(txtNueva.getPassword()).trim();
        String confirmar = new String(txtConfirmar.getPassword()).trim();

        // Validaciones básicas
        if (actual.isEmpty() || nueva.isEmpty() || confirmar.isEmpty()) {
            DialogoUtil.advertencia(this, "Completá todos los campos.", "Campos requeridos");
            return;
        }
        if (!nueva.equals(confirmar)) {
            DialogoUtil.advertencia(this, "La nueva contraseña y su confirmación no coinciden.", "Error de confirmación");
            txtNueva.requestFocus();
            return;
        }
        if (nueva.length() < 4) {
            DialogoUtil.advertencia(this, "La nueva contraseña debe tener al menos 4 caracteres.", "Contraseña débil");
            txtNueva.requestFocus();
            return;
        }
        if (nueva.equals(actual)) {
            DialogoUtil.advertencia(this, "La nueva contraseña debe ser diferente a la actual.", "Sin cambios");
            txtNueva.requestFocus();
            return;
        }

        // Verificar contraseña actual y actualizar en BaseDatosYguana (SQLite) + preferencias
        try {
            boolean actualOk = Run.BaseDatosYguana.verificarLoginAdmin(usuarioDni, actual)
                    || Interfaz_ingreso.obtenerContrasenaAdmin().equals(actual);
            if (!actualOk) {
                throw new CredencialesInvalidasException("La contraseña actual es incorrecta.");
            }
            Run.BaseDatosYguana.actualizarContrasenaAdmin(usuarioDni, nueva);
            Interfaz_ingreso.guardarContrasenaAdmin(nueva);

            DialogoUtil.info(Interfaz_CambiarContrasena.this,
                    "✔  Contraseña actualizada correctamente.\nLa próxima vez ingresá con la nueva clave.",
                    "Cambio exitoso");
            dispose();
        } catch (CredencialesInvalidasException ex) {
            DialogoUtil.error(Interfaz_CambiarContrasena.this, ex.getMessage(), "Error");
            txtActual.requestFocus();
        }
    }

    // ── Helpers de UI ─────────────────────────────────────────────────────────

    /** Fila label + campo (con icono integrado a la izquierda del label). */
    private JPanel crearFila(String labelTxt, JPasswordField campo, String icono) {
        JPanel fila = new JPanel(new BorderLayout(0, 4));
        fila.setBackground(COLOR_FONDO);
        fila.setMaximumSize(new Dimension(Short.MAX_VALUE, 72));

        JLabel lbl = new JLabel(icono + "  " + labelTxt);
        lbl.setFont(FUENTE_LABEL);
        lbl.setForeground(COLOR_TEXTO);

        fila.add(lbl, BorderLayout.NORTH);
        fila.add(campo, BorderLayout.CENTER);
        return fila;
    }

    private JPasswordField crearCampoPass(String placeholder) {
        JPasswordField f = new JPasswordField();
        f.setFont(FUENTE_CAMPO);
        f.setBackground(COLOR_PANEL);
        f.setForeground(COLOR_TEXTO);
        f.setCaretColor(COLOR_PRIMARIO);
        f.setEchoChar('•');
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(70, 70, 70), 1, true),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        f.setPreferredSize(new Dimension(0, 42));
        f.setMaximumSize(new Dimension(Short.MAX_VALUE, 42));
        f.setToolTipText(placeholder);
        return f;
    }

    private JButton crearBoton(String texto, boolean principal) {
        JButton btn = new JButton(texto);
        btn.setFont(FUENTE_BTN);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(140, 38));
        if (principal) {
            btn.setBackground(COLOR_PRIMARIO);
            btn.setForeground(Color.WHITE);
            btn.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
            btn.addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { btn.setBackground(COLOR_HOVER); }
                @Override public void mouseExited(MouseEvent e)  { btn.setBackground(COLOR_PRIMARIO); }
            });
        } else {
            btn.setBackground(new Color(60, 60, 60));
            btn.setForeground(COLOR_TEXTO);
            btn.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
            btn.addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { btn.setBackground(new Color(75, 75, 75)); }
                @Override public void mouseExited(MouseEvent e)  { btn.setBackground(new Color(60, 60, 60)); }
            });
        }
        return btn;
    }

    /** Punto de entrada para prueba aislada. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Interfaz_CambiarContrasena d = new Interfaz_CambiarContrasena(null, "YGUANA");
            d.setVisible(true);
        });
    }
}
