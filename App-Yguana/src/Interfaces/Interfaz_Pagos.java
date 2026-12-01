package Interfaces;

import Run.DatabaseManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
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
 * Interfaz de Verificación de Pagos en Efectivo (vista del Administrador).
 * Muestra exclusivamente las personas que seleccionaron método de pago
 * "Efectivo"
 * al renovar el carnet (cuota de socio) o alquilar un espacio.
 * 
 * Flujo:
 * - El registro inicia en estado "Pendiente".
 * - Al hacer doble clic sobre un registro pendiente, el Administrador confirma
 * el pago.
 * - El estado pasa a "Aprobado", activando la membresía/cuota o confirmando el
 * alquiler.
 */
public class Interfaz_Pagos extends JFrame {

    private static final Color COLOR_PRIMARIO = new Color(114, 16, 16);
    private static final Color AZUL_OSCURO = new Color(10, 31, 66);
    private static final Color FILA_PAR = new Color(255, 255, 255);
    private static final Color FILA_IMPAR = new Color(242, 246, 252);
    private static final Color TEXTO_TABLA = new Color(30, 40, 70);
    private static final Color VERDE_ACTIVO = new Color(22, 163, 74);
    private static final Color ORO_PENDIENTE = new Color(217, 119, 6);
    private static final Color ROJO_RECHAZADO = new Color(220, 38, 38);
    private static final Color GRIS_CANCELADO = new Color(100, 116, 139);

    private final JFrame ventanaPadre;
    private List<Object[]> datosPagos;
    private DefaultTableModel modelo;
    private JTable tabla;
    private JLabel lblCount;

    // Estado de filtros
    private int filtroMesesActual = -1; // -1 = Todos
    private String filtroDniActual = "";
    private String filtroConceptoActual = ""; // "" = Todos, "Renovación de Carnet", "Alquiler de Espacio"
    private String filtroEstadoActual = ""; // "" = Todos, "Pendiente", "Aprobado"

    public Interfaz_Pagos() {
        this(null);
    }

    public Interfaz_Pagos(JFrame parent) {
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
                    GradientPaint gp = new GradientPaint(0, 0, new Color(230, 235, 248),
                            getWidth(), getHeight(), new Color(200, 210, 235));
                    ((Graphics2D) g).setPaint(gp);
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };
        panelRaiz.setBorder(BorderFactory.createLineBorder(COLOR_PRIMARIO, 2));

        // Botones control (–) y (X)
        JButton btnMin = crearBtnControl("—", 1105, 10);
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

        // Tarjeta central
        int cardX = 18, cardY = 115, cardW = 1149, cardH = 545;
        JPanel tarjeta = new JPanel(new BorderLayout(0, 0));
        tarjeta.setBounds(cardX, cardY, cardW, cardH);
        tarjeta.setOpaque(false);
        panelRaiz.add(tarjeta);

        // ── Cabecera ────────────────────────────────────────────────────────
        JPanel panelCabecera = new JPanel(null);
        panelCabecera.setOpaque(false);
        panelCabecera.setPreferredSize(new Dimension(cardW, 90));

        JLabel lblTitulo = new JLabel("VERIFICACIÓN DE PAGOS");
        lblTitulo.setFont(new Font("Arial", Font.BOLD, 28));
        lblTitulo.setForeground(AZUL_OSCURO);
        lblTitulo.setBounds(146, 5, 450, 35);
        panelCabecera.add(lblTitulo);

        JLabel lblSub = new JLabel(
                "Pagos pendientes (Efectivo y Transferencia). Doble clic sobre un registro para confirmar el pago.");
        lblSub.setFont(new Font("Segoe UI", Font.ITALIC, 13));
        lblSub.setForeground(new Color(90, 100, 120));
        lblSub.setBounds(146, 43, 440, 20);
        panelCabecera.add(lblSub);

        // ── Fila 1: Filtro Concepto (arriba) ─────────────────────────────────
        JLabel lblIconoConcepto = new JLabel("🏷️");
        lblIconoConcepto.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
        lblIconoConcepto.setForeground(AZUL_OSCURO);
        lblIconoConcepto.setBounds(585, 7, 26, 32);
        panelCabecera.add(lblIconoConcepto);

        JLabel lblConcepto = new JLabel("Concepto:");
        lblConcepto.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblConcepto.setForeground(AZUL_OSCURO);
        lblConcepto.setBounds(614, 9, 68, 28);
        panelCabecera.add(lblConcepto);

        String[] opcionesConcepto = { "Todos los conceptos", "Renovación de Carnet", "Alquiler de Espacio" };
        JComboBox<String> cbFiltroConcepto = new JComboBox<>(opcionesConcepto);
        cbFiltroConcepto.setBounds(685, 7, 180, 32);
        estilizarCombo(cbFiltroConcepto);
        panelCabecera.add(cbFiltroConcepto);
        cbFiltroConcepto.addActionListener(e -> {
            String sel = (String) cbFiltroConcepto.getSelectedItem();
            filtroConceptoActual = (sel == null || sel.startsWith("Todos")) ? "" : sel;
            aplicarFiltros();
        });

