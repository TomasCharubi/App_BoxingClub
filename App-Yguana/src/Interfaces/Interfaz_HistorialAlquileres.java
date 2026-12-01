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
 * Interfaz de Historial de Alquileres.
 *
 * Modo Administrador (sin DNI): muestra todos los alquileres registrados.
 * Modo Socio (con DNI): muestra sólo los alquileres del socio logueado
 * y permite visualizar el comprobante de cada uno.
 */
public class Interfaz_HistorialAlquileres extends JFrame {

    private static final Color COLOR_PRIMARIO = new Color(114, 16, 16);
    private static final Color AZUL_OSCURO = new Color(10, 31, 66);
    private static final Color AZUL_MED = new Color(13, 71, 161);
    private static final Color FILA_PAR = new Color(255, 255, 255);
    private static final Color FILA_IMPAR = new Color(242, 246, 252);
    private static final Color TEXTO_TABLA = new Color(30, 40, 70);
    private static final Color BORDE_TABLA = new Color(210, 220, 240);

    /** null → modo administrador; no‑null → modo socio */
    private final String dniSocio;
    private JFrame ventanaPadre;

    // ── Datos cargados (se usan también para el comprobante) ─────────────────
    /** Todos los registros sin filtrar. */
    private List<Object[]> datos;
    /** Modelo mutable de la tabla. */
    private DefaultTableModel modeloTabla;
    private JTable tabla;
    /** Etiqueta del pie con el contador visible. */
    private JLabel lblCount;
    private int filtroMesesActual = 1;
    private String filtroDniActual = "";
    private String filtroEspacioActual = "";

    // ── Constructores ─────────────────────────────────────────────────────────

    /** Modo administrador: muestra todos los turnos. */
    public Interfaz_HistorialAlquileres() {
        this(null, null);
    }

    /** Modo administrador con ventana padre. */
    public Interfaz_HistorialAlquileres(JFrame parent) {
        this(null, parent);
    }

    /**
     * Modo socio: muestra sólo los turnos del socio indicado.
     *
     * @param dni    DNI del socio logueado
     * @param parent Ventana padre (para restablecer al cerrar)
     */
    public Interfaz_HistorialAlquileres(String dni, JFrame parent) {
        this.dniSocio = (dni != null && !dni.isBlank()) ? dni : null;
        this.ventanaPadre = parent;
        initComponents();
    }

    // ── UI ────────────────────────────────────────────────────────────────────

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setSize(1200, 700);
        setLocationRelativeTo(null);

        final Image imgFondo = (dniSocio != null)
                ? cargarImagen("/Imagenes/jpg_admin_3.png")
                : cargarImagen("/Imagenes/jpg_admin_3.png");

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
        int cardX = 18, cardY = 190, cardW = 1149, cardH = 495;
        JPanel tarjeta = new JPanel(new BorderLayout(0, 0));
        tarjeta.setBounds(cardX, cardY, cardW, cardH);
        tarjeta.setOpaque(false);
        panelRaiz.add(tarjeta);

        // ── Carga de datos ────────────────────────────────────────────────────
        if (dniSocio != null) {
            datos = DatabaseManager.getTurnosPorDni(dniSocio);
        } else {
            datos = DatabaseManager.getAllTurnos();
        }

