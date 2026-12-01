package Interfaces;

import Run.DatabaseManager;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Interfaz de Padrón de Clientes / Socios (vista del Administrador).
 * Incluye filtro por período de tiempo con ícono de lupa + JComboBox.
 * Por defecto muestra registros del último mes para evitar saturación.
 */
public class Interfaz_PadronClientes extends JFrame {

    private static final Color COLOR_PRIMARIO = new Color(114, 16, 16);
    private static final Color AZUL_OSCURO = new Color(10, 31, 66);
    private static final Color AZUL_MED = new Color(13, 71, 161);
    private static final Color FILA_PAR = new Color(255, 255, 255);
    private static final Color FILA_IMPAR = new Color(242, 246, 252);
    private static final Color TEXTO_TABLA = new Color(30, 40, 70);
    private static final Color BORDE_TABLA = new Color(210, 220, 240);

    private JFrame ventanaPadre;
    private String tipoCuenta;

    /** Todos los datos cargados desde la BD (sin filtrar). */
    private List<Object[]> todosDatos;

    /** Modelo mutable de la tabla — se reemplaza al filtrar. */
    private DefaultTableModel modeloTabla;

    /** Etiqueta de pie con el contador de registros visible. */
    private JLabel lblCount;

    /** ¿Es vista de Clientes (true) o de Socios (false)? */
    private boolean esCliente;
    private int filtroMesesActual = 1;
    private String filtroDniActual = "";

    public Interfaz_PadronClientes() {
        this("Cliente", null);
    }

    public Interfaz_PadronClientes(JFrame parent) {
        this("Cliente", parent);
    }

    public Interfaz_PadronClientes(String tipoCuenta, JFrame parent) {
        this.tipoCuenta = tipoCuenta;
        this.ventanaPadre = parent;
        this.esCliente = "Cliente".equalsIgnoreCase(tipoCuenta);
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
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                            RenderingHints.VALUE_RENDER_QUALITY);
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

        // ── Botones de control ───────────────────────────────────────────────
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

        // ── Tarjeta central ──────────────────────────────────────────────────
        int cardX = 18, cardY = 110, cardW = 1149, cardH = 530;
        JPanel tarjeta = new JPanel(new BorderLayout(0, 0));
        tarjeta.setBounds(cardX, cardY, cardW, cardH);
        tarjeta.setOpaque(false);
        panelRaiz.add(tarjeta);

        // ── Cabecera con título + filtro ─────────────────────────────────────
        JPanel panelCabecera = new JPanel(null);
        panelCabecera.setOpaque(false);
        panelCabecera.setPreferredSize(new Dimension(cardW, 80));

        String tituloText = esCliente ? "PADRÓN DE CLIENTES" : "PADRÓN DE SOCIOS";
        JLabel lblTitulo = new JLabel(tituloText);
        lblTitulo.setFont(new Font("Arial", Font.BOLD, 28));
        lblTitulo.setForeground(AZUL_OSCURO);
        lblTitulo.setBounds(146, 14, 400, 56);
        panelCabecera.add(lblTitulo);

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

        // ── Columnas de tabla ────────────────────────────────────────────────
        String[] columnas = esCliente
                ? new String[] { "DNI (ID)", "NOMBRE", "APELLIDO", "¿ES ESTUDIANTE?" }
                : new String[] { "DNI (ID)", "NOMBRE", "APELLIDO", "¿ES ESTUDIANTE?", "PAGO ACTIVO",
                        "ÚLT. FECHA DE PAGO", "FECHA REGISTRO" };

        // ── Cargar TODOS los datos desde la BD ───────────────────────────────
        todosDatos = DatabaseManager.getAllCuentasPorTipo(this.tipoCuenta);

