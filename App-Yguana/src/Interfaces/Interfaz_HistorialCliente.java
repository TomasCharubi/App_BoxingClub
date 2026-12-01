package Interfaces;

import Run.DatabaseManager;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Historial de acciones del cliente: alquileres y solicitudes de carnet.
 * (Reembolsos deshabilitados temporalmente — comentados, posible uso futuro)
 *
 * Fondo: jpg_admin_2.png (1535×1024), ventana: 1200×750.
 * La tabla y filtros se superponen sobre la zona interior de la imagen.
 */
public class Interfaz_HistorialCliente extends JFrame {

    private static final Color AZUL_OSCURO = new Color(10, 31, 66);
    private static final Color COLOR_PRIMARIO = new Color(114, 16, 16);
    private static final Color FILA_PAR = new Color(255, 255, 255);
    private static final Color FILA_IMPAR = new Color(242, 246, 252);
    private static final Color TEXTO_TABLA = new Color(30, 40, 70);
    private static final Color VERDE_ACTIVO = new Color(22, 163, 74);
    private static final Color ORO_PENDIENTE = new Color(217, 119, 6);
    private static final Color ROJO_RECHAZADO = new Color(220, 38, 38);
    private static final Color GRIS_CANCELADO = new Color(100, 116, 139);

    private final String dniCliente;
    private final JFrame ventanaPadre;

    private List<Object[]> datosAcciones;
    private DefaultTableModel modeloTabla;
    private JTable tabla;
    private JLabel lblTotal;

    // Filtros activos
    private String filtroTipoActual = "Todas las acciones";
    private String filtroEstadoActual = "Todos los estados";
    private int filtroMesesActual = -1;

    public Interfaz_HistorialCliente(String dni, JFrame parent) {
        this.dniCliente = (dni != null && !dni.isBlank()) ? dni : "00000000";
        this.ventanaPadre = parent;
        initComponents();
    }

    // ══════════════════════════════════════════════════════════════════════════
    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setSize(1200, 750);
        setLocationRelativeTo(null);

        final Image imgFondo = cargarImagen("/Imagenes/jpg_admin_2.png");

        // ── Panel raíz con imagen de fondo ────────────────────────────────────
        JPanel panelRaiz = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                if (imgFondo != null) {
                    g2.drawImage(imgFondo, 0, 0, getWidth(), getHeight(), this);
                } else {
                    g2.setColor(new Color(240, 244, 250));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };
        panelRaiz.setBorder(BorderFactory.createLineBorder(new Color(80, 10, 10), 2));

        // ── Botones control ventana ────────────────────────────────────────────
        JButton btnMin = crearBtnControl("—", 1105, 10);
        btnMin.addActionListener(e -> setState(JFrame.ICONIFIED));
        panelRaiz.add(btnMin);

        JButton btnX = crearBtnControl("X", 1155, 10);
        btnX.addActionListener(e -> volver());
        panelRaiz.add(btnX);

        // ── Título sobre la imagen (encima del icono/zona de título) ──────────
        JLabel lblTitulo = new JLabel("HISTORIAL DE ACCIONES");
        lblTitulo.setFont(new Font("Arial", Font.BOLD, 24));
        lblTitulo.setForeground(AZUL_OSCURO);
        lblTitulo.setBounds(160, 148, 420, 34);
        panelRaiz.add(lblTitulo);

        JLabel lblSub = new JLabel("Consultá el estado de tus alquileres y solicitudes de carnet.");
        lblSub.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblSub.setForeground(new Color(90, 100, 120));
        lblSub.setBounds(160, 183, 520, 20);
        panelRaiz.add(lblSub);

        // ── Filtros en la zona DERECHA del header, 2 filas ───────────────────
        // Fila 1 (y=148): Acción
        // Fila 2 (y=183): Período + Estado en horizontal (la par)
        int filtX = 675;
        int filtFila1 = 148;
        int filtFila2 = 183;

