package Interfaces;

import Dato.ClienteBoxeo;
import Run.BaseDatosYguana;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.net.URL;
import java.sql.SQLException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Interfaz de alta de clientes de Yguana Boxing Club.
 * Utiliza como fondo "Formulario de Cliente del Club de Boxeo.png" (1672 x 941)
 * con JTextFields invisibles posicionados milimétricamente sobre cada campo,
 * validaciones completas con excepciones propias y persistencia en SQLite.
 */
public class Interfaz_AnadirCliente extends JFrame {

    // Cambiar a true solo si se desea visualizar con color las cajas de los sensores
    private static final boolean MODO_GUIA_SENSORES = false;

    private static final double ORIG_WIDTH = 1672.0;
    private static final double ORIG_HEIGHT = 941.0;

    private static final Color COLOR_VERDE_OSCURO = new Color(35, 75, 15);
    private static final Color COLOR_TEXTO_CAMPO = new Color(22, 25, 22);
    private static final Color COLOR_CARET_VERDE = new Color(95, 165, 10);
    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private JFrame ventanaPadre;
    private Point mouseClickPoint;

    // Campos de texto invisibles sobre el formulario
    private JTextField txtNombre;
    private JTextField txtApellido;
    private JTextField txtDni;
    private JTextField txtEdad;
    private JTextField txtTelefono;
    private JTextField txtApodo;
    private JTextField txtFechaIngreso;

    // Botones invisibles sobre el diseño
    private JButton btnMinimizar;
    private JButton btnCerrar;
    private JButton btnCancelar;
    private JButton btnGuardar;
    private JButton btnHoyCalendario;

    public Interfaz_AnadirCliente() {
        this(null);
    }

