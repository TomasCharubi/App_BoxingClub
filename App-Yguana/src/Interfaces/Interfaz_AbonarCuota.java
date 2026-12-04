package Interfaces;

import Dato.ClienteBoxeo;
import Run.BaseDatosYguana;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.net.URL;
import java.sql.SQLException;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Interfaz de Abonar Cuota de Yguana Boxing Club.
 * Utiliza como fondo "abonar_cuota.jpg" (2752 x 1536).
 * Detecta automáticamente al cliente registrado al ingresar su DNI o su Apellido + Nombre,
 * acredita el pago mensual extendiendo su vencimiento por +1 mes (actualizando fechas y
 * estado en Informe General), e impide acreditar pagos a personas no registradas.
 */
public class Interfaz_AbonarCuota extends JFrame {

    // Cambiar a true solo si se desea visualizar con color las cajas de los sensores
    private static final boolean MODO_GUIA_SENSORES = false;

    private static final double ORIG_WIDTH = 2752.0;
    private static final double ORIG_HEIGHT = 1536.0;

    private static final Color COLOR_VERDE_OSCURO = new Color(35, 75, 15);
    private static final Color COLOR_VERDE_NEON = new Color(145, 225, 25);
    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JFrame ventanaPadre;
    private Point mouseClickPoint;
    private Image imgFondo;

    // 3 Campos invisibles sobre el diseño
    private JTextField txtDni;
    private JTextField txtApellido;
    private JTextField txtNombre;

    // Etiqueta transparente informativa de detección en tiempo real
    private JLabel lblDeteccion;

    // Botones invisibles
    private JButton btnMinimizar;
    private JButton btnCerrar;
    private JButton btnCancelar;
    private JButton btnAcreditarPago;

    // Control de autocompletado sin ciclos recursivos
    private boolean actualizandoAuto = false;
    private boolean nombreAutocompletado = false;
    private boolean nombreAutoPorApellido = false;
    private boolean dniAutocompletado = false;
    private ClienteBoxeo clienteDetectado = null;

    public Interfaz_AbonarCuota() {
        this(null);
    }