        // Fila 1: Acción
        JLabel lblFiltroTipo = new JLabel("Acción:");
        lblFiltroTipo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblFiltroTipo.setForeground(AZUL_OSCURO);
        lblFiltroTipo.setBounds(filtX, filtFila1, 55, 28);
        panelRaiz.add(lblFiltroTipo);

        String[] opcionesTipo = { "Todas las acciones", "Alquiler de Espacio", "Renovación de Carnet"
                // "Solicitud de Reembolso" ← deshabilitado temporalmente
        };
        JComboBox<String> cbTipo = new JComboBox<>(opcionesTipo);
        cbTipo.setBounds(filtX + 62, filtFila1, 230, 28);
        estilizarCombo(cbTipo);
        cbTipo.addActionListener(e -> {
            filtroTipoActual = (String) cbTipo.getSelectedItem();
            aplicarFiltros();
        });
        panelRaiz.add(cbTipo);

        // Fila 2: Período y Estado en horizontal
        JLabel lblFiltroPeriodo = new JLabel("Período:");
        lblFiltroPeriodo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblFiltroPeriodo.setForeground(AZUL_OSCURO);
        lblFiltroPeriodo.setBounds(filtX, filtFila2, 58, 28);
        panelRaiz.add(lblFiltroPeriodo);

        String[] opcionesPeriodo = { "Todos los períodos", "Última semana", "Último mes", "Últimos 3 meses",
                "Último año" };
        JComboBox<String> cbPeriodo = new JComboBox<>(opcionesPeriodo);
        cbPeriodo.setBounds(filtX + 62, filtFila2, 160, 28);
        estilizarCombo(cbPeriodo);
        cbPeriodo.addActionListener(e -> {
            switch (cbPeriodo.getSelectedIndex()) {
                case 1:
                    filtroMesesActual = -7;
                    break;
                case 2:
                    filtroMesesActual = 1;
                    break;
                case 3:
                    filtroMesesActual = 3;
                    break;
                case 4:
                    filtroMesesActual = 12;
                    break;
                default:
                    filtroMesesActual = -1;
                    break;
            }
            aplicarFiltros();
        });
        panelRaiz.add(cbPeriodo);

        JLabel lblFiltroEstado = new JLabel("Estado:");
        lblFiltroEstado.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblFiltroEstado.setForeground(AZUL_OSCURO);
        lblFiltroEstado.setBounds(filtX + 238, filtFila2, 52, 28);
        panelRaiz.add(lblFiltroEstado);

        String[] opcionesEstado = { "Todos los estados", "Pendiente", "Aprobado", "Cancelado", "Rechazado" };
        JComboBox<String> cbEstado = new JComboBox<>(opcionesEstado);
        cbEstado.setBounds(filtX + 293, filtFila2, 155, 28);
        estilizarCombo(cbEstado);
        cbEstado.addActionListener(e -> {
            filtroEstadoActual = (String) cbEstado.getSelectedItem();
            aplicarFiltros();
        });
        panelRaiz.add(cbEstado);
        cbPeriodo.addActionListener(e -> {
            switch (cbPeriodo.getSelectedIndex()) {
                case 1:
                    filtroMesesActual = -7;
                    break;
                case 2:
                    filtroMesesActual = 1;
                    break;
                case 3:
                    filtroMesesActual = 3;
                    break;
                case 4:
                    filtroMesesActual = 12;
                    break;
                default:
                    filtroMesesActual = -1;
                    break;
            }
            aplicarFiltros();
        });
        panelRaiz.add(cbPeriodo);

        // ── Panel que cubre la zona interior de la imagen con la tabla ────────
        // La barra azul de la imagen (headers) está a Y≈237 (escala 750/1024).
        // El panel empieza desde ese Y e incluye el JTableHeader dentro del
        // JScrollPane.
        int tablaY = 237; // Empieza donde está la barra azul de la imagen (la cubre)
        int tablaH = 450; // Alto total: header 36 + filas 414
        int tablaX = 36;
        int tablaW = 1128;