        // Cabecera: en modo administrador se agregan los filtros de Espacio, DNI y
        // período
        if (dniSocio == null) {
            // ── Filtro por espacio específico (arriba del filtro de DNI) ──────
            JLabel lblIconoEspacio = new JLabel("📍");
            lblIconoEspacio.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
            lblIconoEspacio.setForeground(AZUL_OSCURO);
            lblIconoEspacio.setToolTipText("Filtrar por espacio específico");
            lblIconoEspacio.setBounds(565, 118, 30, 32);
            panelRaiz.add(lblIconoEspacio);

            JLabel lblEspacio = new JLabel("Espacio:");
            lblEspacio.setFont(new Font("Segoe UI", Font.BOLD, 13));
            lblEspacio.setForeground(AZUL_OSCURO);
            lblEspacio.setBounds(598, 120, 65, 28);
            panelRaiz.add(lblEspacio);

            List<String> listaOpcionesEspacios = new ArrayList<>();
            listaOpcionesEspacios.add("Todos los espacios");
            listaOpcionesEspacios.add("Cancha de fútbol");
            listaOpcionesEspacios.add("Cancha de básquet");
            listaOpcionesEspacios.add("Cancha de vóley");
            listaOpcionesEspacios.add("Piscina");
            listaOpcionesEspacios.add("Quincho");

            if (datos != null) {
                for (Object[] f : datos) {
                    if (f.length > 3 && f[3] != null) {
                        String esp = f[3].toString().trim();
                        if (!esp.isEmpty() && !listaOpcionesEspacios.contains(esp)) {
                            listaOpcionesEspacios.add(esp);
                        }
                    }
                }
            }

            JComboBox<String> cbFiltroEspacio = new JComboBox<>(listaOpcionesEspacios.toArray(new String[0]));
            cbFiltroEspacio.setBounds(668, 118, 180, 32);
            cbFiltroEspacio.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            cbFiltroEspacio.setBackground(Color.WHITE);
            cbFiltroEspacio.setForeground(AZUL_OSCURO);
            cbFiltroEspacio.setCursor(new Cursor(Cursor.HAND_CURSOR));
            cbFiltroEspacio.putClientProperty("FlatLaf.style",
                    "arc: 10; buttonBackground: #721010; buttonArrowColor: #FFFFFF; focusColor: #721010;");
            cbFiltroEspacio.putClientProperty("ComboBox.buttonBackground", COLOR_PRIMARIO);
            cbFiltroEspacio.putClientProperty("ComboBox.buttonArrowColor", Color.WHITE);
            cbFiltroEspacio.putClientProperty("Component.focusColor", COLOR_PRIMARIO);
            cbFiltroEspacio.setRenderer(new DefaultListCellRenderer() {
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
            panelRaiz.add(cbFiltroEspacio);

            cbFiltroEspacio.addActionListener(e -> {
                String sel = (String) cbFiltroEspacio.getSelectedItem();
                if (sel == null || sel.startsWith("Todos")) {
                    filtroEspacioActual = "";
                } else {
                    filtroEspacioActual = sel;
                }
                aplicarFiltros();
            });

            // ── Filtro directo por DNI (fila inferior, alineado verticalmente) ──
            JLabel lblIconoDni = new JLabel("🪪");
            lblIconoDni.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
            lblIconoDni.setForeground(AZUL_OSCURO);
            lblIconoDni.setToolTipText("Buscar por DNI");
            lblIconoDni.setBounds(565, 153, 30, 32);
            panelRaiz.add(lblIconoDni);

            JLabel lblDni = new JLabel("DNI:");
            lblDni.setFont(new Font("Segoe UI", Font.BOLD, 13));
            lblDni.setForeground(AZUL_OSCURO);
            lblDni.setBounds(598, 155, 65, 28);
            panelRaiz.add(lblDni);

            JTextField txtBuscarDni = new JTextField();
            txtBuscarDni.setBounds(668, 153, 150, 32);
            txtBuscarDni.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            txtBuscarDni.setForeground(AZUL_OSCURO);
            txtBuscarDni.setBackground(Color.WHITE);
            txtBuscarDni.setCaretColor(AZUL_OSCURO);
            txtBuscarDni.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(180, 195, 220), 1, true),
                    BorderFactory.createEmptyBorder(4, 8, 4, 8)));
            txtBuscarDni.putClientProperty("JTextField.placeholderText", "Buscar DNI...");
            panelRaiz.add(txtBuscarDni);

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

            // ── Filtro por período ──────────────────────────────────────────
            JLabel lblLupa = new JLabel("📅");
            lblLupa.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
            lblLupa.setForeground(AZUL_OSCURO);
            lblLupa.setToolTipText("Filtrar por período");
            lblLupa.setBounds(835, 153, 30, 32);
            panelRaiz.add(lblLupa);

            JLabel lblPeriodo = new JLabel("Período:");
            lblPeriodo.setFont(new Font("Segoe UI", Font.BOLD, 13));
            lblPeriodo.setForeground(AZUL_OSCURO);
            lblPeriodo.setBounds(868, 155, 60, 28);
            panelRaiz.add(lblPeriodo);

            String[] opciones = { "Último mes", "Últimos 3 meses", "Últimos 6 meses", "Todos" };
            JComboBox<String> cbFiltro = new JComboBox<>(opciones);
            cbFiltro.setBounds(932, 153, 175, 32);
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
            panelRaiz.add(cbFiltro);