    public Interfaz_AbonarCuota(JFrame parent) {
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

        // ── Cargar imagen 2.7K aclarada y con escalado multipaso sin pixelado ─
        final java.awt.image.BufferedImage imgOpt = ImagenCalidadUtil.cargarImagenOptimizada(
                "abonar_cuota.jpg", 0.84);
        imgFondo = imgOpt;
        JPanel panelFondo = ImagenCalidadUtil.crearPanelFondoNitido(imgOpt, 0.16f);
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
        btnCerrar.addActionListener(e -> volverAlPanel());
        panelFondo.add(btnCerrar);

        // ── 3 Campos JTextField invisibles (DNI, APELLIDO, NOMBRE) ───────────
        txtDni = crearCampoCristalInvisible(349, 762, 658, 115, 104);
        txtApellido = crearCampoCristalInvisible(1092, 762, 633, 115, 136);
        txtNombre = crearCampoCristalInvisible(1809, 762, 648, 115, 136);

        // Navegación con Enter
        txtDni.addActionListener(e -> {
            if (clienteDetectado != null) {
                acreditarPago();
            } else {
                txtApellido.requestFocusInWindow();
            }
        });
        txtApellido.addActionListener(e -> {
            if (clienteDetectado != null) {
                actualizandoAuto = true;
                try {
                    txtApellido.setText(clienteDetectado.getApellido());
                } finally {
                    actualizandoAuto = false;
                }
                acreditarPago();
            } else {
                txtNombre.requestFocusInWindow();
            }
        });
        txtApellido.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                if (clienteDetectado != null && dniAutocompletado && !actualizandoAuto) {
                    actualizandoAuto = true;
                    try {
                        txtApellido.setText(clienteDetectado.getApellido());
                    } finally {
                        actualizandoAuto = false;
                    }
                }
            }
        });
        txtNombre.addActionListener(e -> acreditarPago());

        configurarDeteccionEnTiempoReal();

        panelFondo.add(txtDni);
        panelFondo.add(txtApellido);
        panelFondo.add(txtNombre);

        // ── Indicador transparente de cliente detectado y nuevo vencimiento ──
        lblDeteccion = new JLabel("", SwingConstants.CENTER);
        lblDeteccion.setOpaque(false);
        panelFondo.add(lblDeteccion);

        // ── Botones inferiores CANCELAR y ACREDITAR PAGO ─────────────────────
        btnCancelar = crearBotonInvisible(new Color(255, 120, 0, 100));
        btnCancelar.addActionListener(e -> volverAlPanel());
        panelFondo.add(btnCancelar);

        btnAcreditarPago = crearBotonInvisible(new Color(0, 255, 100, 100));
        btnAcreditarPago.addActionListener(e -> acreditarPago());
        panelFondo.add(btnAcreditarPago);

        // Tecla ESC para volver al panel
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
     * Crea un JTextField 100% invisible que al recibir foco o tener texto oculta el
     * placeholder preimpreso ("Buscar o ingresar DNI...", etc.) proyectando la textura
     * limpia del cristal desenfocado de la misma caja, sin tapar el icono izquierdo ni bordes.
     */
    private JTextField crearCampoCristalInvisible(int boxOrigX, int boxOrigY, int boxOrigW, int boxOrigH,
            int maskOffsetOrigX) {
        JTextField txt = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                if (isFocusOwner() || !getText().isEmpty()) {
                    double sx = getWidth() / (double) boxOrigW;
                    double sy = getHeight() / (double) boxOrigH;
                    int dstX1 = (int) (maskOffsetOrigX * sx);
                    int dstX2 = getWidth() - (int) (22 * sx);
                    int dstY1 = (int) (16 * sy);
                    int dstY2 = getHeight() - (int) (16 * sy);

                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    if (imgFondo != null && dstX2 > dstX1 && dstY2 > dstY1) {
                        // Tomamos la franja limpia superior de la misma caja (Y=boxOrigY+8..boxOrigY+24)
                        // para fundirse con la textura exacta del cristal desenfocado de fondo
                        int srcX1 = boxOrigX + maskOffsetOrigX;
                        int srcX2 = boxOrigX + boxOrigW - 22;
                        int srcY1 = boxOrigY + 8;
                        int srcY2 = boxOrigY + 24;
                        g2.drawImage(imgFondo, dstX1, dstY1, dstX2, dstY2, srcX1, srcY1, srcX2, srcY2, this);
                    } else {
                        g2.setColor(new Color(40, 44, 36));
                        g2.fillRoundRect(dstX1, dstY1, Math.max(0, dstX2 - dstX1), Math.max(0, dstY2 - dstY1), 10, 10);
                    }
                    g2.dispose();
                }

                if (MODO_GUIA_SENSORES) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(new Color(0, 220, 120, 75));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };

        txt.setOpaque(false);
        txt.setBackground(new Color(0, 0, 0, 0));
        txt.setForeground(Color.WHITE);
        txt.setCaretColor(COLOR_VERDE_NEON);
        txt.setSelectionColor(new Color(145, 225, 25, 110));
        txt.setSelectedTextColor(Color.BLACK);
        txt.setToolTipText(null);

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

    // ── Detección automática de clientes al ingresar DNI o Apellido + Nombre ─

    private void configurarDeteccionEnTiempoReal() {
        txtDni.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { alCambiarDni(); }
            @Override public void removeUpdate(DocumentEvent e) { alCambiarDni(); }
            @Override public void changedUpdate(DocumentEvent e) { alCambiarDni(); }
        });

        DocumentListener listenerNombreApellido = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { alCambiarApellidoONombre(); }
            @Override public void removeUpdate(DocumentEvent e) { alCambiarApellidoONombre(); }
            @Override public void changedUpdate(DocumentEvent e) { alCambiarApellidoONombre(); }
        };
        txtApellido.getDocument().addDocumentListener(listenerNombreApellido);
        txtNombre.getDocument().addDocumentListener(listenerNombreApellido);
    }

    private void alCambiarDni() {
        if (actualizandoAuto) return;
        dniAutocompletado = false;

        String dni = txtDni.getText().trim().replace(".", "").replace(" ", "");
        if (dni.isEmpty()) {
            clienteDetectado = null;
            if (nombreAutocompletado) {
                actualizandoAuto = true;
                try {
                    txtApellido.setText("");
                    txtNombre.setText("");
                    nombreAutocompletado = false;
                } finally {
                    actualizandoAuto = false;
                }
            }
            actualizarBannerDeteccion(null, "");
            repaint();
            return;
        }

        ClienteBoxeo encontrado = BaseDatosYguana.obtenerClientePorDni(dni);
        if (encontrado != null && encontrado.isActivo()) {
            clienteDetectado = encontrado;
            actualizandoAuto = true;
            try {
                if (!txtApellido.isFocusOwner()) {
                    txtApellido.setText(encontrado.getApellido());
                }
                if (!txtNombre.isFocusOwner()) {
                    txtNombre.setText(encontrado.getNombre());
                }
                nombreAutocompletado = true;
            } finally {
                actualizandoAuto = false;
            }
            actualizarBannerDeteccion(encontrado, null);
        } else {
            clienteDetectado = null;
            if (nombreAutocompletado) {
                actualizandoAuto = true;
                try {
                    txtApellido.setText("");
                    txtNombre.setText("");
                    nombreAutocompletado = false;
                } finally {
                    actualizandoAuto = false;
                }
            }
            if (dni.length() >= 7) {
                actualizarBannerDeteccion(null,
                        "No existe ningún cliente registrado con el DNI " + dni
                                + " — primero debés darlo de alta en 'Añadir Cliente'.");
            } else {
                actualizarBannerDeteccion(null, "");
            }
        }
        repaint();
    }

    private void alCambiarApellidoONombre() {
        if (actualizandoAuto) return;

        // Si el usuario editó manualmente el Nombre (y no fue llenado por Apellido), quitamos la marca
        if (txtNombre.isFocusOwner()) {
            nombreAutoPorApellido = false;
        }
        if (txtApellido.isFocusOwner()) {
            nombreAutocompletado = false;
        }

        String ape = txtApellido.getText().trim();
        String nom = nombreAutoPorApellido ? "" : txtNombre.getText().trim();
        String dniActual = txtDni.getText().trim().replace(".", "").replace(" ", "");

        // Si el usuario escribió manualmente un DNI fijo, validamos contra ese DNI
        if (!dniActual.isEmpty() && !dniAutocompletado) {
            ClienteBoxeo porDni = BaseDatosYguana.obtenerClientePorDni(dniActual);
            if (porDni != null && porDni.isActivo()) {
                boolean coincideApe = ape.isEmpty() || normalizar(porDni.getApellido()).startsWith(normalizar(ape));
                boolean coincideNom = nom.isEmpty() || normalizar(porDni.getNombre()).startsWith(normalizar(nom));
                if (coincideApe && coincideNom) {
                    clienteDetectado = porDni;
                    actualizarBannerDeteccion(porDni, null);
                } else {
                    clienteDetectado = null;
                    actualizarBannerDeteccion(null,
                            "Atención: el DNI " + dniActual + " pertenece a "
                                    + porDni.getApellido() + ", " + porDni.getNombre() + ".");
                }
            }
            return;
        }

        // Búsqueda automática por Apellido (igual que DNI) o Apellido + Nombre
        if (ape.length() >= 2) {
            List<ClienteBoxeo> coincidencias = BaseDatosYguana.buscarClientesPorApellidoYNombre(ape, nom);
            ClienteBoxeo unico = seleccionarCoincidenciaUnica(coincidencias, ape, nom);
            if (unico != null) {
                clienteDetectado = unico;
                actualizandoAuto = true;
                try {
                    txtDni.setText(unico.getDni());
                    dniAutocompletado = true;
                    if (!txtNombre.isFocusOwner()) {
                        txtNombre.setText(unico.getNombre());
                        nombreAutoPorApellido = true;
                    }
                } finally {
                    actualizandoAuto = false;
                }
                actualizarBannerDeteccion(unico, null);
                repaint();
                return;
            }

            // Si hay múltiples clientes con el mismo apellido, limpiar autocompletados previos y avisar
            limpiarAutocompletadosDesdeApellido();
            if (coincidencias.size() > 1) {
                StringBuilder detalle = new StringBuilder();
                int limite = Math.min(3, coincidencias.size());
                for (int i = 0; i < limite; i++) {
                    if (i > 0) detalle.append(" · ");
                    ClienteBoxeo c = coincidencias.get(i);
                    detalle.append(c.getApellido()).append(", ").append(c.getNombre())
                           .append(" (DNI ").append(c.getDni()).append(")");
                }
                if (coincidencias.size() > 3) {
                    detalle.append("...");
                }
                actualizarBannerDeteccion(null,
                        coincidencias.size() + " clientes encontrados: " + detalle + " — Completá el Nombre.");
            } else if (ape.length() >= 3) {
                actualizarBannerDeteccion(null,
                        "No existe ningún cliente registrado con esos datos — primero debés darlo de alta en 'Añadir Cliente'.");
            } else {
                actualizarBannerDeteccion(null, "");
            }
            repaint();
            return;
        }

        limpiarAutocompletadosDesdeApellido();
        actualizarBannerDeteccion(null, "");
        repaint();
    }

    private void limpiarAutocompletadosDesdeApellido() {
        clienteDetectado = null;
        actualizandoAuto = true;
        try {
            if (dniAutocompletado) {
                txtDni.setText("");
                dniAutocompletado = false;
            }
            if (nombreAutoPorApellido) {
                txtNombre.setText("");
                nombreAutoPorApellido = false;
            }
        } finally {
            actualizandoAuto = false;
        }
    }

    private ClienteBoxeo seleccionarCoincidenciaUnica(List<ClienteBoxeo> lista, String ape, String nom) {
        if (lista.size() == 1) {
            return lista.get(0);
        }
        String apeN = normalizar(ape);
        String nomN = normalizar(nom);
        List<ClienteBoxeo> exactos = new ArrayList<>();
        for (ClienteBoxeo c : lista) {
            boolean apeExacto = normalizar(c.getApellido()).equals(apeN);
            boolean nomCoincide = nomN.isEmpty() || normalizar(c.getNombre()).equals(nomN);
            if (apeExacto && nomCoincide) {
                exactos.add(c);
            }
        }
        return exactos.size() == 1 ? exactos.get(0) : null;
    }

    private void actualizarBannerDeteccion(ClienteBoxeo c, String mensajeError) {
        if (lblDeteccion == null) return;
        if (c != null) {
            String estadoActual = c.getEstadoCuota();
            String colorEstHex = switch (estadoActual) {
                case "AL DÍA" -> "#91E119";
                case "POR VENCER" -> "#FFC32D";
                default -> "#FF5555";
            };
            LocalDate hoy = LocalDate.now();
            LocalDate nuevoVenc = BaseDatosYguana.calcularNuevoVencimiento(c);
            lblDeteccion.setText("<html><div style='text-align:center;'>"
                    + "<span style='color:#91E119; font-weight:bold;'>✔ Cliente detectado:</span> "
                    + "<span style='color:#FFFFFF; font-weight:bold;'>" + c.getNombreCompleto()
                    + " (DNI " + c.getDni() + ")</span><br>"
                    + "<span style='color:#D0D6D0;'>Vencimiento anterior: <b>" + c.getFechaVencimientoFormateada()
                    + "</b> (<span style='color:" + colorEstHex + "; font-weight:bold;'>" + estadoActual
                    + "</span>) &nbsp;|&nbsp; Pago hoy <b>" + hoy.format(FMT_FECHA)
                    + "</b> &nbsp;➔&nbsp; Vence: "
                    + "<span style='color:#91E119; font-weight:bold;'>" + nuevoVenc.format(FMT_FECHA)
                    + " (AL DÍA)</span></span>"
                    + "</div></html>");
        } else if (mensajeError != null && !mensajeError.isEmpty()) {
            lblDeteccion.setText("<html><div style='text-align:center; color:#FF6B6B; font-weight:bold;'>"
                    + "⚠ " + mensajeError + "</div></html>");
        } else {
            lblDeteccion.setText("");
        }
    }

    // ── Posicionamiento proporcional sobre "abonar_cuota.jpg" (2752 x 1536) ──

    private void ajustarPosiciones(int w, int h) {
        double sx = w / ORIG_WIDTH;
        double sy = h / ORIG_HEIGHT;

        // 1. Botones de ventana [-] y [X]
        btnMinimizar.setBounds((int) (2515 * sx), (int) (26 * sy), (int) (93 * sx), (int) (89 * sy));
        btnCerrar.setBounds((int) (2640 * sx), (int) (26 * sy), (int) (92 * sx), (int) (89 * sy));

        // 2. 3 Campos invisibles (DNI, APELLIDO, NOMBRE)
        int fontSize = Math.max(13, (int) (31 * sy));
        Font fuenteCampo = new Font("Segoe UI", Font.BOLD, fontSize);
        txtDni.setFont(fuenteCampo);
        txtApellido.setFont(fuenteCampo);
        txtNombre.setFont(fuenteCampo);

        txtDni.setBorder(BorderFactory.createEmptyBorder(0, (int) (115 * sx), 0, (int) (22 * sx)));
        txtApellido.setBorder(BorderFactory.createEmptyBorder(0, (int) (150 * sx), 0, (int) (22 * sx)));
        txtNombre.setBorder(BorderFactory.createEmptyBorder(0, (int) (150 * sx), 0, (int) (22 * sx)));

        txtDni.setBounds((int) (349 * sx), (int) (762 * sy), (int) (658 * sx), (int) (115 * sy));
        txtApellido.setBounds((int) (1092 * sx), (int) (762 * sy), (int) (633 * sx), (int) (115 * sy));
        txtNombre.setBounds((int) (1809 * sx), (int) (762 * sy), (int) (648 * sx), (int) (115 * sy));

        // 3. Banner informativo transparente en el espacio central inferior de la tarjeta
        int fontInfo = Math.max(11, (int) (24 * sy));
        lblDeteccion.setFont(new Font("Segoe UI", Font.PLAIN, fontInfo));
        lblDeteccion.setBounds((int) (350 * sx), (int) (935 * sy), (int) (2105 * sx), (int) (190 * sy));

        // 4. Botones inferiores CANCELAR y ACREDITAR PAGO
        btnCancelar.setBounds((int) (941 * sx), (int) (1204 * sy), (int) (412 * sx), (int) (113 * sy));
        btnAcreditarPago.setBounds((int) (1394 * sx), (int) (1204 * sy), (int) (421 * sx), (int) (113 * sy));
    }

    // ── Validación y acreditación de cuota mensual (+1 mes) ──────────────────

    public static ClienteBoxeo resolverYValidarClienteParaPago(String dniRaw, String apellidoRaw, String nombreRaw)
            throws DatosClienteInvalidosException, ClienteNoEncontradoException {

        String dni = dniRaw != null ? dniRaw.trim().replace(".", "").replace(" ", "") : "";
        String apellido = apellidoRaw != null ? apellidoRaw.trim() : "";
        String nombre = nombreRaw != null ? nombreRaw.trim() : "";

        if (dni.isEmpty() && apellido.isEmpty() && nombre.isEmpty()) {
            throw new DatosClienteInvalidosException("DNI",
                    "Por favor ingresá el DNI o el Apellido y Nombre del cliente registrado.");
        }

        // Caso 1: Se ingresó DNI
        if (!dni.isEmpty()) {
            if (!dni.matches("\\d{7,9}")) {
                throw new DatosClienteInvalidosException("DNI",
                        "El DNI ingresado debe contener únicamente números (entre 7 y 9 dígitos).");
            }
            ClienteBoxeo existente = BaseDatosYguana.obtenerClientePorDni(dni);
            if (existente == null || !existente.isActivo()) {
                throw new ClienteNoEncontradoException(
                        "No existe ningún cliente registrado con el DNI " + dni + ".\n"
                                + "Recordá que 'Abonar Cuota' solo extiende cuotas de clientes existentes; "
                                + "si es un alumno nuevo primero registralo en 'Añadir Cliente'.");
            }

            // Verificar coherencia si también escribió apellido o nombre (admite prefijo por autocompletado)
            if (!apellido.isEmpty() && !normalizar(existente.getApellido()).startsWith(normalizar(apellido))) {
                throw new DatosClienteInvalidosException("APELLIDO",
                        "El apellido ingresado no coincide con el DNI " + dni + " (registrado como: "
                                + existente.getApellido() + ", " + existente.getNombre() + ").");
            }
            if (!nombre.isEmpty() && !normalizar(existente.getNombre()).startsWith(normalizar(nombre))) {
                throw new DatosClienteInvalidosException("NOMBRE",
                        "El nombre ingresado no coincide con el DNI " + dni + " (registrado como: "
                                + existente.getApellido() + ", " + existente.getNombre() + ").");
            }
            return existente;
        }

        // Caso 2: No ingresó DNI, busca por Apellido y Nombre exactos
        if (apellido.isEmpty()) {
            throw new DatosClienteInvalidosException("APELLIDO",
                    "Ingresá el DNI o completá tanto el Apellido como el Nombre del cliente.");
        }
        if (nombre.isEmpty()) {
            throw new DatosClienteInvalidosException("NOMBRE",
                    "Ingresá el DNI o completá tanto el Apellido como el Nombre del cliente.");
        }

        String apeN = normalizar(apellido);
        String nomN = normalizar(nombre);
        List<ClienteBoxeo> exactos = new ArrayList<>();
        for (ClienteBoxeo c : BaseDatosYguana.listarClientesActivos()) {
            if (normalizar(c.getApellido()).equals(apeN) && normalizar(c.getNombre()).equals(nomN)) {
                exactos.add(c);
            }
        }

        if (exactos.isEmpty()) {
            throw new ClienteNoEncontradoException(
                    "No se encontró ningún cliente registrado como \"" + apellido + ", " + nombre + "\".\n"
                            + "Si es un cliente nuevo, primero debés registrarlo en 'Añadir Cliente'.");
        }
        if (exactos.size() > 1) {
            throw new DatosClienteInvalidosException("DNI",
                    "Existen varios clientes llamados \"" + apellido + ", " + nombre + "\".\n"
                            + "Por favor ingresá su DNI para acreditar el pago al cliente correcto.");
        }
        return exactos.get(0);
    }

    private void acreditarPago() {
        try {
            ClienteBoxeo previo = resolverYValidarClienteParaPago(
                    txtDni.getText(),
                    txtApellido.getText(),
                    txtNombre.getText());

            String vencAnterior = previo.getFechaVencimientoFormateada();
            String estadoAnterior = previo.getEstadoCuota();

            ClienteBoxeo actualizado = BaseDatosYguana.acreditarPagoCuotaMensual(previo.getDni());

            String hoyFmt = LocalDate.now().format(FMT_FECHA);
            DialogoUtil.exito(this,
                    "¡Pago mensual acreditado con éxito!\n"
                            + "• Cliente: " + actualizado.getNombreCompleto() + " (DNI: " + actualizado.getDni() + ")\n"
                            + "• Fecha de pago: " + hoyFmt + " (vencimiento anterior: " + vencAnterior + " - " + estadoAnterior + ")\n"
                            + "• Nuevo vencimiento (1 mes desde el pago): " + actualizado.getFechaVencimientoFormateada()
                            + " (" + actualizado.getEstadoCuota() + ")",
                    "Cuota Acreditada");

            limpiarFormulario();

        } catch (DatosClienteInvalidosException ex) {
            DialogoUtil.advertencia(this, ex.getMessage(), "Datos inválidos");
            switch (ex.getCampo()) {
                case "APELLIDO" -> txtApellido.requestFocusInWindow();
                case "NOMBRE" -> txtNombre.requestFocusInWindow();
                default -> txtDni.requestFocusInWindow();
            }
        } catch (ClienteNoEncontradoException ex) {
            DialogoUtil.error(this, ex.getMessage(), "Cliente no registrado");
            txtDni.requestFocusInWindow();
        } catch (SQLException ex) {
            DialogoUtil.error(this,
                    "Error al registrar la acreditación en la base de datos:\n" + ex.getMessage(),
                    "Error de Base de Datos");
        }
    }

    private void limpiarFormulario() {
        actualizandoAuto = true;
        try {
            txtDni.setText("");
            txtApellido.setText("");
            txtNombre.setText("");
            nombreAutocompletado = false;
            nombreAutoPorApellido = false;
            dniAutocompletado = false;
            clienteDetectado = null;
            actualizarBannerDeteccion(null, "");
        } finally {
            actualizandoAuto = false;
        }
        repaint();
        txtDni.requestFocusInWindow();
    }

    private static String normalizar(String s) {
        if (s == null) return "";
        String norm = Normalizer.normalize(s.trim().toLowerCase(), Normalizer.Form.NFD);
        return norm.replaceAll("\\p{InCombiningDiacriticalMarks}+", "").replaceAll("\\s+", " ");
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
            new Interfaz_AbonarCuota().setVisible(true);
        });
    }
}