        // Panel que tapa la zona central de la imagen (header + filas)
        JPanel panelTapaCentro = new JPanel(new BorderLayout());
        panelTapaCentro.setBounds(tablaX, tablaY, tablaW, tablaH);
        panelTapaCentro.setBackground(Color.WHITE);
        panelTapaCentro.setBorder(BorderFactory.createLineBorder(new Color(200, 215, 235), 1));

        // ── Tabla ─────────────────────────────────────────────────────────────
        String[] columnas = {
                "# ID", "FECHA Y HORA", "TRÁMITE / ACCIÓN", "DETALLE DEL SERVICIO",
                "MONTO", "MÉTODO DE PAGO", "ESTADO"
        };
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        tabla = new JTable(modeloTabla) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int col) {
                Component c = super.prepareRenderer(renderer, row, col);
                if (!isRowSelected(row)) {
                    c.setBackground(row % 2 == 0 ? FILA_PAR : FILA_IMPAR);
                } else {
                    c.setBackground(new Color(195, 215, 245));
                }
                c.setForeground(TEXTO_TABLA);
                return c;
            }
        };

        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tabla.setRowHeight(32);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setShowVerticalLines(false);
        tabla.setGridColor(new Color(225, 230, 242));
        tabla.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabla.getTableHeader().setBackground(AZUL_OSCURO);
        tabla.getTableHeader().setForeground(Color.WHITE);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getTableHeader().setPreferredSize(new Dimension(0, 36));

        // Renderizador centrado para todas las columnas
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < tabla.getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setCellRenderer(center);
        }

        // Pastilla / Badge visual para la columna ESTADO (6)
        tabla.getColumnModel().getColumn(6).setCellRenderer(new BadgeRenderer());

        // Anchos de columna
        tabla.getColumnModel().getColumn(0).setPreferredWidth(50);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(130);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(155);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(310);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(90);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(140);
        tabla.getColumnModel().getColumn(6).setPreferredWidth(115);

        // Doble clic → comprobante
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2)
                    abrirComprobante();
            }
        });

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        panelTapaCentro.add(scroll, BorderLayout.CENTER);
        panelRaiz.add(panelTapaCentro);

        // ── Pie: total + botones ───────────────────────────────────────────────
        JPanel panelPie = new JPanel(null);
        panelPie.setBounds(tablaX, tablaY + tablaH + 4, tablaW, 42);
        panelPie.setOpaque(false);

        lblTotal = new JLabel("  Cargando acciones...");
        lblTotal.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTotal.setForeground(AZUL_OSCURO);
        lblTotal.setBounds(0, 4, 450, 30);
        panelPie.add(lblTotal);

        JButton btnComprobante = crearBotonAccion("Ver Comprobante");
        btnComprobante.setBounds(tablaW - 350, 4, 180, 32);
        btnComprobante.addActionListener(e -> abrirComprobante());
        panelPie.add(btnComprobante);

        JButton btnVolver = crearBotonSecundario("VOLVER");
        btnVolver.setBounds(tablaW - 158, 4, 100, 32);
        btnVolver.addActionListener(e -> volver());
        panelPie.add(btnVolver);

        panelRaiz.add(panelPie);

        setContentPane(panelRaiz);
        cargarDatos();
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Lógica de datos
    // ══════════════════════════════════════════════════════════════════════════

    private void cargarDatos() {
        datosAcciones = DatabaseManager.getAccionesPorCliente(dniCliente);
        aplicarFiltros();
    }

    private void aplicarFiltros() {
        if (modeloTabla == null)
            return;
        modeloTabla.setRowCount(0);

        if (datosAcciones == null || datosAcciones.isEmpty()) {
            if (lblTotal != null)
                lblTotal.setText("  No se registraron acciones para tu cuenta.");
            return;
        }

        DateTimeFormatter fmtDia = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        LocalDate hoy = LocalDate.now();
        int mostrados = 0;

        for (Object[] row : datosAcciones) {
            String accion = String.valueOf(row[2]);
            String estado = String.valueOf(row[6]);
            String fecha = String.valueOf(row[1]);

            // ── Filtro tipo ───────────────────────────────────────────────────
            if (!"Todas las acciones".equalsIgnoreCase(filtroTipoActual)) {
                if (!accion.toLowerCase().contains(filtroTipoActual.toLowerCase()))
                    continue;
            }

            // ── Reembolsos deshabilitados para cliente ────────────────────────
            // if (accion.toLowerCase().contains("reembolso")) continue; // ← descomentar
            // para ocultar siempre reembolsos

            // ── Filtro estado ─────────────────────────────────────────────────
            if (!"Todos los estados".equalsIgnoreCase(filtroEstadoActual)) {
                if (!estado.equalsIgnoreCase(filtroEstadoActual))
                    continue;
            }

            // ── Filtro período ────────────────────────────────────────────────
            if (filtroMesesActual != -1) {
                try {
                    String fStr = fecha.trim().length() >= 10 ? fecha.trim().substring(0, 10) : fecha.trim();
                    LocalDate f = LocalDate.parse(fStr, fmtDia);
                    if (filtroMesesActual == -7) {
                        if (f.isBefore(hoy.minusDays(7)))
                            continue;
                    } else {
                        if (f.isBefore(hoy.minusMonths(filtroMesesActual)))
                            continue;
                    }
                } catch (Exception ignored) {
                }
            }

            int id = Integer.parseInt(row[0].toString());
            String detalle = String.valueOf(row[3]);
            int monto = Integer.parseInt(row[4].toString());
            String montoStr = (monto > 0) ? ("$" + String.format("%,d", monto).replace(",", ".")) : "—";
            String metodo = String.valueOf(row[5]);

            modeloTabla.addRow(new Object[] { id, fecha, accion, detalle, montoStr, metodo, estado });
            mostrados++;
        }

        if (lblTotal != null) {
            lblTotal.setText("  Total de acciones: " + mostrados + " (de " + datosAcciones.size() + ")");
        }
    }

    private void abrirComprobante() {
        int row = tabla.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this,
                    "Seleccioná una fila para ver su comprobante.",
                    "Sin selección", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String accion = String.valueOf(modeloTabla.getValueAt(row, 2));
        String detalle = String.valueOf(modeloTabla.getValueAt(row, 3));
        String fecha = String.valueOf(modeloTabla.getValueAt(row, 1));
        String metodo = String.valueOf(modeloTabla.getValueAt(row, 5));

        if (accion.toLowerCase().contains("alquiler")) {
            String espacio = detalle;
            String horario = "";
            String fechaTurno = fecha;

            Object idSel = modeloTabla.getValueAt(row, 0);
            Integer claveTurno = null;
            if (datosAcciones != null && idSel != null) {
                for (Object[] d : datosAcciones) {
                    if (d != null && d.length > 7 && String.valueOf(d[0]).equals(String.valueOf(idSel))) {
                        if (d[7] instanceof Integer) {
                            claveTurno = (Integer) d[7];
                        }
                        break;
                    }
                }
            }

            if (claveTurno != null) {
                String[] info = DatabaseManager.obtenerHorarioYFechaTurno(claveTurno);
                if (info != null) {
                    horario = info[0];
                    fechaTurno = info[1];
                    if (info[2] != null && !info[2].isBlank()) {
                        espacio = info[2];
                    }
                }
            }

            if (horario.isEmpty() || horario.contains("/")) {
                if (detalle.contains("(") && detalle.contains(")")) {
                    espacio = detalle.substring(0, detalle.indexOf("(")).trim();
                    String adentro = detalle.substring(detalle.indexOf("(") + 1, detalle.indexOf(")")).trim();
                    if (adentro.contains(":")) {
                        horario = adentro;
                    }
                }
                if (detalle.contains(" - ")) {
                    String despues = detalle.substring(detalle.lastIndexOf(" - ") + 3).trim();
                    if (despues.length() >= 8 && despues.contains("/")) {
                        fechaTurno = despues;
                    }
                }
            }

            if (fechaTurno.length() > 10)
                fechaTurno = fechaTurno.substring(0, 10);

            new TicketAlquiler(this, espacio, horario, fechaTurno, metodo, dniCliente).setVisible(true);

            /*
             * ── Bloque reembolso deshabilitado temporalmente ─────────────────────
             * } else if (accion.toLowerCase().contains("reembolso")) {
             * String espacio = detalle;
             * String horario = "—";
             * if (detalle.contains("(") && detalle.contains(")")) {
             * espacio = detalle.substring(0, detalle.indexOf("(")).trim();
             * horario = detalle.substring(detalle.indexOf("(") + 1,
             * detalle.indexOf(")")).trim();
             * }
             * new TicketRembolso(this, espacio, horario, fecha, metodo,
             * dniCliente).setVisible(true);
             * ───────────────────────────────────────────────────────────────────────
             */

        } else {
            // Carnet / Cuota — comprobante simple
            String monto = String.valueOf(modeloTabla.getValueAt(row, 4));
            String estado = String.valueOf(modeloTabla.getValueAt(row, 6));
            JOptionPane.showMessageDialog(this,
                    "<html><b>Comprobante de Trámite:</b> " + accion + "<br><br>"
                            + "<b>Titular:</b> DNI " + dniCliente + "<br>"
                            + "<b>Detalle:</b> " + detalle + "<br>"
                            + "<b>Fecha:</b> " + fecha + "<br>"
                            + "<b>Monto:</b> " + monto + "<br>"
                            + "<b>Método:</b> " + metodo + "<br>"
                            + "<b>Estado:</b> " + estado + "</html>",
                    "Detalle de Trámite", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void volver() {
        dispose();
        if (ventanaPadre != null) {
            ventanaPadre.setLocationRelativeTo(null);
            ventanaPadre.setVisible(true);
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Helpers de UI
    // ══════════════════════════════════════════════════════════════════════════

    private JButton crearBtnControl(String texto, int x, int y) {
        boolean esMin = texto != null && (texto.contains("—") || texto.contains("-") || texto.contains("–"));
        return esMin ? BotonVentana.crearMinimizar(x, y) : BotonVentana.crearCerrar(x, y);
    }

    private JButton crearBotonAccion(String texto) {
        JButton btn = new JButton(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isPressed() ? COLOR_PRIMARIO.darker()
                        : getModel().isRollover() ? new Color(145, 22, 22) : COLOR_PRIMARIO);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton crearBotonSecundario(String texto) {
        JButton btn = new JButton(texto);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(new Color(60, 70, 90));
        btn.setBackground(new Color(230, 235, 245));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void estilizarCombo(JComboBox<String> combo) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        combo.setBackground(Color.WHITE);
        combo.setForeground(AZUL_OSCURO);
        combo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object val,
                    int idx, boolean sel, boolean focus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, val, idx, sel, focus);
                lbl.setBackground(sel ? COLOR_PRIMARIO : Color.WHITE);
                lbl.setForeground(sel ? Color.WHITE : AZUL_OSCURO);
                lbl.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
                return lbl;
            }
        });
    }

    private Image cargarImagen(String ruta) {
        try {
            return new ImageIcon(getClass().getResource(ruta)).getImage();
        } catch (Exception e) {
            System.err.println("No se pudo cargar imagen: " + ruta);
            return null;
        }
    }

    @Override
    public void setVisible(boolean b) {
        if (b) {
            cargarDatos();
            setLocationRelativeTo(null);
        }
        super.setVisible(b);
    }
}