        // Filtro Estado (al lado derecho de Concepto)
        JLabel lblIconoEstado = new JLabel("🔄");
        lblIconoEstado.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
        lblIconoEstado.setForeground(AZUL_OSCURO);
        lblIconoEstado.setBounds(875, 7, 26, 32);
        panelCabecera.add(lblIconoEstado);

        JLabel lblEstado = new JLabel("Estado:");
        lblEstado.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblEstado.setForeground(AZUL_OSCURO);
        lblEstado.setBounds(904, 9, 55, 28);
        panelCabecera.add(lblEstado);

        String[] opcionesEstado = { "Todos", "Pendiente", "Aprobado", "Cancelado", "Rechazado" };
        JComboBox<String> cbFiltroEstado = new JComboBox<>(opcionesEstado);
        cbFiltroEstado.setBounds(962, 7, 135, 32);
        estilizarCombo(cbFiltroEstado);
        panelCabecera.add(cbFiltroEstado);
        cbFiltroEstado.addActionListener(e -> {
            String sel = (String) cbFiltroEstado.getSelectedItem();
            filtroEstadoActual = (sel == null || sel.equals("Todos")) ? "" : sel;
            aplicarFiltros();
        });

        // ── Fila 2: Filtro DNI (abajo) y Período ────────────────────────────
        JLabel lblIconoDni = new JLabel("🪪");
        lblIconoDni.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        lblIconoDni.setForeground(AZUL_OSCURO);
        lblIconoDni.setBounds(585, 44, 26, 32);
        panelCabecera.add(lblIconoDni);

        JLabel lblDni = new JLabel("DNI:");
        lblDni.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblDni.setForeground(AZUL_OSCURO);
        lblDni.setBounds(614, 46, 50, 28);
        panelCabecera.add(lblDni);

        JTextField txtBuscarDni = new JTextField();
        txtBuscarDni.setBounds(685, 44, 180, 32);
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

        JLabel lblLupa = new JLabel("📅");
        lblLupa.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        lblLupa.setForeground(AZUL_OSCURO);
        lblLupa.setBounds(875, 44, 26, 32);
        panelCabecera.add(lblLupa);

        JLabel lblPeriodo = new JLabel("Período:");
        lblPeriodo.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblPeriodo.setForeground(AZUL_OSCURO);
        lblPeriodo.setBounds(904, 46, 56, 28);
        panelCabecera.add(lblPeriodo);

        String[] opcionesPeriodo = { "Todos", "Último mes", "Últimos 3 meses", "Últimos 6 meses" };
        JComboBox<String> cbFiltroPeriodo = new JComboBox<>(opcionesPeriodo);
        cbFiltroPeriodo.setBounds(962, 44, 135, 32);
        estilizarCombo(cbFiltroPeriodo);
        panelCabecera.add(cbFiltroPeriodo);
        cbFiltroPeriodo.addActionListener(e -> {
            filtroMesesActual = mesesDesdeOpcion((String) cbFiltroPeriodo.getSelectedItem());
            aplicarFiltros();
        });

        tarjeta.add(panelCabecera, BorderLayout.NORTH);

        // ── Datos desde BD: Pagos en efectivo y transferencia ─────────────
        DatabaseManager.procesarPagosVencidos();
        datosPagos = DatabaseManager.getPagosEfectivo();
        String[] columnas = {
                "# ID", "DNI", "NOMBRE Y APELLIDO", "TIPO",
                "CONCEPTO", "DETALLE", "MONTO", "MÉTODO DE PAGO", "FECHA SOLICITUD", "ESTADO"
        };

