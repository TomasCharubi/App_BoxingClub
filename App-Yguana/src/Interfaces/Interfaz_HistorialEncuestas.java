package Interfaces;

import Run.DatabaseManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Interfaz de Historial de Encuestas (vista del Administrador).
 * Muestra el padrón completo de personas que enviaron encuestas u opiniones.
 * Al hacer doble clic sobre un registro, se despliega una interfaz modal
 * estilizada
 * con el mensaje completo enviado por el usuario.
 */
public class Interfaz_HistorialEncuestas extends JFrame {

    private static final Color COLOR_PRIMARIO = new Color(114, 16, 16); // Guinda
    private static final Color AZUL_OSCURO = new Color(10, 31, 66);
    private static final Color FILA_PAR = new Color(255, 255, 255);
    private static final Color FILA_IMPAR = new Color(242, 246, 252);
    private static final Color TEXTO_TABLA = new Color(30, 40, 70);

    private final JFrame ventanaPadre;
    /** Todos los registros de encuestas sin filtrar. */
    private List<Object[]> datosEncuestas;
    /** Modelo mutable de la tabla. */
    private DefaultTableModel modelo;
    /** Etiqueta del pie con el contador. */
    private JLabel lblCount;
    private int filtroMesesActual = 1;
    private String filtroDniActual = "";
    private int filtroEstrellasActual = 0; // 0 = Todas, 1 a 5 = calificación exacta

    public Interfaz_HistorialEncuestas() {
        this(null);
    }

