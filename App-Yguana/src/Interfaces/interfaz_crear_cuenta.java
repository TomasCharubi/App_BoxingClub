package Interfaces;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.net.URL;

import javax.swing.*;

import Run.DatabaseManager;

public class interfaz_crear_cuenta extends JFrame {

    // Color institucional del polideportivo (Guinda / Burdeos)
    private final Color COLOR_PRIMARIO = new Color(114, 16, 16);
    private Point mouseClickPoint;

    // Dimensiones originales de la imagen de referencia (16:9)
    private static final double ORIG_WIDTH = 1672.0;
    private static final double ORIG_HEIGHT = 941.0;

    // Componentes interactivos adaptados sobre el diseño gráfico
    private JTextField txtDni;
    private JTextField txtNombre;
    private JTextField txtApellido;
    private JPasswordField txtContrasena;
    private JComboBox<String> cbTipo;
    private JComboBox<String> cbEstudiante;
    private JButton btnCrear;
    private JButton btnVolver;
    private JButton btnMinimizar;
    private JButton btnCerrar;

    private JFrame ventanaPadre;

    public interfaz_crear_cuenta() {
        this(null);
    }

    public interfaz_crear_cuenta(JFrame parent) {
        this.ventanaPadre = parent;
        initComponents();
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setSize(1000, 562); // Misma proporción y tamaño 16:9 que Interfaz_ingreso
        setLocationRelativeTo(null);
        setResizable(false);
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 24, 24));

        // Cargar imagen de fondo (con fallback para entorno IDE o archivo compilado
        // JAR)
        ImageIcon fondoIcon = null;
        try {
            URL imgUrl = getClass().getResource("/Imagenes/jpg_socio-cliente_4.png");
            if (imgUrl != null) {
                fondoIcon = new ImageIcon(imgUrl);
            } else {
                File file = new File("src/Imagenes/ChatGPT Image 10 sept 2026, 22_45_28.png");
                if (file.exists()) {
                    fondoIcon = new ImageIcon(file.getAbsolutePath());
                }
            }
        } catch (Exception e) {
            System.err.println("No se pudo cargar el fondo de pantalla de registro: " + e.getMessage());
        }

        final Image imgFondo = (fondoIcon != null) ? fondoIcon.getImage() : null;

        // Panel principal con renderizado en alta definición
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
                    g2d.setColor(new Color(245, 245, 245));
                    g2d.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };
        panelFondo.setLayout(null);

        // Permitir arrastrar la ventana sin marco superior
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

        // ── Botón Minimizar ──────────────────────────────────────────────────
        btnMinimizar = BotonVentana.crearMinimizar();
        btnMinimizar.addActionListener(e -> setState(JFrame.ICONIFIED));
        panelFondo.add(btnMinimizar);

        // ── Botón Cerrar ─────────────────────────────────────────────────────
        btnCerrar = BotonVentana.crearCerrar();
        btnCerrar.addActionListener(e -> volverAlIngreso());
        panelFondo.add(btnCerrar);

        // ── Campo DNI (Transparente sobre el recuadro del diseño) ─────────────
        txtDni = new JTextField();
        txtDni.setOpaque(false);
        txtDni.setForeground(new Color(30, 30, 30));
        txtDni.setCaretColor(COLOR_PRIMARIO);
        txtDni.addActionListener(e -> txtNombre.requestFocus());
        panelFondo.add(txtDni);

        // ── Campo NOMBRE (Transparente sobre la columna izquierda) ───────────
        txtNombre = new JTextField();
        txtNombre.setOpaque(false);
        txtNombre.setForeground(new Color(30, 30, 30));
        txtNombre.setCaretColor(COLOR_PRIMARIO);
        txtNombre.addActionListener(e -> txtApellido.requestFocus());
        panelFondo.add(txtNombre);

        // ── Campo APELLIDO (Transparente sobre la columna derecha) ────────────
        txtApellido = new JTextField();
        txtApellido.setOpaque(false);
        txtApellido.setForeground(new Color(30, 30, 30));
        txtApellido.setCaretColor(COLOR_PRIMARIO);
        txtApellido.addActionListener(e -> txtContrasena.requestFocus());
        panelFondo.add(txtApellido);

        // ── Campo CONTRASEÑA (Transparente sobre el recuadro con candado) ────
        txtContrasena = new JPasswordField();
        txtContrasena.setOpaque(false);
        txtContrasena.setForeground(new Color(30, 30, 30));
        txtContrasena.setCaretColor(COLOR_PRIMARIO);
        txtContrasena.setEchoChar('•');
        txtContrasena.addActionListener(e -> registrarCuenta());
        panelFondo.add(txtContrasena);

        // ── Desplegable TIPO DE USUARIO ──────────────────────────────────────
        // La plantilla tiene preimpreso "Cliente" en fondo burdeo (#670C1A) con icono
        // de personas a la izquierda
        cbTipo = crearComboBoxTransparente(
                new String[] { "Cliente", "Socio" },
                "Cliente",
                new Color(103, 12, 26),
                Color.WHITE,
                true);
        panelFondo.add(cbTipo);

        // ── Desplegable ¿ES ESTUDIANTE? ──────────────────────────────────────
        // La plantilla tiene fondo gris/rosado claro (#D6C8CB) con birrete a la
        // izquierda, sin texto en el centro
        cbEstudiante = crearComboBoxTransparente(
                new String[] { "No", "Sí" },
                "No",
                new Color(214, 200, 203),
                new Color(40, 40, 40),
                false);
        panelFondo.add(cbEstudiante);

        // ── Botón CREAR CUENTA (Transparente con feedback visual al posar) ────
        btnCrear = crearBotonInteractivo();
        btnCrear.addActionListener(e -> registrarCuenta());
        panelFondo.add(btnCrear);

        // ── Botón VOLVER AL INGRESO ──────────────────────────────────────────
        btnVolver = crearBotonInteractivo();
        btnVolver.addActionListener(e -> volverAlIngreso());
        panelFondo.add(btnVolver);

        // Reajustar dimensiones proporcionalmente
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
     * Crea un JComboBox totalmente transparente y limpio, sin marcos negros ni
     * bordes opacos.
     * Solo cubre el área exacta del texto para no tapar los iconos de la izquierda
     * ni la flecha
     * de la derecha preimpresos en la imagen de fondo.
     */
    private JComboBox<String> crearComboBoxTransparente(String[] items, String defaultVal, Color colorFondo,
            Color colorTexto, boolean tieneTextoEnFondo) {
        JComboBox<String> combo = new JComboBox<String>(items) {
            @Override
            protected void paintComponent(Graphics g) {
                String sel = (String) getSelectedItem();
                if (sel == null) {
                    return;
                }

                // Si ya tiene el texto predeterminado en el diseño de fondo y coincide,
                // dejamos que se vea el fondo original intacto.
                if (tieneTextoEnFondo && sel.equals(defaultVal)) {
                    return;
                }

                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

                double sx = getWidth() / 648.0;
                double sy = getHeight() / 44.0;

                // Delimitamos con precisión la zona donde va el texto.
                // NUNCA tapar el icono de la izquierda (x: 0 a 55) ni la flecha de la derecha
                // (x > 560).
                int startX = (int) (55 * sx);
                int endX = (int) (220 * sx);
                int rectY = (int) (4 * sy);
                int rectH = getHeight() - (int) (8 * sy);

                // Tapar únicamente la zona del texto con el color exacto del fondo del campo
                g2.setColor(colorFondo);
                g2.fillRect(startX, rectY, endX - startX, rectH);

                // Dibujar el texto seleccionado alineado con el diseño
                g2.setColor(colorTexto);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                int tx = (int) (70 * sx);
                g2.drawString(sel, tx, ty);

                g2.dispose();
            }
        };

        combo.setOpaque(false);
        combo.setFocusable(false);
        combo.setBackground(new Color(0, 0, 0, 0));
        combo.setBorder(BorderFactory.createEmptyBorder());
        combo.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Forzar repintado del panel padre cuando cambia la selección para evitar
        // residuos visuales
        combo.addItemListener(e -> {
            if (e.getStateChange() == java.awt.event.ItemEvent.SELECTED) {
                Container p = combo.getParent();
                if (p != null) {
                    p.repaint(combo.getX(), combo.getY(), combo.getWidth(), combo.getHeight());
                }
            }
        });

        combo.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                // Dejamos que paintComponent personalizado maneje el pintado sin bordes negros
            }

            @Override
            protected JButton createArrowButton() {
                JButton btn = new JButton();
                btn.setOpaque(false);
                btn.setContentAreaFilled(false);
                btn.setBorderPainted(false);
                btn.setBorder(BorderFactory.createEmptyBorder());
                btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
                btn.setPreferredSize(new Dimension(36, 44));
                return btn;
            }
        });

        // Estilo del menú desplegable emergente
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int idx, boolean sel, boolean focus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, idx, sel, focus);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
                if (sel) {
                    lbl.setBackground(COLOR_PRIMARIO);
                    lbl.setForeground(Color.WHITE);
                } else {
                    lbl.setBackground(Color.WHITE);
                    lbl.setForeground(new Color(30, 30, 30));
                }
                lbl.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
                return lbl;
            }
        });

        return combo;
    }

    /**
     * Crea un botón invisible con efecto de iluminación suave y cursor interactivo.
     */
    private JButton crearBotonInteractivo() {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                if (getModel().isRollover() || getModel().isPressed()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (getModel().isPressed()) {
                        g2.setColor(new Color(0, 0, 0, 45));
                    } else {
                        g2.setColor(new Color(255, 255, 255, 35));
                    }
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    /**
     * Calcula la posición exacta de cada elemento en proporción 16:9
     * según las coordenadas reales del diseño de la imagen original (1672 x 941).
     */
    private void ajustarPosiciones(int w, int h) {
        double sx = w / ORIG_WIDTH;
        double sy = h / ORIG_HEIGHT;

        // Botones de ventana en la esquina superior derecha
        btnMinimizar.setBounds(w - 96, 10, 42, 34);
        btnCerrar.setBounds(w - 48, 10, 42, 34);

        // Tipografía y tamaño adaptable
        int tamanoFuente = Math.max(13, (int) (17 * sy));
        Font fuenteTexto = new Font("Segoe UI", Font.BOLD, tamanoFuente);

        txtDni.setFont(fuenteTexto);
        txtNombre.setFont(fuenteTexto);
        txtApellido.setFont(fuenteTexto);
        txtContrasena.setFont(fuenteTexto);
        cbTipo.setFont(fuenteTexto);
        cbEstudiante.setFont(fuenteTexto);

        // Márgenes internos para respetar los iconos del diseño gráfico (credencial /
        // silueta / candado)
        int padDni = (int) (64 * sx);
        int padNombre = (int) (56 * sx);
        int padApellido = (int) (56 * sx);
        int padPass = (int) (60 * sx);
        int padDerecho = (int) (14 * sx);
        int padVertical = (int) (2 * sy); // offset para centrar visualmente el texto

        txtDni.setBorder(BorderFactory.createEmptyBorder(0, padDni, padVertical, padDerecho));
        txtNombre.setBorder(BorderFactory.createEmptyBorder(0, padNombre, padVertical, padDerecho));
        txtApellido.setBorder(BorderFactory.createEmptyBorder(0, padApellido, padVertical, padDerecho));
        txtContrasena.setBorder(BorderFactory.createEmptyBorder(0, padPass, padVertical, padDerecho));

        // Coordenadas calculadas con máxima precisión para la nueva imagen (1672 x
        // 941):
        // Campo DNI: X=944, Y=252, W=648, H=50
        txtDni.setBounds((int) (944 * sx), (int) (252 * sy), (int) (648 * sx), (int) (50 * sy));

        // Campo NOMBRE: X=944, Y=346, W=312, H=50
        txtNombre.setBounds((int) (944 * sx), (int) (346 * sy), (int) (312 * sx), (int) (50 * sy));

        // Campo APELLIDO: X=1288, Y=346, W=304, H=50
        txtApellido.setBounds((int) (1288 * sx), (int) (346 * sy), (int) (304 * sx), (int) (50 * sy));

        // Campo CONTRASEÑA: X=944, Y=442, W=648, H=50
        txtContrasena.setBounds((int) (944 * sx), (int) (442 * sy), (int) (648 * sx), (int) (50 * sy));

        // Desplegable TIPO DE USUARIO: X=944, Y=535, W=648, H=44
        cbTipo.setBounds((int) (944 * sx), (int) (535 * sy), (int) (648 * sx), (int) (44 * sy));

        // Desplegable ¿ES ESTUDIANTE?: X=944, Y=616, W=648, H=44
        cbEstudiante.setBounds((int) (944 * sx), (int) (616 * sy), (int) (648 * sx), (int) (44 * sy));

        // Botón CREAR CUENTA: X=944, Y=684, W=648, H=54
        btnCrear.setBounds((int) (944 * sx), (int) (684 * sy), (int) (648 * sx), (int) (54 * sy));

        // Botón VOLVER AL INGRESO: X=944, Y=754, W=648, H=47
        btnVolver.setBounds((int) (944 * sx), (int) (754 * sy), (int) (648 * sx), (int) (47 * sy));
    }

    private void volverAlIngreso() {
        dispose();
        if (ventanaPadre != null) {
            ventanaPadre.setLocationRelativeTo(null);
            ventanaPadre.setVisible(true);
        }
    }

    private void registrarCuenta() {
        String dni = txtDni.getText().trim();
        String nombre = txtNombre.getText().trim();
        String apellido = txtApellido.getText().trim();
        String contrasena = new String(txtContrasena.getPassword()).trim();
        String tipo = (String) cbTipo.getSelectedItem();
        boolean esEstudiante = "Sí".equals(cbEstudiante.getSelectedItem());

        // Validaciones de datos
        if (dni.isEmpty() || nombre.isEmpty() || apellido.isEmpty() || contrasena.isEmpty()) {
            DialogoUtil.advertencia(this, "Por favor complete todos los campos requeridos.", "Campos incompletos");
            return;
        }

        if (!dni.matches("\\d+")) {
            DialogoUtil.error(this, "El DNI debe contener únicamente números.", "Dato inválido");
            txtDni.requestFocus();
            return;
        }

        if (!nombre.matches("[a-zA-ZáéíóúÁÉÍÓÚñÑüÜ\\s]+") || !apellido.matches("[a-zA-ZáéíóúÁÉÍÓÚñÑüÜ\\s]+")) {
            DialogoUtil.error(this, "El Nombre y Apellido deben contener únicamente letras.", "Dato inválido");
            return;
        }

        if (contrasena.length() < 6) {
            DialogoUtil.advertencia(this, "Por razones de seguridad, la contraseña debe tener al menos 6 caracteres.",
                    "Contraseña demasiado corta");
            txtContrasena.requestFocus();
            return;
        }

        // Verificar si el DNI ya está registrado
        if (DatabaseManager.existeDni(dni)) {
            DialogoUtil.advertencia(this,
                    "Ya existe una cuenta registrada con ese DNI.\nSi olvidaste tu contraseña, contactá a un administrador.",
                    "DNI ya registrado");
            return;
        }

        // Guardar cuenta en la base de datos
        boolean exito = DatabaseManager.guardarCuenta(dni, nombre, apellido, contrasena, tipo, esEstudiante);
        if (exito) {
            DialogoUtil.exito(this, "¡Cuenta creada exitosamente!\nYa podés ingresar con tus datos en el sistema.",
                    "Registro exitoso");
            volverAlIngreso();
        } else {
            DialogoUtil.error(this, "Error inesperado al registrar la cuenta.\nPor favor, intentá nuevamente.",
                    "Error de registro");
        }
    }

    @Override
    public void setVisible(boolean b) {
        if (b) {
            setLocationRelativeTo(null);
        }
        super.setVisible(b);
    }
}
