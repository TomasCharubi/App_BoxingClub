package Interfaces;

import Run.DatabaseManager;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Interfaz de Historial de Reembolsos (vista del Administrador).
 * Muestra todos los reembolsos solicitados por los usuarios del sistema,
 * su estado (PENDIENTE / APLICADO) y permite visualizar el comprobante
 * digital (TicketRembolso) al hacer doble clic o pulsar el botón inferior.
 */
public class Interfaz_HistorialReembolsos extends JFrame {

    private static final Color COLOR_PRIMARIO = new Color(114, 16, 16); // Guinda institucional
    private static final Color AZUL_OSCURO = new Color(10, 31, 66);
    private static final Color AZUL_MED = new Color(13, 71, 161);
    private static final Color FILA_PAR = new Color(255, 255, 255);
    private static final Color FILA_IMPAR = new Color(242, 246, 252);
    private static final Color TEXTO_TABLA = new Color(30, 40, 70);
    private static final Color BORDE_TABLA = new Color(210, 220, 240);

    private final JFrame ventanaPadre;
    /** Todos los datos sin filtrar. */
    private List<Object[]> datos;
    /** Modelo mutable de la tabla. */
    private DefaultTableModel modeloTabla;
    private JTable tabla;
    /** Etiqueta del pie con el contador visible. */
    private JLabel lblCount;
    private int filtroMesesActual = 1;
    private String filtroDniActual = "";

    public Interfaz_HistorialReembolsos() {
        this(null);
    }

    public Interfaz_HistorialReembolsos(JFrame parent) {
        this.ventanaPadre = parent;
        initComponents();
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setSize(1200, 700);
        setLocationRelativeTo(null);

        final Image imgFondo = cargarImagen("/Imagenes/jpg_admin_2.png");

        JPanel panelRaiz = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (imgFondo != null) {
                    Graphics2D g2 = (Graphics2D) g;
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                    g2.drawImage(imgFondo, 0, 0, getWidth(), getHeight(), this);
                } else {
                    GradientPaint gp = new GradientPaint(
                            0, 0, new Color(230, 235, 248),
                            getWidth(), getHeight(), new Color(200, 210, 235));
                    ((Graphics2D) g).setPaint(gp);
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };
        panelRaiz.setBorder(BorderFactory.createLineBorder(COLOR_PRIMARIO, 2));

        // ── Botones de control ────────────────────────────────────────────────
        JButton btnMin = crearBtnControl("-", 1105, 10);
        btnMin.addActionListener(e -> setState(JFrame.ICONIFIED));
        panelRaiz.add(btnMin);

        JButton btnX = crearBtnControl("X", 1155, 10);
        btnX.addActionListener(e -> {
            dispose();
            if (ventanaPadre != null) {
                ventanaPadre.setLocationRelativeTo(null);
                ventanaPadre.setVisible(true);
            }
        });
        panelRaiz.add(btnX);

        // ── Tarjeta central ───────────────────────────────────────────────────
        int cardX = 18, cardY = 115, cardW = 1149, cardH = 550;
        JPanel tarjeta = new JPanel(new BorderLayout(0, 0));
        tarjeta.setBounds(cardX, cardY, cardW, cardH);
        tarjeta.setOpaque(false);
        panelRaiz.add(tarjeta);

        // Cabecera
        JPanel panelCabecera = new JPanel(null);
        panelCabecera.setOpaque(false);
        panelCabecera.setPreferredSize(new Dimension(cardW, 75));

        JLabel lblTitulo = new JLabel("HISTORIAL DE REEMBOLSOS");
        lblTitulo.setFont(new Font("Arial", Font.BOLD, 26));
        lblTitulo.setForeground(AZUL_OSCURO);
        lblTitulo.setBounds(146, 18, 400, 30);
        panelCabecera.add(lblTitulo);

        JLabel lblSub = new JLabel(
                "Padrón de reembolsos solicitados por los usuarios. Doble clic para ver comprobante.");
        lblSub.setFont(new Font("Segoe UI", Font.ITALIC, 13));
        lblSub.setForeground(new Color(90, 100, 120));
        lblSub.setBounds(146, 48, 410, 20);
        panelCabecera.add(lblSub);

        // ── Filtro directo por DNI ──────────────────────────────────────────
        JLabel lblIconoDni = new JLabel("🪪");
        lblIconoDni.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
        lblIconoDni.setForeground(AZUL_OSCURO);
        lblIconoDni.setToolTipText("Buscar por DNI");
        lblIconoDni.setBounds(565, 22, 32, 36);
        panelCabecera.add(lblIconoDni);

        JLabel lblDni = new JLabel("DNI:");
        lblDni.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblDni.setForeground(AZUL_OSCURO);
        lblDni.setBounds(600, 26, 35, 28);
        panelCabecera.add(lblDni);

        JTextField txtBuscarDni = new JTextField();
        txtBuscarDni.setBounds(638, 22, 130, 36);
        txtBuscarDni.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtBuscarDni.setForeground(AZUL_OSCURO);
        txtBuscarDni.setBackground(Color.WHITE);
        txtBuscarDni.setCaretColor(AZUL_OSCURO);
        txtBuscarDni.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(180, 195, 220), 1, true),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        txtBuscarDni.putClientProperty("JTextField.placeholderText", "Buscar DNI...");
        panelCabecera.add(txtBuscarDni);