    public Interfaz_HistorialEncuestas(JFrame parent) {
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

        // Botones de control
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

        // Tarjeta central
        int cardX = 18, cardY = 115, cardW = 1149, cardH = 540;
        JPanel tarjeta = new JPanel(new BorderLayout(0, 0));
        tarjeta.setBounds(cardX, cardY, cardW, cardH);
        tarjeta.setOpaque(false);
        panelRaiz.add(tarjeta);

        // Cabecera
        JPanel panelCabecera = new JPanel(null);
        panelCabecera.setOpaque(false);
        panelCabecera.setPreferredSize(new Dimension(cardW, 82));

        JLabel lblTitulo = new JLabel("HISTORIAL DE RESEÑAS");
        lblTitulo.setFont(new Font("Arial", Font.BOLD, 28));
        lblTitulo.setForeground(AZUL_OSCURO);
        lblTitulo.setBounds(146, 5, 400, 35);
        panelCabecera.add(lblTitulo);

        JLabel lblSub = new JLabel("Doble clic sobre un registro para ver la reseña completa enviada por el usuario.");
        lblSub.setFont(new Font("Segoe UI", Font.ITALIC, 13));
        lblSub.setForeground(new Color(90, 100, 120));
        lblSub.setBounds(146, 44, 410, 24);
        panelCabecera.add(lblSub);

        // ── Filtro por estrellas / calificación (arriba del filtro de DNI) ────
        JLabel lblIconoEstrellas = new JLabel(crearIconoEstrella(18, new Color(245, 158, 11), new Color(217, 119, 6)));
        lblIconoEstrellas.setToolTipText("Filtrar por calificación");
        lblIconoEstrellas.setBounds(565, 7, 30, 32);
        panelCabecera.add(lblIconoEstrellas);

        JLabel lblEstrellas = new JLabel("Estrellas:");
        lblEstrellas.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblEstrellas.setForeground(AZUL_OSCURO);
        lblEstrellas.setBounds(598, 9, 65, 28);
        panelCabecera.add(lblEstrellas);

        String[] opcionesEstrellas = {
                "Todas las estrellas",
                "5 estrellas (5 / 5)",
                "4 estrellas (4 / 5)",
                "3 estrellas (3 / 5)",
                "2 estrellas (2 / 5)",
                "1 estrella (1 / 5)"
        };
        JComboBox<String> cbFiltroEstrellas = new JComboBox<>(opcionesEstrellas);
        cbFiltroEstrellas.setBounds(668, 7, 180, 32);
        cbFiltroEstrellas.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cbFiltroEstrellas.setBackground(Color.WHITE);
        cbFiltroEstrellas.setForeground(AZUL_OSCURO);
        cbFiltroEstrellas.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cbFiltroEstrellas.putClientProperty("FlatLaf.style",
                "arc: 10; buttonBackground: #721010; buttonArrowColor: #FFFFFF; focusColor: #721010;");
        cbFiltroEstrellas.putClientProperty("ComboBox.buttonBackground", COLOR_PRIMARIO);
        cbFiltroEstrellas.putClientProperty("ComboBox.buttonArrowColor", Color.WHITE);
        cbFiltroEstrellas.putClientProperty("Component.focusColor", COLOR_PRIMARIO);
        cbFiltroEstrellas.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object val,
                    int idx, boolean sel, boolean focus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, val, idx, sel, focus);
                lbl.setBackground(sel ? COLOR_PRIMARIO : Color.WHITE);
                lbl.setForeground(sel ? Color.WHITE : AZUL_OSCURO);
                lbl.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));

                String str = (val != null) ? val.toString() : "";
                if (!str.startsWith("Todas")) {
                    Color fill = sel ? Color.WHITE : new Color(245, 158, 11);
                    Color border = sel ? Color.WHITE : new Color(217, 119, 6);
                    lbl.setIcon(crearIconoEstrella(14, fill, border));
                    lbl.setIconTextGap(8);
                } else {
                    lbl.setIcon(null);
                }
                return lbl;
            }
        });
        panelCabecera.add(cbFiltroEstrellas);
        cbFiltroEstrellas.addActionListener(e -> {
            filtroEstrellasActual = estrellasDesdeOpcion((String) cbFiltroEstrellas.getSelectedItem());
            aplicarFiltros();
        });

        // ── Filtro directo por DNI (fila inferior, alineado verticalmente) ──
        JLabel lblIconoDni = new JLabel("🪪");
        lblIconoDni.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        lblIconoDni.setForeground(AZUL_OSCURO);
        lblIconoDni.setToolTipText("Buscar por DNI");
        lblIconoDni.setBounds(565, 43, 30, 32);
        panelCabecera.add(lblIconoDni);

        JLabel lblDni = new JLabel("DNI:");
        lblDni.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblDni.setForeground(AZUL_OSCURO);
        lblDni.setBounds(598, 45, 65, 28);
        panelCabecera.add(lblDni);

        JTextField txtBuscarDni = new JTextField();
        txtBuscarDni.setBounds(668, 43, 150, 32);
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
        lblLupa.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        lblLupa.setForeground(AZUL_OSCURO);
        lblLupa.setToolTipText("Filtrar por período");
        lblLupa.setBounds(835, 43, 30, 32);
        panelCabecera.add(lblLupa);

        JLabel lblPeriodo = new JLabel("Período:");
        lblPeriodo.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblPeriodo.setForeground(AZUL_OSCURO);
        lblPeriodo.setBounds(868, 45, 60, 28);
        panelCabecera.add(lblPeriodo);

        String[] opciones = { "Último mes", "Últimos 3 meses", "Últimos 6 meses", "Todos" };
        JComboBox<String> cbFiltro = new JComboBox<>(opciones);
        cbFiltro.setBounds(932, 43, 175, 32);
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

        // ── Datos desde BD ──────────────────────────────────────────────────
        datosEncuestas = DatabaseManager.getHistorialEncuestas();
        String[] columnas = { "DNI (ID)", "NOMBRE", "APELLIDO", "TIPO USUARIO", "CALIFICACIÓN", "¿ES ESTUDIANTE?",
                "FECHA Y HORA" };

        modelo = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        JTable tabla = new JTable(modelo) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int col) {
                Component c = super.prepareRenderer(renderer, row, col);
                boolean selected = isRowSelected(row);
                if (!selected) {
                    c.setBackground(row % 2 == 0 ? FILA_PAR : FILA_IMPAR);
                    c.setForeground(TEXTO_TABLA);
                } else {
                    c.setBackground(new Color(190, 210, 245));
                    c.setForeground(AZUL_OSCURO);
                }
                // Re-aplicar el icono de estrella para la columna CALIFICACION (col 4)
                // despues de que prepareRenderer haya aplicado colores
                if (col == 4 && c instanceof JLabel) {
                    JLabel lbl = (JLabel) c;
                    String txt = lbl.getText() != null ? lbl.getText() : "";
                    if (txt.contains("/ 5")) {
                        Color fill = selected ? Color.WHITE : new Color(245, 158, 11);
                        Color border = selected ? Color.WHITE : new Color(217, 119, 6);
                        lbl.setIcon(crearIconoEstrella(14, fill, border));
                        lbl.setIconTextGap(6);
                        lbl.setHorizontalTextPosition(SwingConstants.LEFT);
                        lbl.setHorizontalAlignment(SwingConstants.CENTER);
                    } else {
                        lbl.setIcon(null);
                    }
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

        // Centrado de celdas
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < tabla.getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        // El icono de estrella para columna CALIFICACION se aplica en prepareRenderer
        // arriba.

        // Doble clic sobre la tabla para abrir el detalle de la encuesta
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = tabla.getSelectedRow();
                    if (row >= 0 && row < modelo.getRowCount()) {
                        // Buscar el registro completo en datosEncuestas por DNI+fecha de la fila
                        // seleccionada
                        String dniSel = String.valueOf(modelo.getValueAt(row, 0));
                        String fechaSel = String.valueOf(modelo.getValueAt(row, 6));
                        Object[] reg = null;
                        for (Object[] d : datosEncuestas) {
                            if (String.valueOf(d[0]).equals(dniSel) && String.valueOf(d[5])
                                    .startsWith(fechaSel.substring(0, Math.min(10, fechaSel.length())))) {
                                reg = d;
                                break;
                            }
                        }
                        if (reg != null)
                            abrirDetalleEncuesta(reg);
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
        panelContenido.setBorder(BorderFactory.createEmptyBorder(8, 14, 14, 14));
        panelContenido.add(panelTabla, BorderLayout.CENTER);
        tarjeta.add(panelContenido, BorderLayout.CENTER);

        // ── Footer con contador ──────────────────────────────────────────────
        lblCount = new JLabel("  Total de reseñas: 0");
        lblCount.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblCount.setForeground(new Color(100, 110, 140));
        JPanel panelFooter = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 4));
        panelFooter.setOpaque(false);
        panelFooter.add(lblCount);
        tarjeta.add(panelFooter, BorderLayout.SOUTH);

        // Carga inicial: último mes por defecto con filtros combinados
        aplicarFiltros();

        setContentPane(panelRaiz);
    }

    // ── Lógica de filtrado ────────────────────────────────────────────────────

    /**
     * Convierte la opción del combo de estrellas al número de calificación (1 a 5).
     * 0 = Todas.
     */
    private int estrellasDesdeOpcion(String opcion) {
        if (opcion == null || opcion.startsWith("Todas"))
            return 0;
        if (opcion.startsWith("5"))
            return 5;
        if (opcion.startsWith("4"))
            return 4;
        if (opcion.startsWith("3"))
            return 3;
        if (opcion.startsWith("2"))
            return 2;
        if (opcion.startsWith("1"))
            return 1;
        return 0;
    }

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
     * Recarga la tabla aplicando los filtros de estrellas, DNI y período
     * combinados.
     * El DNI del usuario está en el índice 0.
     * La fecha de la encuesta está en el índice 5, formato dd/MM/yyyy HH:mm:ss.
     * La calificación está en el índice 8 (entero de 1 a 5).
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
        for (Object[] d : datosEncuestas) {
            // Filtro por estrellas / calificación (índice 8)
            if (filtroEstrellasActual > 0) {
                int calif = 5;
                if (d.length > 8 && d[8] != null) {
                    try {
                        calif = Integer.parseInt(String.valueOf(d[8]));
                    } catch (Exception ignored) {
                    }
                }
                if (calif != filtroEstrellasActual) {
                    continue;
                }
            }

            // Filtro directo por DNI (índice 0)
            if (!dniBuscado.isEmpty()) {
                String dniFila = (d.length > 0 && d[0] != null) ? d[0].toString() : "";
                String dniNorm = dniFila.replace(".", "").replace(" ", "").trim().toLowerCase();
                if (!dniNorm.contains(dniBuscado)) {
                    continue;
                }
            }

            // Filtro por período (índice 5: fecha)
            if (limite != null) {
                String fechaStr = (d.length > 5 && d[5] != null) ? d[5].toString() : "";
                if (fechaStr.length() >= 10)
                    fechaStr = fechaStr.substring(0, 10);
                if (fechaStr.isEmpty())
                    continue;
                try {
                    LocalDate fechaEnc = LocalDate.parse(fechaStr, fmt);
                    if (fechaEnc.isBefore(limite))
                        continue;
                } catch (DateTimeParseException ex) {
                    // Si no parsea, permitir
                }
            }

            filtrados.add(d);
        }

        if (filtrados.isEmpty()) {
            modelo.addRow(new Object[] { "—", "Sin reseñas", "—", "—", "—", "—", "—" });
        } else {
            for (Object[] d : filtrados) {
                int calif = 5;
                if (d.length > 8 && d[8] != null) {
                    try {
                        calif = Integer.parseInt(String.valueOf(d[8]));
                    } catch (Exception ignored) {
                    }
                }
                modelo.addRow(new Object[] {
                        d[0], // DNI
                        d[1], // Nombre
                        d[2], // Apellido
                        d[3], // Tipo
                        calif + " / 5", // Calificación
                        d[4], // Estudiante
                        d[5] // Fecha
                });
            }
        }
        if (lblCount != null) {
            lblCount.setText("  Total de reseñas: " + filtrados.size());
        }
    }

    /**
     * Abre un diálogo modal estilizado con toda la información del usuario y
     * el mensaje completo de la opinión enviada.
     */
    private void abrirDetalleEncuesta(Object[] reg) {
        // reg: [dni, nombre, apellido, tipo, estudianteStr, fecha, opinion, id,
        // calificacion]
        String dni = String.valueOf(reg[0]);
        String nombre = String.valueOf(reg[1]);
        String apellido = String.valueOf(reg[2]);
        String tipo = String.valueOf(reg[3]);
        String esEstudiante = String.valueOf(reg[4]);
        String fecha = String.valueOf(reg[5]);
        String opinion = String.valueOf(reg[6]);
        int calif = 5;
        if (reg.length > 8 && reg[8] != null) {
            try {
                calif = Integer.parseInt(String.valueOf(reg[8]));
            } catch (Exception ignored) {
            }
        }

        JDialog dialog = new JDialog(this, "Detalle de Reseña", true);
        dialog.setUndecorated(true);
        dialog.setSize(560, 450);
        dialog.setLocationRelativeTo(null);

        JPanel panelModal = new JPanel(new BorderLayout(15, 15)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(255, 255, 255),
                        0, getHeight(), new Color(242, 245, 252));
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.setColor(COLOR_PRIMARIO);
                g2.setStroke(new BasicStroke(2f));
                g2dDrawRound(g2, getWidth(), getHeight());
                g2.dispose();
            }

            private void g2dDrawRound(Graphics2D g2, int w, int h) {
                g2.drawRoundRect(1, 1, w - 2, h - 2, 20, 20);
            }
        };
        panelModal.setBorder(new EmptyBorder(20, 25, 20, 25));

        // Cabecera del modal
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JLabel lblHeaderTitle = new JLabel("RESEÑA Y OPINIÓN DEL SOCIO");
        lblHeaderTitle.setFont(new Font("Arial Black", Font.BOLD, 15));
        lblHeaderTitle.setForeground(COLOR_PRIMARIO);
        headerPanel.add(lblHeaderTitle, BorderLayout.WEST);

        panelModal.add(headerPanel, BorderLayout.NORTH);

        // Panel de datos del usuario
        JPanel panelInfo = new JPanel(new GridLayout(3, 2, 10, 8));
        panelInfo.setOpaque(false);
        panelInfo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 225, 235)),
                new EmptyBorder(0, 0, 10, 0)));

        panelInfo.add(crearEtiquetaInfo("Usuario:", nombre + " " + apellido + " (" + tipo + ")"));
        panelInfo.add(crearEtiquetaInfo("DNI:", dni));
        panelInfo.add(crearEtiquetaInfo("Estudiante:", esEstudiante));
        panelInfo.add(crearEtiquetaInfo("Fecha Envío:", fecha));

        panelInfo.add(crearEtiquetaInfo("Calificación:", calif + " / 5 estrellas"));
        panelInfo.add(crearEtiquetaInfo("Estado:", "Registrada"));

        // Panel central con el mensaje en JTextArea
        JPanel panelCenter = new JPanel(new BorderLayout(5, 5));
        panelCenter.setOpaque(false);
        panelCenter.add(panelInfo, BorderLayout.NORTH);

        JLabel lblMsgTitle = new JLabel("Reseña / Sugerencia:");
        lblMsgTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblMsgTitle.setForeground(AZUL_OSCURO);
        lblMsgTitle.setBorder(new EmptyBorder(10, 0, 5, 0));
        panelCenter.add(lblMsgTitle, BorderLayout.CENTER);

        JTextArea txtMsg = new JTextArea(opinion);
        txtMsg.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtMsg.setForeground(new Color(40, 40, 50));
        txtMsg.setLineWrap(true);
        txtMsg.setWrapStyleWord(true);
        txtMsg.setEditable(false);
        txtMsg.setOpaque(true);
        txtMsg.setBackground(new Color(250, 251, 255));
        txtMsg.setBorder(new EmptyBorder(10, 12, 10, 12));

        JScrollPane scrollMsg = new JScrollPane(txtMsg);
        scrollMsg.setPreferredSize(new Dimension(500, 160));
        scrollMsg.setBorder(BorderFactory.createLineBorder(new Color(210, 220, 235), 1));
        panelCenter.add(scrollMsg, BorderLayout.SOUTH);

        panelModal.add(panelCenter, BorderLayout.CENTER);

        // Botón de Cierre
        JPanel panelBottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        panelBottom.setOpaque(false);

        JButton btnCerrarModal = new JButton("Cerrar");
        btnCerrarModal.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCerrarModal.setForeground(Color.GRAY);
        btnCerrarModal.setBackground(COLOR_PRIMARIO);
        btnCerrarModal.setFocusPainted(false);
        btnCerrarModal.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCerrarModal.setPreferredSize(new Dimension(100, 34));
        btnCerrarModal.addActionListener(e -> dialog.dispose());

        panelBottom.add(btnCerrarModal);
        panelModal.add(panelBottom, BorderLayout.SOUTH);

        dialog.setContentPane(panelModal);
        dialog.setVisible(true);
    }

    private JLabel crearEtiquetaInfo(String titulo, String valor) {
        JLabel lbl = new JLabel("<html><b>" + titulo + "</b> " + valor + "</html>");
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lbl.setForeground(TEXTO_TABLA);
        return lbl;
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

    /**
     * Genera un icono vectorial nítido de una estrella de 5 puntas con bordes
     * definidos.
     * Al dibujarse con Java 2D (Graphics2D / Path2D), no depende de tipografías del
     * sistema
     * ni de la codificación de archivos, garantizando que nunca se muestre un
     * cuadro vacío.
     */
    private static Icon crearIconoEstrella(int size, Color colorRelleno, Color colorBorde) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                double cx = x + size / 2.0;
                double cy = y + size / 2.0;
                double outerR = size / 2.0 - 1.0;
                double innerR = outerR * 0.42;

                Path2D path = new Path2D.Double();
                double angle = -Math.PI / 2.0;
                double step = Math.PI / 5.0;
                for (int i = 0; i < 10; i++) {
                    double r = (i % 2 == 0) ? outerR : innerR;
                    double px = cx + r * Math.cos(angle);
                    double py = cy + r * Math.sin(angle);
                    if (i == 0)
                        path.moveTo(px, py);
                    else
                        path.lineTo(px, py);
                    angle += step;
                }
                path.closePath();

                g2.setColor(colorRelleno);
                g2.fill(path);

                if (colorBorde != null) {
                    g2.setColor(colorBorde);
                    g2.setStroke(new BasicStroke(1.0f));
                    g2.draw(path);
                }
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }

    @Override
    public void setVisible(boolean b) {
        if (b) {
            setLocationRelativeTo(null);
        }
        super.setVisible(b);
    }
}