            cbFiltro.addActionListener(e -> {
                filtroMesesActual = mesesDesdeOpcion((String) cbFiltro.getSelectedItem());
                aplicarFiltros();
            });
        }

        // ── Columnas de la tabla ──────────────────────────────────────────────
        String[] columnas = {
                "# ID ALQUILER", "FECHA", "HORARIO",
                "ESPACIO", "MÉTODO DE PAGO", "DNI DEL TITULAR"
        };

        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        // Alias local para compatibilidad con el código existente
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
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        t, val, sel, foc, row, col);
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

        int[] widths = { 90, 110, 140, 170, 160, 150 };
        for (int i = 0; i < widths.length && i < tabla.getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        // En modo socio ocultamos la columna ID (ancho 0, no redimensionable)
        if (dniSocio != null) {
            TableColumn colId = tabla.getColumnModel().getColumn(0);
            colId.setMinWidth(0);
            colId.setMaxWidth(0);
            colId.setWidth(0);
            colId.setResizable(false);
        }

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

        // Columna ID con estilo especial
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
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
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

        // ── Footer: contador + (modo socio) botón Ver Comprobante ────────────
        lblCount = new JLabel("  Total de registros: 0");
        lblCount.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblCount.setForeground(new Color(100, 110, 140));

        JPanel panelFooter = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 4));
        panelFooter.setOpaque(false);
        panelFooter.add(lblCount);

        // Carga inicial: filtro por defecto (último mes en modo admin, todos en modo
        // socio)
        if (dniSocio == null) {
            aplicarFiltros(); // Filtros combinados (DNI + Período)
        } else {
            // Modo socio: cargar datos directamente en el modelo
            if (datos.isEmpty()) {
                modeloTabla.addRow(new Object[] { "—", "Sin registros", "—", "—", "—", "—" });
            } else {
                for (Object[] f : datos)
                    modeloTabla.addRow(f);
            }
            lblCount.setText("  Total de registros: " + datos.size());
        }

        // Botón "Ver Comprobante" sólo visible en modo socio
        if (dniSocio != null && !datos.isEmpty()) {
            JButton btnComprobante = crearBtnComprobante("🎫  Ver Comprobante del turno seleccionado");
            btnComprobante.addActionListener(e -> mostrarComprobanteSeleccionado());
            panelFooter.add(Box.createHorizontalStrut(16));
            panelFooter.add(btnComprobante);
        }

        // Doble clic disponible en AMBOS modos (socio y administrador)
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

        tarjeta.add(panelFooter, BorderLayout.SOUTH);

        setContentPane(panelRaiz);
    }

    // ── Comprobante ───────────────────────────────────────────────────────────

    /**
     * Abre el TicketAlquiler con los datos de la fila seleccionada en la tabla.
     * Columnas: [0]=id, [1]=fecha, [2]=horario, [3]=espacio, [4]=metodoPago,
     * [5]=titular
     */
    private void mostrarComprobanteSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            DialogoUtil.info(this, "Por favor selecioná un turno de la lista para ver su comprobante.",
                    "Sin selección");
            return;
        }
        if (modeloTabla.getRowCount() == 0)
            return;

        // Leer datos directamente del modelo (que refleja el filtro activo)
        Object idObj = modeloTabla.getValueAt(fila, 0);
        String fecha = String.valueOf(modeloTabla.getValueAt(fila, 1));
        String horario = String.valueOf(modeloTabla.getValueAt(fila, 2));
        String espacio = String.valueOf(modeloTabla.getValueAt(fila, 3));
        String metodoPago = String.valueOf(modeloTabla.getValueAt(fila, 4));
        String dni = (modeloTabla.getColumnCount() > 5)
                ? String.valueOf(modeloTabla.getValueAt(fila, 5))
                : null;

        // Si no hay datos reales, no mostramos
        if ("—".equals(espacio) || "Sin registros".equals(horario))
            return;

        TicketAlquiler ticket = new TicketAlquiler(this, espacio, horario, fecha, metodoPago, dni);
        ticket.setVisible(true);
    }

    // ── Lógica de filtrado (solo modo administrador) ──────────────────────────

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
     * Recarga la tabla aplicando los filtros de Espacio, DNI y período combinados.
     * El espacio está en la columna índice 3.
     * La fecha está en la columna índice 1, formato dd/MM/yyyy.
     * El DNI del titular está en el índice 5.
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
            // Filtro por espacio específico (índice 3)
            if (filtroEspacioActual != null && !filtroEspacioActual.isEmpty()
                    && !filtroEspacioActual.startsWith("Todos")) {
                String espFila = (fila.length > 3 && fila[3] != null) ? fila[3].toString().trim() : "";
                if (!espFila.equalsIgnoreCase(filtroEspacioActual)) {
                    continue;
                }
            }

            // Filtro directo por DNI
            if (!dniBuscado.isEmpty()) {
                String dniFila = (fila.length > 5 && fila[5] != null) ? fila[5].toString() : "";
                String dniNorm = dniFila.replace(".", "").replace(" ", "").trim().toLowerCase();
                if (!dniNorm.contains(dniBuscado)) {
                    continue;
                }
            }

            // Filtro por período
            if (limite != null) {
                String fechaStr = (fila.length > 1 && fila[1] != null) ? fila[1].toString() : "";
                if (fechaStr.isEmpty())
                    continue;
                try {
                    LocalDate fechaAlq = LocalDate.parse(fechaStr, fmt);
                    if (fechaAlq.isBefore(limite))
                        continue;
                } catch (DateTimeParseException ex) {
                    // Si no parsea, permitir
                }
            }

            filtrados.add(fila);
        }

        if (filtrados.isEmpty()) {
            modeloTabla.addRow(new Object[] { "—", "Sin registros", "—", "—", "—", "—" });
            if (lblCount != null)
                lblCount.setText("  Total de registros: 0");
        } else {
            for (Object[] f : filtrados)
                modeloTabla.addRow(f);
            if (lblCount != null)
                lblCount.setText("  Total de registros: " + filtrados.size());
        }
    }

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
        btn.setPreferredSize(new Dimension(340, 30));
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
        SwingUtilities.invokeLater(() -> new Interfaz_HistorialAlquileres().setVisible(true));
    }
}