        // ── Modelo de tabla (no editable) ────────────────────────────────────
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        JTable tabla = new JTable(modeloTabla) {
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
        tabla.setFillsViewportHeight(true);
        tabla.setBackground(FILA_PAR);

        // ── Encabezado de tabla ──────────────────────────────────────────────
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
                lbl.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(255, 255, 255, 40)));
                return lbl;
            }
        });
        header.setReorderingAllowed(false);
        header.setResizingAllowed(true);

        // ── Anchos de columna ────────────────────────────────────────────────
        int[] widths = esCliente
                ? new int[] { 220, 300, 300, 260 }
                : new int[] { 130, 175, 175, 130, 130, 165, 155 };
        for (int i = 0; i < widths.length && i < tabla.getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        // ── Renderer general de celdas ───────────────────────────────────────
        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDE_TABLA),
                        BorderFactory.createEmptyBorder(0, 8, 0, 8)));
                return this;
            }
        };
        cellRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int c = 0; c < tabla.getColumnCount(); c++) {
            tabla.getColumnModel().getColumn(c).setCellRenderer(cellRenderer);
        }

        // ── Renderer especial columna DNI ────────────────────────────────────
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

        // ── Pastillas / Badges para ¿ES ESTUDIANTE? y PAGO ACTIVO ───────────
        tabla.getColumnModel().getColumn(3).setCellRenderer(new BadgeRenderer());
        if (!esCliente && tabla.getColumnCount() > 4) {
            tabla.getColumnModel().getColumn(4).setCellRenderer(new BadgeRenderer());
        }

        // ── ScrollPane ───────────────────────────────────────────────────────
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(FILA_PAR);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);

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

        // ── Footer con contador ──────────────────────────────────────────────
        lblCount = new JLabel("  Total de registros: 0");
        lblCount.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblCount.setForeground(new Color(100, 110, 140));
        JPanel panelFooter = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 4));
        panelFooter.setOpaque(false);
        panelFooter.add(lblCount);
        tarjeta.add(panelFooter, BorderLayout.SOUTH);

        // ── Carga inicial con filtros por defecto ─────────────────────────────
        aplicarFiltros();

        setContentPane(panelRaiz);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Lógica de filtrado
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Convierte la opción del combo a número de meses. -1 = Todos.
     */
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
     * Recarga la tabla aplicando el filtro de período.
     * <p>
     * Para <b>Socios</b>: filtra por la columna ÚLT. FECHA DE PAGO.
     * </p>
     * <p>
     * Para <b>Clientes</b>: siempre muestra todos (no tienen fecha relevante).
     * </p>
     */
    /**
     * Recarga la tabla aplicando los filtros de DNI y período combinados.
     */
    private void aplicarFiltros() {
        if (modeloTabla == null)
            return;
        modeloTabla.setRowCount(0);

        LocalDate hoy = LocalDate.now();
        LocalDate limite = (filtroMesesActual > 0) ? hoy.minusMonths(filtroMesesActual) : null;

        String dniBuscado = (filtroDniActual == null) ? ""
                : filtroDniActual.replace(".", "").replace(" ", "").trim().toLowerCase();

        List<Object[]> filtrados = new ArrayList<>();

        for (Object[] fila : todosDatos) {
            // Filtro directo por DNI
            if (!dniBuscado.isEmpty()) {
                String dniFila = (fila.length > 0 && fila[0] != null) ? fila[0].toString() : "";
                String dniNorm = dniFila.replace(".", "").replace(" ", "").trim().toLowerCase();
                if (!dniNorm.contains(dniBuscado)) {
                    continue;
                }
            }

            // Filtro por período (para Socios)
            if (!esCliente && limite != null) {
                String fechaStr = (fila.length > 6 && fila[6] != null) ? fila[6].toString()
                        : (fila.length > 5 && fila[5] != null ? fila[5].toString() : "");
                if ("Sin registrar".equalsIgnoreCase(fechaStr) || "Sin registros".equalsIgnoreCase(fechaStr)
                        || fechaStr.isEmpty()) {
                    continue;
                }
                try {
                    LocalDate fechaPago = LocalDate.parse(fechaStr);
                    if (fechaPago.isBefore(limite)) {
                        continue;
                    }
                } catch (DateTimeParseException ex) {
                    // Si no parsea, permitir
                }
            }

            filtrados.add(fila);
        }

        if (filtrados.isEmpty()) {
            int cols = esCliente ? 4 : 7;
            Object[] sinReg = new Object[cols];
            sinReg[0] = "—";
            sinReg[1] = "Sin registros";
            for (int k = 2; k < cols; k++)
                sinReg[k] = "—";
            modeloTabla.addRow(sinReg);
            if (lblCount != null)
                lblCount.setText("  Total de registros: 0");
        } else {
            for (Object[] f : filtrados) {
                if (esCliente) {
                    modeloTabla.addRow(new Object[] { f[0], f[1], f[2], f[3] });
                } else {
                    modeloTabla
                            .addRow(new Object[] { f[0], f[1], f[2], f[3], f[4], f[5], (f.length > 6 ? f[6] : "—") });
                }
            }
            if (lblCount != null)
                lblCount.setText("  Total de registros: " + filtrados.size());
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Helpers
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
        SwingUtilities.invokeLater(() -> new Interfaz_PadronClientes("Socio", null).setVisible(true));
    }
}