        txtBuscarDni.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void actualizar() {
                filtroDniActual = txtBuscarDni.getText();
                aplicarFiltros();
            }

            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                actualizar();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                actualizar();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                actualizar();
            }
        });

        // ── Filtro por período ──────────────────────────────────────────────
        JLabel lblLupa = new JLabel("📅");
        lblLupa.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
        lblLupa.setForeground(AZUL_OSCURO);
        lblLupa.setToolTipText("Filtrar por período");
        lblLupa.setBounds(785, 22, 32, 36);
        panelCabecera.add(lblLupa);

        JLabel lblPeriodo = new JLabel("Período:");
        lblPeriodo.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblPeriodo.setForeground(AZUL_OSCURO);
        lblPeriodo.setBounds(820, 26, 60, 28);
        panelCabecera.add(lblPeriodo);

        String[] opciones = { "Último mes", "Últimos 3 meses", "Últimos 6 meses", "Todos" };
        JComboBox<String> cbFiltro = new JComboBox<>(opciones);
        cbFiltro.setBounds(885, 22, 175, 36);
        cbFiltro.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cbFiltro.setBackground(Color.WHITE);
        cbFiltro.setForeground(AZUL_OSCURO);
        cbFiltro.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cbFiltro.putClientProperty("FlatLaf.style",
                "arc: 10; buttonBackground: #721010; buttonArrowColor: #FFFFFF; focusColor: #721010;");
        cbFiltro.putClientProperty("ComboBox.buttonBackground", COLOR_PRIMARIO);
        cbFiltro.putClientProperty("ComboBox.buttonArrowColor", Color.WHITE);
        cbFiltro.putClientProperty("Component.focusColor", COLOR_PRIMARIO);
        cbFiltro.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object val,
                    int idx, boolean sel, boolean focus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, val, idx, sel, focus);
                lbl.setBackground(sel ? COLOR_PRIMARIO : Color.WHITE);
                lbl.setForeground(sel ? Color.WHITE : AZUL_OSCURO);
                lbl.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
                return lbl;
            }
        });
        panelCabecera.add(cbFiltro);
        cbFiltro.addActionListener(e -> {
            filtroMesesActual = mesesDesdeOpcion((String) cbFiltro.getSelectedItem());
            aplicarFiltros();
        });

        tarjeta.add(panelCabecera, BorderLayout.NORTH);

        // ── Carga de datos desde BD ───────────────────────────────────────────
        datos = DatabaseManager.getHistorialReembolsos();

        String[] columnas = {
                "# ID", "DNI TITULAR", "NOMBRE Y APELLIDO",
                "ESPACIO CANCELADO", "HORARIO", "FECHA ALQUILER",
                "MÉTODO PAGO", "FECHA SOLICITUD", "ESTADO"
        };

        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        DefaultTableModel modelo = modeloTabla;

        tabla = new JTable(modeloTabla) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int col) {
                Component c = super.prepareRenderer(renderer, row, col);
                if (!isRowSelected(row)) {
                    c.setBackground(row % 2 == 0 ? FILA_PAR : FILA_IMPAR);
                    c.setForeground(TEXTO_TABLA);
                } else {
                    c.setBackground(new Color(190, 210, 245));
                    c.setForeground(AZUL_OSCURO);
                }
                return c;
            }
        };

        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tabla.setRowHeight(38);
        tabla.setShowGrid(false);
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setFocusable(false);
        tabla.setSelectionBackground(new Color(190, 210, 245));
        tabla.setSelectionForeground(AZUL_OSCURO);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setCursor(new Cursor(Cursor.HAND_CURSOR));
        tabla.setFillsViewportHeight(true);
        tabla.setBackground(FILA_PAR);

        // ── Encabezado de tabla ───────────────────────────────────────────────
        JTableHeader header = tabla.getTableHeader();
        header.setFont(new Font("Arial", Font.BOLD, 12));
        header.setBackground(AZUL_OSCURO);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 40));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean foc, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                lbl.setBackground(AZUL_OSCURO);
                lbl.setForeground(Color.WHITE);
                lbl.setFont(new Font("Arial", Font.BOLD, 11));
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setOpaque(true);
                lbl.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1,
                        new Color(255, 255, 255, 40)));
                return lbl;
            }
        });
        header.setReorderingAllowed(false);
        header.setResizingAllowed(true);

        // Anchos preferidos de columnas
        int[] widths = { 65, 100, 160, 140, 110, 110, 120, 130, 95 };
        for (int i = 0; i < widths.length && i < tabla.getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        // Renderizador base centrado
        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDE_TABLA),
                        BorderFactory.createEmptyBorder(0, 6, 0, 6)));
                return this;
            }
        };
        cellRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int c = 0; c < tabla.getColumnCount(); c++) {
            tabla.getColumnModel().getColumn(c).setCellRenderer(cellRenderer);
        }

        // Estilo especial columna # ID
        tabla.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                setHorizontalAlignment(SwingConstants.CENTER);
                setFont(getFont().deriveFont(Font.BOLD));
                setForeground(sel ? AZUL_OSCURO : AZUL_MED);
                if (!sel)
                    setBackground(row % 2 == 0 ? FILA_PAR : FILA_IMPAR);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDE_TABLA),
                        BorderFactory.createEmptyBorder(0, 4, 0, 4)));
                return this;
            }
        });

        // Renderizador especial para la columna ESTADO (Insignias / Badges)
        tabla.getColumnModel().getColumn(8).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean foc, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));

                String estadoStr = String.valueOf(val).toUpperCase();
                if (estadoStr.contains("PENDIENTE")) {
                    lbl.setForeground(new Color(216, 67, 21)); // Naranja intenso
                    lbl.setText("⏳ PENDIENTE");
                } else if (estadoStr.contains("APLICADO") || estadoStr.contains("UTILIZADO")) {
                    lbl.setForeground(new Color(46, 125, 50)); // Verde
                    lbl.setText("✓ APLICADO");
                } else {
                    lbl.setForeground(TEXTO_TABLA);
                }

                if (!sel) {
                    lbl.setBackground(row % 2 == 0 ? FILA_PAR : FILA_IMPAR);
                }
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDE_TABLA),
                        BorderFactory.createEmptyBorder(0, 4, 0, 4)));
                return lbl;
            }
        });

        // Doble clic para ver comprobante
        if (!datos.isEmpty()) {
            tabla.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2 && tabla.getSelectedRow() >= 0) {
                        mostrarComprobanteSeleccionado();
                    }
                }
            });
        }

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(FILA_PAR);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel panelTabla = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 230));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
            }
        };
        panelTabla.setOpaque(false);
        panelTabla.setBorder(BorderFactory.createLineBorder(BORDE_TABLA, 1, true));
        panelTabla.add(scroll);

        JPanel panelContenido = new JPanel(new BorderLayout());
        panelContenido.setOpaque(false);
        panelContenido.setBorder(BorderFactory.createEmptyBorder(8, 14, 14, 14));
        panelContenido.add(panelTabla, BorderLayout.CENTER);
        tarjeta.add(panelContenido, BorderLayout.CENTER);

        // ── Footer ────────────────────────────────────────────────────────────
        lblCount = new JLabel("  Total de reembolsos: 0");
        lblCount.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblCount.setForeground(new Color(80, 95, 120));

        JPanel panelFooter = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 4));
        panelFooter.setOpaque(false);
        panelFooter.add(lblCount);

        if (!datos.isEmpty()) {
            JButton btnComprobante = crearBtnComprobante("🎫  Ver Comprobante del reembolso seleccionado");
            btnComprobante.addActionListener(e -> mostrarComprobanteSeleccionado());
            panelFooter.add(Box.createHorizontalStrut(16));
            panelFooter.add(btnComprobante);
        }

        tarjeta.add(panelFooter, BorderLayout.SOUTH);

        // Carga inicial: último mes por defecto con filtros combinados
        aplicarFiltros();

        setContentPane(panelRaiz);
    }

    // ── Lógica de filtrado
    // ────────────────────────────────────────────────────────────

    /** Convierte la opción del combo a número de meses. -1 = Todos. */
    private int mesesDesdeOpcion(String opcion) {
        if (opcion == null)
            return 1;
        switch (opcion) {
            case "Último mes":
                return 1;
            case "Últimos 3 meses":
                return 3;
            case "Últimos 6 meses":
                return 6;
            default:
                return -1;
        }
    }

    /**
     * Recarga la tabla aplicando los filtros de DNI y período combinados.
     * El DNI del titular está en el índice 1.
     * La fecha de solicitud está en el índice 7, formato dd/MM/yyyy.
     */
    private void aplicarFiltros() {
        if (modeloTabla == null)
            return;
        modeloTabla.setRowCount(0);

        LocalDate hoy = LocalDate.now();
        LocalDate limite = (filtroMesesActual > 0) ? hoy.minusMonths(filtroMesesActual) : null;
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        String dniBuscado = (filtroDniActual == null) ? ""
                : filtroDniActual.replace(".", "").replace(" ", "").trim().toLowerCase();

        List<Object[]> filtrados = new ArrayList<>();
        for (Object[] fila : datos) {
            // Filtro directo por DNI (columna índice 1: DNI TITULAR)
            if (!dniBuscado.isEmpty()) {
                String dniFila = (fila.length > 1 && fila[1] != null) ? fila[1].toString() : "";
                String dniNorm = dniFila.replace(".", "").replace(" ", "").trim().toLowerCase();
                if (!dniNorm.contains(dniBuscado)) {
                    continue;
                }
            }

            // Filtro por período
            if (limite != null) {
                // Índice 7 = fecha_solicitud, puede tener hora adjunta (dd/MM/yyyy HH:mm:ss)
                String fechaStr = (fila.length > 7 && fila[7] != null) ? fila[7].toString() : "";
                if (fechaStr.length() >= 10)
                    fechaStr = fechaStr.substring(0, 10);
                if (fechaStr.isEmpty())
                    continue;
                try {
                    LocalDate fechaSol = LocalDate.parse(fechaStr, fmt);
                    if (fechaSol.isBefore(limite))
                        continue;
                } catch (DateTimeParseException ex) {
                    // Si no parsea, permitir
                }
            }

            filtrados.add(fila);
        }

        int pendientes = 0, aplicados = 0;
        if (filtrados.isEmpty()) {
            modeloTabla.addRow(new Object[] { "—", "—", "Sin reembolsos registrados", "—", "—", "—", "—", "—", "—" });
        } else {
            for (Object[] f : filtrados) {
                modeloTabla.addRow(f);
                if (f.length > 8) {
                    String st = String.valueOf(f[8]).toUpperCase();
                    if (st.contains("PENDIENTE"))
                        pendientes++;
                    else
                        aplicados++;
                }
            }
        }
        if (lblCount != null) {
            lblCount.setText(String.format("  Total de reembolsos: %d | Pendientes: %d | Aplicados: %d",
                    filtrados.size(), pendientes, aplicados));
        }
    }

    // ── Abrir TicketRembolso ──────────────────────────────────────────────────
    private void mostrarComprobanteSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            DialogoUtil.info(this, "Por favor selecioná un reembolso de la lista para ver su comprobante.",
                    "Sin selección");
            return;
        }
        if (modeloTabla.getRowCount() == 0)
            return;

        // Leer datos directamente del modelo (que refleja el filtro activo)
        // Columnas: [0]=#id, [1]=dni, [2]=titular, [3]=espacio, [4]=horario,
        // [5]=fechaAlquiler, [6]=metodoPago, [7]=fechaSolicitud, [8]=estado
        String dniTitular = String.valueOf(modeloTabla.getValueAt(fila, 1));
        String espacio = String.valueOf(modeloTabla.getValueAt(fila, 3));
        String horario = String.valueOf(modeloTabla.getValueAt(fila, 4));
        String fechaAlquiler = String.valueOf(modeloTabla.getValueAt(fila, 5));
        String metodoPago = String.valueOf(modeloTabla.getValueAt(fila, 6));

        if ("—".equals(espacio)
                || "Sin reembolsos registrados".equals(String.valueOf(modeloTabla.getValueAt(fila, 2)))) {
            return;
        }

        TicketRembolso ticket = new TicketRembolso(this, espacio, horario, fechaAlquiler, metodoPago, dniTitular);
        ticket.setVisible(true);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Helpers UI
    // ──────────────────────────────────────────────────────────────────────────

    private Image cargarImagen(String ruta) {
        try {
            return new ImageIcon(getClass().getResource(ruta)).getImage();
        } catch (Exception e) {
            System.err.println("No se pudo cargar la imagen: " + ruta);
            return null;
        }
    }

    private JButton crearBtnControl(String texto, int x, int y) {
        boolean esMin = texto != null && (texto.contains("—") || texto.contains("-") || texto.contains("–"));
        return esMin ? BotonVentana.crearMinimizar(x, y) : BotonVentana.crearCerrar(x, y);
    }

    private JButton crearBtnComprobante(String texto) {
        JButton btn = new JButton(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = new Color(13, 71, 161);
                g2.setColor(getModel().isRollover() ? base.brighter() : base);
                if (getModel().isPressed())
                    g2.setColor(base.darker());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(360, 30));
        return btn;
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
        DatabaseManager.inicializar();
        SwingUtilities.invokeLater(() -> new Interfaz_HistorialReembolsos().setVisible(true));
    }
}