        modelo = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        tabla = new JTable(modelo) {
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
        tabla.setCursor(new Cursor(Cursor.HAND_CURSOR));
        tabla.setFillsViewportHeight(true);
        tabla.setBackground(FILA_PAR);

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
                lbl.setFont(new Font("Arial", Font.BOLD, 12));
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 1, new Color(40, 70, 120)));
                return lbl;
            }
        });

        // Centrado general
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < tabla.getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        // Pastilla / Badge visual para la columna ESTADO (columna 9)
        tabla.getColumnModel().getColumn(9).setCellRenderer(new BadgeRenderer());

        // Anchos de columnas equilibrados
        tabla.getColumnModel().getColumn(0).setPreferredWidth(50); // ID
        tabla.getColumnModel().getColumn(1).setPreferredWidth(85); // DNI
        tabla.getColumnModel().getColumn(2).setPreferredWidth(140); // Nombre
        tabla.getColumnModel().getColumn(3).setPreferredWidth(65); // Tipo
        tabla.getColumnModel().getColumn(4).setPreferredWidth(130); // Concepto
        tabla.getColumnModel().getColumn(5).setPreferredWidth(185); // Detalle
        tabla.getColumnModel().getColumn(6).setPreferredWidth(80); // Monto
        tabla.getColumnModel().getColumn(7).setPreferredWidth(120); // Método de pago
        tabla.getColumnModel().getColumn(8).setPreferredWidth(130); // Fecha
        tabla.getColumnModel().getColumn(9).setPreferredWidth(110); // Estado (Badge)

        // Doble clic sobre un registro para confirmar/verificar el pago
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = tabla.getSelectedRow();
                    if (row >= 0 && row < modelo.getRowCount()) {
                        Object idVal = modelo.getValueAt(row, 0);
                        if (idVal instanceof Integer || (idVal != null && !"—".equals(idVal.toString()))) {
                            int idPago = Integer.parseInt(idVal.toString());
                            Object[] regSel = null;
                            for (Object[] d : datosPagos) {
                                if (d != null && d.length > 0 && d[0] != null
                                        && d[0].toString().equals(String.valueOf(idPago))) {
                                    regSel = d;
                                    break;
                                }
                            }
                            if (regSel != null) {
                                abrirConfirmacionPago(regSel);
                            }
                        }
                    }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(true);
        scroll.getViewport().setBackground(FILA_PAR);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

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
        panelTabla.setBorder(BorderFactory.createLineBorder(new Color(210, 220, 240), 1, true));
        panelTabla.add(scroll);

        JPanel panelContenido = new JPanel(new BorderLayout());
        panelContenido.setOpaque(false);
        panelContenido.setBorder(new EmptyBorder(8, 14, 14, 14));
        panelContenido.add(panelTabla, BorderLayout.CENTER);
        tarjeta.add(panelContenido, BorderLayout.CENTER);

        // Footer contador
        lblCount = new JLabel("  Total de pagos registrados: 0");
        lblCount.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblCount.setForeground(new Color(100, 110, 140));
        JPanel panelFooter = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 4));
        panelFooter.setOpaque(false);
        panelFooter.add(lblCount);
        tarjeta.add(panelFooter, BorderLayout.SOUTH);

        // Carga inicial
        aplicarFiltros();

        setContentPane(panelRaiz);
    }

    // ── Lógica de filtrado ───────────────────────────────────────────────────

    private int mesesDesdeOpcion(String opcion) {
        if (opcion == null)
            return -1;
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
     * Recarga la tabla aplicando los filtros combinados de Concepto, Estado, DNI y
     * Período.
     * Estructura de cada elemento en datosPagos:
     * [0: id, 1: dni, 2: nombre, 3: apellido, 4: tipo_usuario, 5: concepto,
     * 6: detalle, 7: monto, 8: metodo_pago, 9: fecha, 10: estado, 11:
     * id_referencia]
     */
    private void aplicarFiltros() {
        if (modelo == null)
            return;
        modelo.setRowCount(0);

        LocalDate hoy = LocalDate.now();
        LocalDate limite = (filtroMesesActual > 0) ? hoy.minusMonths(filtroMesesActual) : null;
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        String dniBuscado = (filtroDniActual == null) ? ""
                : filtroDniActual.replace(".", "").replace(" ", "").trim().toLowerCase();

        List<Object[]> filtrados = new ArrayList<>();
        for (Object[] d : datosPagos) {
            // Filtro por concepto
            if (!filtroConceptoActual.isEmpty()) {
                String c = (d.length > 5 && d[5] != null) ? d[5].toString() : "";
                if (!c.equalsIgnoreCase(filtroConceptoActual))
                    continue;
            }

            // Filtro por estado
            if (!filtroEstadoActual.isEmpty()) {
                String est = (d.length > 10 && d[10] != null) ? d[10].toString() : "";
                if (!est.equalsIgnoreCase(filtroEstadoActual))
                    continue;
            }

            // Filtro por DNI
            if (!dniBuscado.isEmpty()) {
                String dniFila = (d.length > 1 && d[1] != null) ? d[1].toString() : "";
                String dniNorm = dniFila.replace(".", "").replace(" ", "").trim().toLowerCase();
                if (!dniNorm.contains(dniBuscado))
                    continue;
            }

            // Filtro por período (fecha en índice 9: dd/MM/yyyy HH:mm:ss)
            if (limite != null) {
                String fechaStr = (d.length > 9 && d[9] != null) ? d[9].toString() : "";
                if (fechaStr.length() >= 10)
                    fechaStr = fechaStr.substring(0, 10);
                if (fechaStr.isEmpty())
                    continue;
                try {
                    LocalDate f = LocalDate.parse(fechaStr, fmt);
                    if (f.isBefore(limite))
                        continue;
                } catch (DateTimeParseException ex) {
                    // Permitir si no parsea
                }
            }

            filtrados.add(d);
        }

        if (filtrados.isEmpty()) {
            modelo.addRow(new Object[] { "—", "—", "Sin pagos registrados", "—", "—", "—", "—", "—", "—", "—" });
        } else {
            for (Object[] d : filtrados) {
                int monto = (d.length > 7 && d[7] != null) ? Integer.parseInt(d[7].toString()) : 0;
                String montoFmt = "$" + String.format("%,d", monto).replace(",", ".");
                String metodo = (d.length > 8 && d[8] != null) ? d[8].toString() : "Efectivo";
                boolean tieneComp = (d.length > 12 && d[12] instanceof Boolean) ? (Boolean) d[12] : false;
                String metodoMostrar = metodo + (tieneComp ? " 📄" : "");

                modelo.addRow(new Object[] {
                        d[0], // # ID
                        d[1], // DNI
                        d[2] + " " + d[3], // Nombre y Apellido
                        d[4], // Tipo usuario
                        d[5], // Concepto
                        d[6], // Detalle
                        montoFmt, // Monto
                        metodoMostrar, // Método de Pago
                        d[9], // Fecha solicitud
                        d[10] // Estado (Pendiente / Aprobado / Cancelado / Rechazado)
                });
            }
        }

        if (lblCount != null) {
            lblCount.setText("  Total de pagos registrados: " + filtrados.size());
        }
    }

    /**
     * Abre el modal estilizado para confirmar/aprobar un pago en efectivo.
     * Si el pago ya fue aprobado, muestra el detalle en modo informativo.
     */
    private void abrirConfirmacionPago(Object[] reg) {
        final int idPago = Integer.parseInt(reg[0].toString());
        final String dni = String.valueOf(reg[1]);
        final String nombreCompleto = reg[2] + " " + reg[3];
        final String tipoUsuario = String.valueOf(reg[4]);
        final String concepto = String.valueOf(reg[5]);
        final String detalle = String.valueOf(reg[6]);
        final int monto = Integer.parseInt(reg[7].toString());
        final String montoStr = "$" + String.format("%,d", monto).replace(",", ".");
        final String metodoPago = (reg[8] != null) ? String.valueOf(reg[8]) : "Efectivo";
        final String fecha = String.valueOf(reg[9]);
        final String estado = String.valueOf(reg[10]);
        final boolean esPendiente = "Pendiente".equalsIgnoreCase(estado);
        final boolean esRechazado = "Rechazado".equalsIgnoreCase(estado);
        final boolean esCancelado = "Cancelado".equalsIgnoreCase(estado);
        final boolean tieneComprobante = (reg.length > 12 && reg[12] instanceof Boolean)
                ? (Boolean) reg[12]
                : DatabaseManager.tieneComprobantePago(idPago);
        final String nombreComprobante = (reg.length > 13 && reg[13] != null)
                ? reg[13].toString()
                : DatabaseManager.obtenerNombreComprobante(idPago);

        Color colorEstado = esPendiente ? ORO_PENDIENTE
                : (esCancelado ? GRIS_CANCELADO : (esRechazado ? ROJO_RECHAZADO : VERDE_ACTIVO));

        JDialog dialog = new JDialog(this, "Verificación de Pago", true);
        dialog.setUndecorated(true);
        int dialogH = (tieneComprobante || metodoPago.toLowerCase().contains("transferencia")) ? 610 : 545;
        dialog.setSize(620, dialogH);
        dialog.setLocationRelativeTo(this);

        JPanel panelModal = new JPanel(new BorderLayout(14, 14)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(255, 255, 255),
                        0, getHeight(), new Color(244, 247, 253));
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.setColor(colorEstado);
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 20, 20);
                g2.dispose();
            }
        };
        panelModal.setBorder(new EmptyBorder(18, 22, 18, 22));

        // Cabecera del modal
        JPanel headerPanel = new JPanel(new BorderLayout(10, 0));
        headerPanel.setOpaque(false);

        String tituloModal = esPendiente ? "VERIFICAR SOLICITUD DE PAGO"
                : (esCancelado ? "SOLICITUD CANCELADA (AVISO EXTERNO)"
                        : (esRechazado ? "SOLICITUD RECHAZADA (VENCIDA)" : "DETALLE DE PAGO APROBADO"));

        JPanel headerLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        headerLeft.setOpaque(false);

        JLabel lblHeaderTitle = new JLabel(tituloModal);
        lblHeaderTitle.setFont(new Font("Arial Black", Font.BOLD, 13));
        lblHeaderTitle.setForeground(colorEstado);
        headerLeft.add(lblHeaderTitle);

        String textoBadge = esPendiente ? "⏳ PENDIENTE"
                : (esCancelado ? "⚪ CANCELADO" : (esRechazado ? "❌ RECHAZADO" : "✅ APROBADO"));
        JLabel lblEstadoBadge = new JLabel(textoBadge);
        lblEstadoBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblEstadoBadge.setForeground(colorEstado);
        headerLeft.add(lblEstadoBadge);
        headerPanel.add(headerLeft, BorderLayout.WEST);

        JButton btnCerrarHeader = BotonVentana.crearCerrar();
        btnCerrarHeader.addActionListener(e -> dialog.dispose());
        headerPanel.add(btnCerrarHeader, BorderLayout.EAST);

        panelModal.add(headerPanel, BorderLayout.NORTH);

        // Panel de información central
        JPanel panelInfo = new JPanel(new GridLayout(6, 1, 6, 8));
        panelInfo.setOpaque(false);
        panelInfo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, new Color(220, 225, 235)),
                new EmptyBorder(10, 4, 10, 4)));

        panelInfo.add(crearFilaModal("Titular / Usuario:", nombreCompleto + " (" + tipoUsuario + ")"));
        panelInfo.add(crearFilaModal("DNI:", dni));
        panelInfo.add(crearFilaModal("Concepto:", concepto));
        panelInfo.add(crearFilaModal("Detalle / Turno:", detalle));
        panelInfo.add(crearFilaModal("Fecha de Solicitud:", fecha));
        panelInfo.add(crearFilaModal("Método de Pago:", metodoPago));

        // Panel Comprobante Adjunto (si existe o si es Transferencia)
        JPanel panelComprobante = null;
        if (tieneComprobante || metodoPago.toLowerCase().contains("transferencia")) {
            panelComprobante = new JPanel(new BorderLayout(10, 0)) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(240, 245, 255));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                    g2.setColor(new Color(180, 205, 245));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                    g2.dispose();
                }
            };
            panelComprobante.setOpaque(false);
            panelComprobante.setBorder(new EmptyBorder(6, 12, 6, 12));

            String nomTxt = (nombreComprobante != null && !nombreComprobante.isEmpty())
                    ? nombreComprobante
                    : "comprobante_adjunto.jpg";
            JLabel lblCompInfo = new JLabel(
                    "<html><b>Comprobante adjunto:</b> <font color='#2563eb'>" + nomTxt + "</font></html>");
            lblCompInfo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            lblCompInfo.setForeground(AZUL_OSCURO);
            panelComprobante.add(lblCompInfo, BorderLayout.CENTER);

            JButton btnVerComp = new JButton("📷 Ver Comprobante") {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (getModel().isPressed()) {
                        g2.setColor(AZUL_OSCURO.darker());
                    } else if (getModel().isRollover()) {
                        g2.setColor(new Color(25, 55, 110));
                    } else {
                        g2.setColor(AZUL_OSCURO);
                    }
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            btnVerComp.setFont(new Font("Segoe UI", Font.BOLD, 11));
            btnVerComp.setForeground(Color.WHITE);
            btnVerComp.setContentAreaFilled(false);
            btnVerComp.setBorderPainted(false);
            btnVerComp.setFocusPainted(false);
            btnVerComp.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnVerComp.setPreferredSize(new Dimension(150, 30));
            btnVerComp.addActionListener(e -> {
                byte[] bytes = DatabaseManager.obtenerComprobantePago(idPago);
                if (bytes != null && bytes.length > 0) {
                    DialogoVerComprobante.mostrar(dialog, bytes, nombreCompleto, dni, concepto, montoStr, fecha,
                            nomTxt);
                } else {
                    DialogoUtil.advertencia(dialog,
                            "No se encontró la imagen del comprobante en la base de datos.",
                            "Comprobante no disponible");
                }
            });
            panelComprobante.add(btnVerComp, BorderLayout.EAST);
        }

        // Tarjeta destacada con el Monto
        JPanel panelMonto = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(245, 248, 255));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(new Color(200, 215, 235));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
            }
        };
        panelMonto.setOpaque(false);
        panelMonto.setBorder(new EmptyBorder(8, 14, 8, 14));

        JLabel lblTxtMonto = new JLabel("TOTAL DEL PAGO (" + metodoPago.toUpperCase() + "):");
        lblTxtMonto.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTxtMonto.setForeground(new Color(70, 80, 100));
        panelMonto.add(lblTxtMonto, BorderLayout.WEST);

        JLabel lblValMonto = new JLabel(montoStr);
        lblValMonto.setFont(new Font("Arial Black", Font.BOLD, 20));
        lblValMonto.setForeground(COLOR_PRIMARIO);
        panelMonto.add(lblValMonto, BorderLayout.EAST);

        JPanel panelCentro = new JPanel(new BorderLayout(8, 8));
        panelCentro.setOpaque(false);
        panelCentro.add(panelInfo, BorderLayout.CENTER);

        JPanel panelCentroSur = new JPanel(new BorderLayout(0, 8));
        panelCentroSur.setOpaque(false);
        if (panelComprobante != null) {
            panelCentroSur.add(panelComprobante, BorderLayout.NORTH);
        }
        panelCentroSur.add(panelMonto, BorderLayout.SOUTH);
        panelCentro.add(panelCentroSur, BorderLayout.SOUTH);

        panelModal.add(panelCentro, BorderLayout.CENTER);

        // Barra de botones inferiores
        JPanel panelBottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        panelBottom.setOpaque(false);

        JButton btnCerrar = new JButton("Cerrar");
        btnCerrar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCerrar.setForeground(new Color(60, 70, 90));
        btnCerrar.setBackground(new Color(230, 235, 245));
        btnCerrar.setFocusPainted(false);
        btnCerrar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCerrar.setPreferredSize(new Dimension(95, 38));
        btnCerrar.addActionListener(e -> dialog.dispose());
        panelBottom.add(btnCerrar);

        if (esPendiente) {
            // Botón ELIMINAR TURNO (AVISO EXTERNO)
            JButton btnEliminar = new JButton("🗑️ ELIMINAR TURNO (AVISO)") {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (getModel().isPressed()) {
                        g2.setColor(ROJO_RECHAZADO.darker());
                    } else if (getModel().isRollover()) {
                        g2.setColor(new Color(239, 68, 68));
                    } else {
                        g2.setColor(ROJO_RECHAZADO);
                    }
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            btnEliminar.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnEliminar.setForeground(Color.WHITE);
            btnEliminar.setOpaque(false);
            btnEliminar.setContentAreaFilled(false);
            btnEliminar.setBorderPainted(false);
            btnEliminar.setFocusPainted(false);
            btnEliminar.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnEliminar.setPreferredSize(new Dimension(205, 38));

            btnEliminar.addActionListener(e -> {
                boolean confirmado = mostrarDialogoEliminarTurno(dialog, nombreCompleto, dni, concepto, detalle);
                if (confirmado) {
                    boolean ok = DatabaseManager.cancelarPagoManual(idPago);
                    if (ok) {
                        String msg = "Solicitud y turno cancelados por aviso previo.\n";
                        if (concepto.toLowerCase().contains("alquiler")) {
                            msg += "El espacio ha quedado libre y disponible nuevamente.\n";
                        }
                        msg += "No se aplicó ninguna sanción al usuario.";
                        DialogoUtil.exito(this, msg, "Turno Cancelado con Éxito");
                        dialog.dispose();

                        datosPagos = DatabaseManager.getPagosEfectivo();
                        aplicarFiltros();
                    } else {
                        DialogoUtil.error(dialog,
                                "Error al cancelar el pago/turno: " + DatabaseManager.getUltimoError(),
                                "Error");
                    }
                }
            });
            panelBottom.add(btnEliminar);

            // Botón CONFIRMAR Y APROBAR PAGO
            JButton btnAprobar = new JButton("✓ APROBAR PAGO") {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (getModel().isPressed()) {
                        g2.setColor(VERDE_ACTIVO.darker());
                    } else if (getModel().isRollover()) {
                        g2.setColor(new Color(34, 197, 94));
                    } else {
                        g2.setColor(VERDE_ACTIVO);
                    }
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            btnAprobar.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnAprobar.setForeground(Color.WHITE);
            btnAprobar.setOpaque(false);
            btnAprobar.setContentAreaFilled(false);
            btnAprobar.setBorderPainted(false);
            btnAprobar.setFocusPainted(false);
            btnAprobar.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnAprobar.setPreferredSize(new Dimension(170, 38));

            btnAprobar.addActionListener(e -> {
                boolean confirmado = mostrarDialogoAprobarPago(dialog, nombreCompleto, montoStr, metodoPago, detalle);
                if (confirmado) {
                    boolean ok = DatabaseManager.aprobarPagoEfectivo(idPago);
                    if (ok) {
                        DialogoUtil.exito(this,
                                "¡Pago verificado y aprobado con éxito!\n"
                                        + "Se activó la membresía / reserva de " + nombreCompleto + ".",
                                "Pago Aprobado");
                        dialog.dispose();

                        datosPagos = DatabaseManager.getPagosEfectivo();
                        aplicarFiltros();
                    } else {
                        DialogoUtil.error(dialog,
                                "Error al aprobar el pago: " + DatabaseManager.getUltimoError(),
                                "Error");
                    }
                }
            });
            panelBottom.add(btnAprobar);
        }

        panelModal.add(panelBottom, BorderLayout.SOUTH);

        dialog.setContentPane(panelModal);
        dialog.setVisible(true);
    }

    /**
     * Diálogo estilizado y amplio para confirmar la cancelación/eliminación de un
     * turno o solicitud.
     * Diseñado para que NUNCA salga cortado ni incompleto en ninguna resolución.
     */
    private boolean mostrarDialogoEliminarTurno(JDialog padre, String titular, String dni, String concepto,
            String detalle) {
        final boolean[] confirmado = { false };

        JDialog dlg = new JDialog(padre, "Eliminar / Cancelar Turno", true);
        dlg.setUndecorated(true);
        dlg.setSize(540, 340);
        dlg.setLocationRelativeTo(padre);

        JPanel panel = new JPanel(new BorderLayout(14, 14)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(255, 255, 255),
                        0, getHeight(), new Color(245, 248, 253));
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.setColor(ROJO_RECHAZADO);
                g2.setStroke(new BasicStroke(2.2f));
                g2.drawRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 20, 20);
                g2.dispose();
            }
        };
        panel.setBorder(new EmptyBorder(18, 22, 18, 22));

        // Cabecera con ícono de advertencia / baja
        JPanel pnlHeader = new JPanel(new BorderLayout(10, 0));
        pnlHeader.setOpaque(false);

        JLabel lblTit = new JLabel("⚠️  CONFIRMAR CANCELACIÓN / ELIMINACIÓN");
        lblTit.setFont(new Font("Arial Black", Font.BOLD, 13));
        lblTit.setForeground(ROJO_RECHAZADO);
        pnlHeader.add(lblTit, BorderLayout.CENTER);

        JButton btnCerrarHeader = BotonVentana.crearCerrar();
        btnCerrarHeader.addActionListener(e -> dlg.dispose());
        pnlHeader.add(btnCerrarHeader, BorderLayout.EAST);
        panel.add(pnlHeader, BorderLayout.NORTH);

        // Cuerpo con tarjeta de información
        JPanel pnlCentro = new JPanel();
        pnlCentro.setLayout(new BoxLayout(pnlCentro, BoxLayout.Y_AXIS));
        pnlCentro.setOpaque(false);

        // Tarjeta de datos del turno
        JPanel cardInfo = new JPanel(new GridLayout(2, 1, 4, 4));
        cardInfo.setOpaque(true);
        cardInfo.setBackground(new Color(245, 247, 252));
        cardInfo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 225, 240), 1),
                new EmptyBorder(8, 12, 8, 12)));

        JLabel lblTitular = new JLabel("<html><b>Usuario:</b> " + titular + " &nbsp;(DNI: " + dni + ")</html>");
        lblTitular.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblTitular.setForeground(AZUL_OSCURO);

        JLabel lblDetalle = new JLabel("<html><b>Turno / Detalle:</b> " + detalle + "</html>");
        lblDetalle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblDetalle.setForeground(new Color(114, 16, 16));

        cardInfo.add(lblTitular);
        cardInfo.add(lblDetalle);
        pnlCentro.add(cardInfo);

        pnlCentro.add(Box.createVerticalStrut(10));

        // Tarjeta de aclaraciones importantes
        JPanel cardAviso = new JPanel(new BorderLayout());
        cardAviso.setOpaque(true);
        cardAviso.setBackground(new Color(254, 242, 242));
        cardAviso.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(254, 202, 202), 1),
                new EmptyBorder(10, 12, 10, 12)));

        String txtAviso = "<html><div style='color: #991b1b; line-height: 1.4;'>"
                + "<b>Efectos de la cancelación por aviso previo:</b><br>"
                + "• El espacio volverá a quedar <b>DISPONIBLE</b> de inmediato para otros usuarios.<br>"
                + "• Al ser por aviso externo del cliente, <b>NO se sumará sanción</b> al usuario."
                + "</div></html>";
        JLabel lblAviso = new JLabel(txtAviso);
        lblAviso.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cardAviso.add(lblAviso, BorderLayout.CENTER);
        pnlCentro.add(cardAviso);

        panel.add(pnlCentro, BorderLayout.CENTER);

        // Botones inferiores
        JPanel pnlBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        pnlBotones.setOpaque(false);

        JButton btnVolver = new JButton("Volver / Conservar");
        btnVolver.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnVolver.setForeground(new Color(70, 80, 100));
        btnVolver.setBackground(new Color(230, 235, 245));
        btnVolver.setFocusPainted(false);
        btnVolver.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnVolver.setPreferredSize(new Dimension(150, 36));
        btnVolver.addActionListener(e -> dlg.dispose());
        pnlBotones.add(btnVolver);

        JButton btnConfirmar = new JButton("Sí, Eliminar Turno") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed()) {
                    g2.setColor(ROJO_RECHAZADO.darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(new Color(239, 68, 68));
                } else {
                    g2.setColor(ROJO_RECHAZADO);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnConfirmar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnConfirmar.setForeground(Color.WHITE);
        btnConfirmar.setContentAreaFilled(false);
        btnConfirmar.setBorderPainted(false);
        btnConfirmar.setFocusPainted(false);
        btnConfirmar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnConfirmar.setPreferredSize(new Dimension(170, 36));
        btnConfirmar.addActionListener(e -> {
            confirmado[0] = true;
            dlg.dispose();
        });
        pnlBotones.add(btnConfirmar);

        panel.add(pnlBotones, BorderLayout.SOUTH);

        dlg.setContentPane(panel);
        dlg.setVisible(true);
        return confirmado[0];
    }

    /**
     * Diálogo estilizado para confirmar la aprobación de un pago verificado.
     */
    private boolean mostrarDialogoAprobarPago(JDialog padre, String titular, String montoStr, String metodoPago,
            String detalle) {
        final boolean[] confirmado = { false };

        JDialog dlg = new JDialog(padre, "Confirmar y Aprobar Pago", true);
        dlg.setUndecorated(true);
        dlg.setSize(540, 310);
        dlg.setLocationRelativeTo(padre);

        JPanel panel = new JPanel(new BorderLayout(14, 14)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(255, 255, 255),
                        0, getHeight(), new Color(245, 250, 248));
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.setColor(VERDE_ACTIVO);
                g2.setStroke(new BasicStroke(2.2f));
                g2.drawRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 20, 20);
                g2.dispose();
            }
        };
        panel.setBorder(new EmptyBorder(18, 22, 18, 22));

        // Cabecera
        JPanel pnlHeader = new JPanel(new BorderLayout(10, 0));
        pnlHeader.setOpaque(false);

        JLabel lblTit = new JLabel("✅  CONFIRMAR Y APROBAR PAGO");
        lblTit.setFont(new Font("Arial Black", Font.BOLD, 13));
        lblTit.setForeground(VERDE_ACTIVO);
        pnlHeader.add(lblTit, BorderLayout.CENTER);

        JButton btnCerrarHeader = BotonVentana.crearCerrar();
        btnCerrarHeader.addActionListener(e -> dlg.dispose());
        pnlHeader.add(btnCerrarHeader, BorderLayout.EAST);
        panel.add(pnlHeader, BorderLayout.NORTH);

        // Cuerpo
        JPanel pnlCentro = new JPanel();
        pnlCentro.setLayout(new BoxLayout(pnlCentro, BoxLayout.Y_AXIS));
        pnlCentro.setOpaque(false);

        JPanel cardInfo = new JPanel(new GridLayout(3, 1, 4, 4));
        cardInfo.setOpaque(true);
        cardInfo.setBackground(new Color(245, 250, 247));
        cardInfo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(187, 247, 208), 1),
                new EmptyBorder(8, 12, 8, 12)));

        JLabel lblTitular = new JLabel("<html><b>Usuario:</b> " + titular + "</html>");
        lblTitular.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblTitular.setForeground(AZUL_OSCURO);

        JLabel lblDet = new JLabel("<html><b>Detalle:</b> " + detalle + "</html>");
        lblDet.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblDet.setForeground(AZUL_OSCURO);

        JLabel lblMonto = new JLabel("<html><b>Monto a ingresar:</b> <font color='#16a34a'>" + montoStr + " ("
                + metodoPago + ")</font></html>");
        lblMonto.setFont(new Font("Segoe UI", Font.BOLD, 14));

        cardInfo.add(lblTitular);
        cardInfo.add(lblDet);
        cardInfo.add(lblMonto);
        pnlCentro.add(cardInfo);

        pnlCentro.add(Box.createVerticalStrut(10));

        JLabel lblAviso = new JLabel("<html><div style='color: #15803d; line-height: 1.35;'>"
                + "Al confirmar, el estado pasará a <b>APROBADO</b> y el servicio o reserva quedará formalmente activado en el sistema."
                + "</div></html>");
        lblAviso.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        pnlCentro.add(lblAviso);

        panel.add(pnlCentro, BorderLayout.CENTER);

        // Botones
        JPanel pnlBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        pnlBotones.setOpaque(false);

        JButton btnVolver = new JButton("Cancelar");
        btnVolver.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnVolver.setForeground(new Color(70, 80, 100));
        btnVolver.setBackground(new Color(230, 235, 245));
        btnVolver.setFocusPainted(false);
        btnVolver.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnVolver.setPreferredSize(new Dimension(110, 36));
        btnVolver.addActionListener(e -> dlg.dispose());
        pnlBotones.add(btnVolver);

        JButton btnConfirmar = new JButton("Confirmar y Aprobar") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed()) {
                    g2.setColor(VERDE_ACTIVO.darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(new Color(34, 197, 94));
                } else {
                    g2.setColor(VERDE_ACTIVO);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnConfirmar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnConfirmar.setForeground(Color.WHITE);
        btnConfirmar.setContentAreaFilled(false);
        btnConfirmar.setBorderPainted(false);
        btnConfirmar.setFocusPainted(false);
        btnConfirmar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnConfirmar.setPreferredSize(new Dimension(180, 36));
        btnConfirmar.addActionListener(e -> {
            confirmado[0] = true;
            dlg.dispose();
        });
        pnlBotones.add(btnConfirmar);

        panel.add(pnlBotones, BorderLayout.SOUTH);

        dlg.setContentPane(panel);
        dlg.setVisible(true);
        return confirmado[0];
    }

    private JLabel crearFilaModal(String titulo, String valor) {
        JLabel lbl = new JLabel("<html><b>" + titulo + "</b> &nbsp;" + valor + "</html>");
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lbl.setForeground(TEXTO_TABLA);
        return lbl;
    }

    private void estilizarCombo(JComboBox<String> combo) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        combo.setBackground(Color.WHITE);
        combo.setForeground(AZUL_OSCURO);
        combo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        combo.putClientProperty("FlatLaf.style",
                "arc: 10; buttonBackground: #721010; buttonArrowColor: #FFFFFF; focusColor: #721010;");
        combo.putClientProperty("ComboBox.buttonBackground", COLOR_PRIMARIO);
        combo.putClientProperty("ComboBox.buttonArrowColor", Color.WHITE);
        combo.putClientProperty("Component.focusColor", COLOR_PRIMARIO);
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object val, int idx, boolean sel,
                    boolean focus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, val, idx, sel, focus);
                lbl.setBackground(sel ? COLOR_PRIMARIO : Color.WHITE);
                lbl.setForeground(sel ? Color.WHITE : AZUL_OSCURO);
                lbl.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
                return lbl;
            }
        });
    }

    private JButton crearBtnControl(String texto, int x, int y) {
        boolean esMin = texto != null && (texto.contains("—") || texto.contains("-") || texto.contains("–"));
        return esMin ? BotonVentana.crearMinimizar(x, y) : BotonVentana.crearCerrar(x, y);
    }

    private Image cargarImagen(String ruta) {
        try {
            ImageIcon icon = new ImageIcon(getClass().getResource(ruta));
            return icon.getImage();
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public void setVisible(boolean b) {
        if (b) {
            // Procesar pagos vencidos y recargar datos frescos de la BD al abrir
            DatabaseManager.procesarPagosVencidos();
            datosPagos = DatabaseManager.getPagosEfectivo();
            aplicarFiltros();
            setLocationRelativeTo(null);
        }
        super.setVisible(b);
    }
}