    public Interfaz_AnadirCliente(JFrame parent) {
        this.ventanaPadre = parent;
        initComponents();
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setSize(1000, 563); // Proporción exacta 1672 x 941
        setLocationRelativeTo(null);
        setResizable(false);
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 24, 24));

        // ── Cargar imagen de fondo ───────────────────────────────────────────
        ImageIcon fondoIcon = null;
        try {
            URL imgUrl = getClass().getResource("/Imagenes/Formulario de Cliente del Club de Boxeo.png");
            if (imgUrl != null) {
                fondoIcon = new ImageIcon(imgUrl);
            } else {
                File file = new File("src/Imagenes/Formulario de Cliente del Club de Boxeo.png");
                if (!file.exists()) {
                    file = new File("App-Yguana/src/Imagenes/Formulario de Cliente del Club de Boxeo.png");
                }
                if (file.exists()) {
                    fondoIcon = new ImageIcon(file.getAbsolutePath());
                }
            }
        } catch (Exception e) {
            System.err.println("Error al cargar imagen de Añadir Cliente: " + e.getMessage());
        }
        final Image imgFondo = (fondoIcon != null) ? fondoIcon.getImage() : null;

        // ── Panel de fondo con interpolación bicúbica ────────────────────────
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

        // ── Botones de control de ventana (arriba a la derecha en la imagen) ─
        btnMinimizar = crearBotonInvisible(new Color(255, 255, 0, 100));
        btnMinimizar.addActionListener(e -> setState(JFrame.ICONIFIED));
        panelFondo.add(btnMinimizar);

        btnCerrar = crearBotonInvisible(new Color(255, 0, 0, 100));
        btnCerrar.addActionListener(e -> volverAlPanel());
        panelFondo.add(btnCerrar);

        // ── 7 Campos JTextField invisibles sobre las cajas blancas del diseño ─
        txtNombre = crearCampoInvisible(new Color(253, 252, 254), 570.0, 52.0, 16, true);
        txtApellido = crearCampoInvisible(new Color(253, 253, 253), 570.0, 52.0, 16, false);
        txtDni = crearCampoInvisible(new Color(252, 252, 253), 570.0, 52.0, 16, false);
        txtEdad = crearCampoInvisible(new Color(253, 253, 253), 570.0, 52.0, 16, false);
        txtTelefono = crearCampoInvisible(new Color(252, 252, 252), 570.0, 52.0, 16, false);
        txtApodo = crearCampoInvisible(new Color(251, 252, 253), 570.0, 50.0, 16, false);
        txtFechaIngreso = crearCampoInvisible(new Color(252, 251, 253), 516.0, 49.0, 4, false);

        configurarAutoFormatoFecha(txtFechaIngreso);

        // Navegación ágil con tecla Enter entre cada campo hasta Guardar
        txtNombre.addActionListener(e -> txtApellido.requestFocusInWindow());
        txtApellido.addActionListener(e -> txtDni.requestFocusInWindow());
        txtDni.addActionListener(e -> txtEdad.requestFocusInWindow());
        txtEdad.addActionListener(e -> txtTelefono.requestFocusInWindow());
        txtTelefono.addActionListener(e -> txtApodo.requestFocusInWindow());
        txtApodo.addActionListener(e -> txtFechaIngreso.requestFocusInWindow());
        txtFechaIngreso.addActionListener(e -> guardarCliente());

        panelFondo.add(txtNombre);
        panelFondo.add(txtApellido);
        panelFondo.add(txtDni);
        panelFondo.add(txtEdad);
        panelFondo.add(txtTelefono);
        panelFondo.add(txtApodo);
        panelFondo.add(txtFechaIngreso);

        // ── Botón invisible sobre el icono derecho de calendario en Fecha Ingreso ─
        // Al hacer clic en el pequeño calendario derecho completa la fecha de hoy (DD/MM/AAAA)
        btnHoyCalendario = crearBotonInvisible(new Color(0, 180, 255, 100));
        btnHoyCalendario.addActionListener(e -> {
            txtFechaIngreso.setText(LocalDate.now().format(FMT_FECHA));
            txtFechaIngreso.requestFocusInWindow();
            txtFechaIngreso.repaint();
        });
        panelFondo.add(btnHoyCalendario);

        // ── Botones CANCELAR y GUARDAR inferiores ────────────────────────────
        btnCancelar = crearBotonInvisible(new Color(255, 120, 0, 100));
        btnCancelar.addActionListener(e -> volverAlPanel());
        panelFondo.add(btnCancelar);

        btnGuardar = crearBotonInvisible(new Color(0, 255, 100, 100));
        btnGuardar.addActionListener(e -> guardarCliente());
        panelFondo.add(btnGuardar);

        // Tecla ESC para volver rápidamente al panel
        getRootPane().registerKeyboardAction(
                e -> volverAlPanel(),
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
     * Crea un JTextField transparente integrado en la imagen de fondo:
     * - Cuando está vacío y sin foco deja ver el texto guía ("Ingrese el...") de la imagen.
     * - Al enfocar o escribir, cubre limpiamente solo el área de texto con el blanco exacto
     *   del recuadro (sin tapar el ícono izquierdo ni los bordes redondeados) para que el
     *   texto ingresado nunca se superponga con las letras grises del fondo.
     */
    private JTextField crearCampoInvisible(Color colorFondoCaja, double anchoOrig, double altoOrig,
            int margenDerMask, boolean ocultarBarraEstatica) {
        JTextField txt = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                double sx = getWidth() / anchoOrig;
                double sy = getHeight() / altoOrig;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                if (isFocusOwner() || !getText().isEmpty()) {
                    int maskX = (int) (68 * sx);
                    int maskW = getWidth() - maskX - (int) (margenDerMask * sx);
                    int maskY = (int) (3 * sy);
                    int maskH = getHeight() - (int) (6 * sy);
                    g2.setColor(colorFondoCaja);
                    g2.fillRect(maskX, maskY, Math.max(0, maskW), Math.max(0, maskH));
                } else if (ocultarBarraEstatica) {
                    // Oculta la barrita "|" estática impresa en el campo NOMBRE cuando no tiene foco
                    int barX = (int) (70 * sx);
                    int barW = (int) (8 * sx);
                    int barY = (int) (6 * sy);
                    int barH = getHeight() - (int) (12 * sy);
                    g2.setColor(colorFondoCaja);
                    g2.fillRect(barX, barY, Math.max(2, barW), Math.max(2, barH));
                }

                if (MODO_GUIA_SENSORES) {
                    g2.setColor(new Color(0, 200, 120, 80));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };

        txt.setOpaque(false);
        txt.setForeground(COLOR_TEXTO_CAMPO);
        txt.setCaretColor(COLOR_CARET_VERDE);
        txt.setSelectionColor(new Color(145, 225, 25, 120));
        txt.setSelectedTextColor(Color.BLACK);

        txt.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                txt.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                txt.repaint();
            }
        });

        return txt;
    }

    /**
     * Facilita la escritura de fechas DD/MM/AAAA insertando las barras '/' automáticamente
     * al escribir los dígitos de día y mes, sin bloquear la tecla Borrar.
     */
    private void configurarAutoFormatoFecha(JTextField campoFecha) {
        campoFecha.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (Character.isISOControl(c)) {
                    return;
                }
                if (!Character.isDigit(c) && c != '/' && c != '-') {
                    e.consume();
                    return;
                }
                String actual = campoFecha.getText();
                if (actual.length() >= 10 && campoFecha.getSelectedText() == null) {
                    e.consume();
                    return;
                }
                if (Character.isDigit(c) && campoFecha.getSelectedText() == null) {
                    if (actual.length() == 2 || actual.length() == 5) {
                        campoFecha.setText(actual + "/");
                    }
                }
            }
        });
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
     * Posiciona todos los componentes sobre "Formulario de Cliente del Club de Boxeo.png" (1672 x 941).
     */
    private void ajustarPosiciones(int w, int h) {
        double sx = w / ORIG_WIDTH;
        double sy = h / ORIG_HEIGHT;

        // Botones superiores de ventana [-] y [X]
        btnMinimizar.setBounds((int) (1476 * sx), (int) (19 * sy), (int) (75 * sx), (int) (63 * sy));
        btnCerrar.setBounds((int) (1571 * sx), (int) (19 * sy), (int) (73 * sx), (int) (63 * sy));

        // Tipografía escalada
        int fontSize = Math.max(13, (int) (18 * sy));
        Font fuente = new Font("Segoe UI", Font.BOLD, fontSize);

        int padIzq = (int) (85 * sx); // Respeta el icono izquierdo de cada campo (1018 + 85 = 1103)
        int padDer = (int) (18 * sx);

        JTextField[] camposPrincipales = {
                txtNombre, txtApellido, txtDni, txtEdad, txtTelefono, txtApodo
        };
        for (JTextField f : camposPrincipales) {
            f.setFont(fuente);
            f.setBorder(BorderFactory.createEmptyBorder(0, padIzq, 0, padDer));
        }
        txtFechaIngreso.setFont(fuente);
        txtFechaIngreso.setBorder(BorderFactory.createEmptyBorder(0, padIzq, 0, (int) (8 * sx)));

        // Coordenadas exactas medidas sobre la imagen original (1672 x 941)
        // 1. NOMBRE:             X=1018..1588 (W=570), Y=236..288 (H=52)
        txtNombre.setBounds((int) (1018 * sx), (int) (236 * sy), (int) (570 * sx), (int) (52 * sy));

        // 2. APELLIDO:           X=1018..1588 (W=570), Y=310..362 (H=52)
        txtApellido.setBounds((int) (1018 * sx), (int) (310 * sy), (int) (570 * sx), (int) (52 * sy));

        // 3. DNI:                X=1018..1588 (W=570), Y=384..436 (H=52)
        txtDni.setBounds((int) (1018 * sx), (int) (384 * sy), (int) (570 * sx), (int) (52 * sy));

        // 4. EDAD:               X=1018..1588 (W=570), Y=457..509 (H=52)
        txtEdad.setBounds((int) (1018 * sx), (int) (457 * sy), (int) (570 * sx), (int) (52 * sy));

        // 5. NÚMERO DE TELÉFONO: X=1018..1588 (W=570), Y=530..582 (H=52)
        txtTelefono.setBounds((int) (1018 * sx), (int) (530 * sy), (int) (570 * sx), (int) (52 * sy));

        // 6. APODO:              X=1018..1588 (W=570), Y=601..651 (H=50)
        txtApodo.setBounds((int) (1018 * sx), (int) (601 * sy), (int) (570 * sx), (int) (50 * sy));

        // 7. FECHA INGRESO:      X=1018..1534 (W=516), Y=669..718 (H=49) + botón calendario (1534..1578)
        txtFechaIngreso.setBounds((int) (1018 * sx), (int) (669 * sy), (int) (516 * sx), (int) (49 * sy));
        btnHoyCalendario.setBounds((int) (1534 * sx), (int) (669 * sy), (int) (44 * sx), (int) (49 * sy));

        // Botones inferiores CANCELAR y GUARDAR
        btnCancelar.setBounds((int) (830 * sx), (int) (755 * sy), (int) (379 * sx), (int) (82 * sy));
        btnGuardar.setBounds((int) (1234 * sx), (int) (755 * sy), (int) (355 * sx), (int) (82 * sy));
    }

    // ── Validación con excepciones específicas ───────────────────────────────

    /**
     * Valida exhaustivamente todos los campos del formulario lanzando la excepción correspondiente.
     */
    public static ClienteBoxeo validarYConstruirCliente(
            String nombreRaw,
            String apellidoRaw,
            String dniRaw,
            String edadRaw,
            String telefonoRaw,
            String apodoRaw,
            String fechaRaw) throws DatosClienteInvalidosException, FechaInvalidaException {

        String nombre = nombreRaw != null ? nombreRaw.trim().replaceAll("\\s+", " ") : "";
        String apellido = apellidoRaw != null ? apellidoRaw.trim().replaceAll("\\s+", " ") : "";
        String dni = dniRaw != null ? dniRaw.trim().replace(".", "").replace(" ", "") : "";
        String edadStr = edadRaw != null ? edadRaw.trim() : "";
        String telefono = telefonoRaw != null ? telefonoRaw.trim() : "";
        String apodo = apodoRaw != null ? apodoRaw.trim().replaceAll("\\s+", " ") : "";
        String fechaStr = fechaRaw != null ? fechaRaw.trim() : "";

        // 1. Validar Nombre
        if (nombre.isEmpty()) {
            throw new DatosClienteInvalidosException("NOMBRE", "Por favor ingresá el nombre del cliente.");
        }
        if (nombre.length() < 2 || nombre.length() > 60 || !nombre.matches("[a-zA-ZáéíóúÁÉÍÓÚñÑüÜ\\s]+")) {
            throw new DatosClienteInvalidosException("NOMBRE",
                    "El nombre debe contener únicamente letras y tener al menos 2 caracteres.");
        }

        // 2. Validar Apellido
        if (apellido.isEmpty()) {
            throw new DatosClienteInvalidosException("APELLIDO", "Por favor ingresá el apellido del cliente.");
        }
        if (apellido.length() < 2 || apellido.length() > 60 || !apellido.matches("[a-zA-ZáéíóúÁÉÍÓÚñÑüÜ\\s]+")) {
            throw new DatosClienteInvalidosException("APELLIDO",
                    "El apellido debe contener únicamente letras y tener al menos 2 caracteres.");
        }

        // 3. Validar DNI
        if (dni.isEmpty()) {
            throw new DatosClienteInvalidosException("DNI", "Por favor ingresá el DNI del cliente.");
        }
        if (!dni.matches("\\d{7,9}")) {
            throw new DatosClienteInvalidosException("DNI",
                    "El DNI debe contener únicamente números y tener entre 7 y 9 dígitos.");
        }

        // 4. Validar Edad
        if (edadStr.isEmpty()) {
            throw new DatosClienteInvalidosException("EDAD", "Por favor ingresá la edad del cliente.");
        }
        int edad;
        try {
            edad = Integer.parseInt(edadStr);
        } catch (NumberFormatException ex) {
            throw new DatosClienteInvalidosException("EDAD", "La edad debe ser un número entero válido.");
        }
        if (edad < 5 || edad > 95) {
            throw new DatosClienteInvalidosException("EDAD",
                    "La edad ingresada (" + edad + ") no es válida. Debe estar entre 5 y 95 años.");
        }

        // 5. Validar Teléfono
        if (telefono.isEmpty()) {
            throw new DatosClienteInvalidosException("TELEFONO", "Por favor ingresá el número de teléfono.");
        }
        String soloDigitosTel = telefono.replaceAll("[\\s\\-()+]", "");
        if (!telefono.matches("[0-9+()\\-\\s]+") || !soloDigitosTel.matches("\\d{7,15}")) {
            throw new DatosClienteInvalidosException("TELEFONO",
                    "El número de teléfono no es válido. Ingresá entre 7 y 15 dígitos numéricos.");
        }

        // 6. Validar Apodo (opcional; si se ingresa, validar largo y caracteres legibles)
        if (!apodo.isEmpty()) {
            if (apodo.length() > 40 || !apodo.matches("[a-zA-Z0-9áéíóúÁÉÍÓÚñÑüÜ\\s\\-'\".]+")) {
                throw new DatosClienteInvalidosException("APODO",
                        "El apodo contiene caracteres no permitidos o supera los 40 caracteres.");
            }
        }

        // 7. Validar Fecha de Ingreso (DD/MM/AAAA) con FechaInvalidaException
        LocalDate fechaIngreso = parsearFechaIngreso(fechaStr);

        return new ClienteBoxeo(nombre, apellido, dni, edad, telefono, apodo, fechaIngreso);
    }

    public static LocalDate parsearFechaIngreso(String fechaStr) throws FechaInvalidaException {
        if (fechaStr == null || fechaStr.isEmpty()) {
            throw new FechaInvalidaException("Por favor ingresá la fecha de ingreso en formato DD/MM/AAAA.");
        }

        String normalizada = fechaStr.replace('-', '/');
        String[] partes = normalizada.split("/");
        if (partes.length != 3) {
            throw new FechaInvalidaException(
                    "Formato de fecha incorrecto (\"" + fechaStr + "\").\nUsá el formato DD/MM/AAAA (ejemplo: 01/12/2026).");
        }

        int dia, mes, anio;
        try {
            dia = Integer.parseInt(partes[0].trim());
            mes = Integer.parseInt(partes[1].trim());
            anio = Integer.parseInt(partes[2].trim());
        } catch (NumberFormatException ex) {
            throw new FechaInvalidaException("La fecha de ingreso solo debe contener números en formato DD/MM/AAAA.");
        }

        if (partes[2].trim().length() != 4 || anio < 2000 || anio > LocalDate.now().getYear() + 1) {
            throw new FechaInvalidaException(
                    "El año ingresado (" + anio + ") no es válido. Ingresá un año de 4 dígitos (ej: "
                            + LocalDate.now().getYear() + ").");
        }
        if (mes < 1 || mes > 12) {
            throw new FechaInvalidaException("El mes ingresado (" + mes + ") no existe. Debe estar entre 01 y 12.");
        }

        try {
            return LocalDate.of(anio, mes, dia);
        } catch (DateTimeException ex) {
            throw new FechaInvalidaException(
                    "La fecha " + String.format("%02d/%02d/%04d", dia, mes, anio) + " no existe en el calendario.");
        }
    }

    private void enfocarCampo(String codigoCampo) {
        if (codigoCampo == null) return;
        switch (codigoCampo) {
            case "NOMBRE" -> txtNombre.requestFocusInWindow();
            case "APELLIDO" -> txtApellido.requestFocusInWindow();
            case "DNI" -> txtDni.requestFocusInWindow();
            case "EDAD" -> txtEdad.requestFocusInWindow();
            case "TELEFONO" -> txtTelefono.requestFocusInWindow();
            case "APODO" -> txtApodo.requestFocusInWindow();
        }
    }

    private void limpiarFormulario() {
        txtNombre.setText("");
        txtApellido.setText("");
        txtDni.setText("");
        txtEdad.setText("");
        txtTelefono.setText("");
        txtApodo.setText("");
        txtFechaIngreso.setText("");
        repaint();
        txtNombre.requestFocusInWindow();
    }

    private void guardarCliente() {
        try {
            ClienteBoxeo nuevoCliente = validarYConstruirCliente(
                    txtNombre.getText(),
                    txtApellido.getText(),
                    txtDni.getText(),
                    txtEdad.getText(),
                    txtTelefono.getText(),
                    txtApodo.getText(),
                    txtFechaIngreso.getText());

            BaseDatosYguana.guardarCliente(nuevoCliente);

            DialogoUtil.exito(this,
                    "Cliente registrado correctamente en Yguana Boxing Club:\n"
                            + "• " + nuevoCliente.getNombreCompleto() + " (DNI: " + nuevoCliente.getDni() + ")\n"
                            + "• Fecha de ingreso: " + nuevoCliente.getFechaIngresoFormateada(),
                    "Cliente Registrado");

            limpiarFormulario();

        } catch (DatosClienteInvalidosException ex) {
            DialogoUtil.advertencia(this, ex.getMessage(), "Datos inválidos");
            enfocarCampo(ex.getCampo());
        } catch (FechaInvalidaException ex) {
            DialogoUtil.error(this, ex.getMessage(), "Fecha inválida");
            txtFechaIngreso.requestFocusInWindow();
        } catch (ClienteDuplicadoException ex) {
            DialogoUtil.advertencia(this,
                    ex.getMessage() + "\nVerificá el número de documento ingresado.",
                    "Cliente ya registrado");
            txtDni.requestFocusInWindow();
        } catch (SQLException ex) {
            DialogoUtil.error(this,
                    "No se pudo guardar el cliente en la base de datos:\n" + ex.getMessage(),
                    "Error de Base de Datos");
        }
    }

    private void volverAlPanel() {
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
            new Interfaz_AnadirCliente().setVisible(true);
        });
    }
}
