package Interfaces;

import Dato.ClienteBoxeo;
import Run.BaseDatosYguana;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

/**
 * Interfaz de Informe Rápido de Yguana Boxing Club.
 * Utiliza como fondo "informe_rapido_yguana.png" (2636 x 1472).
 * Muestra a los clientes cuyas cuotas vencen entre 1 y 7 días ordenados de forma
 * estrictamente ascendente (1 -> 7, los más próximos a vencer primero) para alertar
 * al dueño sobre las condiciones de vencimiento inmediato.
 */
public class Interfaz_InformeRapido extends JFrame {

    // Cambiar a true solo si se desea visualizar con color las cajas de los sensores
    private static final boolean MODO_GUIA_SENSORES = false;

    private static final double ORIG_WIDTH = 2636.0;
    private static final double ORIG_HEIGHT = 1472.0;

    private static final int FILAS_POR_PAGINA = 5;
    private static final int COLUMNAS = 9;

    // Colores institucionales y semáforo de urgencia para días 1..7
    private static final Color COLOR_VERDE_OSCURO = new Color(35, 75, 15);
    private static final Color COLOR_VERDE_NEON = new Color(145, 225, 25);
    private static final Color COLOR_VERDE_PAG = new Color(126, 212, 16);
    private static final Color COLOR_PROXIMO_AMBAR = new Color(255, 195, 45);
    private static final Color COLOR_URGENTE_ROJO = new Color(255, 85, 85);
    private static final Color COLOR_TEXTO_FILA = new Color(242, 245, 242);
    private static final Color COLOR_APODO_VACIO = new Color(145, 155, 145);
    private static final Color COLOR_TEXTO_FILTRO = new Color(35, 40, 35);

    // Coordenadas exactas de las 5 barras de filas en informe_rapido_yguana.png (2636 x 1472)
    private static final int[] FILA_Y = { 586, 704, 822, 939, 1057 };
    private static final int[] FILA_H = { 97, 97, 96, 97, 96 };

    // Coordenadas exactas X y Ancho de las 9 columnas centradas bajo cada encabezado:
    // 0:DNI | 1:APELLIDO | 2:NOMBRE | 3:APODO | 4:EDAD | 5:TELÉFONO | 6:FECHA INGRESO | 7:FECHA A VENCER | 8:DÍAS A VENCER
    private static final int[] COL_X = { 283, 517, 736, 957, 1158, 1307, 1603, 1824, 2066 };
    private static final int[] COL_W = { 230, 210, 216, 180, 136, 270, 216, 200, 240 };

    private final JFrame ventanaPadre;
    private Point mouseClickPoint;

    // Controles de ventana
    private JButton btnMinimizar;
    private JButton btnCerrar;

    // Filtros superiores
    private JTextField txtBuscarApellido;
    private JButton btnFiltroRangoDias;
    private JTextField txtBuscarDni;
    private String rangoSeleccionado = "TODOS"; // TODOS (1-7), URGENTE (1-2), PROXIMO (3-4), SEMANAL (5-7)

    // Grilla 5x9 de JTextFields invisibles
    private final JTextField[][] celdasTabla = new JTextField[FILAS_POR_PAGINA][COLUMNAS];

    // Paginación inferior (<, 1, 2, 3, >)
    private JButton btnPagAnterior;
    private JButton btnPag1;
    private JButton btnPag2;
    private JButton btnPag3;
    private JButton btnPagSiguiente;

    // Datos ordenados ascendentemente por días a vencer (1 -> 7)
    private List<ClienteBoxeo> clientesProximos = new ArrayList<>();
    private List<ClienteBoxeo> clientesFiltrados = new ArrayList<>();
    private int paginaActual = 1;

    public Interfaz_InformeRapido() {
        this(null);
    }

    public Interfaz_InformeRapido(JFrame parent) {
        this.ventanaPadre = parent;
        initComponents();
        recargarDatos();
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setSize(ImagenCalidadUtil.obtenerTamanoOptimoVentana());
        setLocationRelativeTo(null);
        setResizable(false);
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 24, 24));

        // ── Cargar imagen aclarada con escalado multipaso sin pixelado ───────
        final java.awt.image.BufferedImage imgFondo = ImagenCalidadUtil.cargarImagenOptimizada(
                "informe_rapido_yguana.png", 0.87);
        JPanel panelFondo = ImagenCalidadUtil.crearPanelFondoNitido(imgFondo, 0.16f);
        panelFondo.setBorder(BorderFactory.createLineBorder(COLOR_VERDE_OSCURO, 2, true));

        // Arrastrar ventana sin marco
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

        // Cambiar página con rueda del ratón
        panelFondo.addMouseWheelListener(e -> {
            if (e.getWheelRotation() > 0) {
                irAPagina(paginaActual + 1);
            } else if (e.getWheelRotation() < 0) {
                irAPagina(paginaActual - 1);
            }
        });

        // ── Botones superiores de ventana [-] y [X] ──────────────────────────
        btnMinimizar = crearBotonInvisible(new Color(255, 255, 0, 100));
        btnMinimizar.addActionListener(e -> setState(JFrame.ICONIFIED));
        panelFondo.add(btnMinimizar);

        btnCerrar = crearBotonInvisible(new Color(255, 0, 0, 100));
        btnCerrar.addActionListener(e -> volverAlPanel());
        panelFondo.add(btnCerrar);

        // ── 3 Filtros superiores invisibles ──────────────────────────────────
        txtBuscarApellido = crearCampoFiltroInvisible(
                new Color(238, 237, 234), new Color(228, 227, 223), 344.0, 72.0);
        agregarListenerFiltro(txtBuscarApellido);
        panelFondo.add(txtBuscarApellido);

        btnFiltroRangoDias = crearBotonFiltroEstado();
        btnFiltroRangoDias.addActionListener(e -> mostrarMenuRangoDias());
        panelFondo.add(btnFiltroRangoDias);

        txtBuscarDni = crearCampoFiltroInvisible(
                new Color(225, 223, 219), new Color(220, 219, 215), 406.0, 72.0);
        agregarListenerFiltro(txtBuscarDni);
        panelFondo.add(txtBuscarDni);

        // ── 45 JTextFields invisibles para las 5 filas x 9 columnas ──────────
        for (int fila = 0; fila < FILAS_POR_PAGINA; fila++) {
            for (int col = 0; col < COLUMNAS; col++) {
                JTextField celda = crearCeldaTablaInvisible();
                celdasTabla[fila][col] = celda;
                panelFondo.add(celda);
            }
        }

        // ── 5 Botones invisibles de paginación (<, 1, 2, 3, >) ───────────────
        btnPagAnterior = crearBotonInvisible(new Color(0, 200, 255, 100));
        btnPagAnterior.addActionListener(e -> irAPagina(paginaActual - 1));
        panelFondo.add(btnPagAnterior);

        btnPag1 = crearBotonNumeroPagina(0);
        btnPag1.addActionListener(e -> irAPagina(obtenerNumeroBotonPagina(0)));
        panelFondo.add(btnPag1);

        btnPag2 = crearBotonNumeroPagina(1);
        btnPag2.addActionListener(e -> irAPagina(obtenerNumeroBotonPagina(1)));
        panelFondo.add(btnPag2);

        btnPag3 = crearBotonNumeroPagina(2);
        btnPag3.addActionListener(e -> irAPagina(obtenerNumeroBotonPagina(2)));
        panelFondo.add(btnPag3);

        btnPagSiguiente = crearBotonInvisible(new Color(0, 200, 255, 100));
        btnPagSiguiente.addActionListener(e -> irAPagina(paginaActual + 1));
        panelFondo.add(btnPagSiguiente);

        // ESC para volver al panel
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

    // ── Creación de componentes invisibles ───────────────────────────────────

    private JTextField crearCeldaTablaInvisible() {
        JTextField txt = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                if (MODO_GUIA_SENSORES) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(new Color(145, 225, 25, 55));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        txt.setOpaque(false);
        txt.setBackground(new Color(0, 0, 0, 0));
        txt.setEditable(false);
        txt.setHorizontalAlignment(JTextField.CENTER);
        txt.setForeground(COLOR_TEXTO_FILA);
        txt.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 2));
        txt.setSelectionColor(new Color(145, 225, 25, 110));
        txt.setSelectedTextColor(Color.BLACK);
        txt.setToolTipText(null);
        return txt;
    }

    private JTextField crearCampoFiltroInvisible(Color colorArriba, Color colorAbajo,
            double anchoOrig, double altoOrig) {
        JTextField txt = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                if (isFocusOwner() || !getText().isEmpty()) {
                    double sx = getWidth() / anchoOrig;
                    double sy = getHeight() / altoOrig;
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int maskX = (int) (65 * sx);
                    int maskW = getWidth() - maskX - (int) (18 * sx);
                    int maskY = (int) (8 * sy);
                    int maskH = getHeight() - (int) (16 * sy);
                    g2.setPaint(new GradientPaint(0, maskY, colorArriba, 0, maskY + maskH, colorAbajo));
                    g2.fillRoundRect(maskX, maskY, Math.max(0, maskW), Math.max(0, maskH), 10, 10);
                    g2.dispose();
                }
                if (MODO_GUIA_SENSORES) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(new Color(0, 180, 255, 80));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        txt.setOpaque(false);
        txt.setBackground(new Color(0, 0, 0, 0));
        txt.setForeground(COLOR_TEXTO_FILTRO);
        txt.setCaretColor(COLOR_VERDE_OSCURO);
        txt.setToolTipText(null);
        txt.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { txt.repaint(); }
            @Override public void focusLost(FocusEvent e) { txt.repaint(); }
        });
        return txt;
    }

    private JButton crearBotonFiltroEstado() {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                if (!"TODOS".equals(rangoSeleccionado)) {
                    double sx = getWidth() / 184.0;
                    double sy = getHeight() / 72.0;
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

                    int maskX = (int) (14 * sx);
                    int maskW = (int) (124 * sx);
                    int maskY = (int) (10 * sy);
                    int maskH = getHeight() - (int) (20 * sy);
                    g2.setPaint(new GradientPaint(
                            0, maskY, new Color(243, 242, 241),
                            0, maskY + maskH, new Color(235, 235, 234)));
                    g2.fillRoundRect(maskX, maskY, maskW, maskH, 8, 8);

                    String textoCorto = switch (rangoSeleccionado) {
                        case "URGENTE" -> "1-2 DÍAS";
                        case "PROXIMO" -> "3-4 DÍAS";
                        case "SEMANAL" -> "5-7 DÍAS";
                        default -> "ESTADO";
                    };
                    Color colorTxt = switch (rangoSeleccionado) {
                        case "URGENTE" -> new Color(195, 35, 35);
                        case "PROXIMO" -> new Color(175, 110, 0);
                        default -> new Color(40, 125, 10);
                    };

                    g2.setColor(colorTxt);
                    int fontSz = Math.max(9, (int) (20 * sy));
                    g2.setFont(new Font("Segoe UI", Font.BOLD, fontSz));
                    FontMetrics fm = g2.getFontMetrics();
                    int tx = maskX + Math.max(2, (maskW - fm.stringWidth(textoCorto)) / 2);
                    int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(textoCorto, tx, ty);
                    g2.dispose();
                }
                if (MODO_GUIA_SENSORES) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(new Color(255, 180, 0, 80));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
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

    private void mostrarMenuRangoDias() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(new Color(22, 26, 22));
        menu.setBorder(BorderFactory.createLineBorder(COLOR_VERDE_NEON, 1));

        String[][] opciones = {
                { "TODOS", "Todos (1 a 7 días)" },
                { "URGENTE", "Urgente (1 a 2 días)" },
                { "PROXIMO", "Próximo (3 a 4 días)" },
                { "SEMANAL", "Semanal (5 a 7 días)" }
        };

        for (String[] op : opciones) {
            final String clave = op[0];
            final String etiqueta = op[1];
            JMenuItem item = new JMenuItem(etiqueta);
            item.setFont(new Font("Segoe UI", Font.BOLD, 12));
            item.setOpaque(true);
            boolean activo = clave.equals(rangoSeleccionado);
            item.setBackground(activo ? COLOR_VERDE_NEON : new Color(22, 26, 22));
            item.setForeground(activo ? Color.BLACK : Color.WHITE);
            item.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
            item.setCursor(new Cursor(Cursor.HAND_CURSOR));
            item.addActionListener(e -> {
                rangoSeleccionado = clave;
                paginaActual = 1;
                aplicarFiltros();
                btnFiltroRangoDias.repaint();
            });
            menu.add(item);
        }

        menu.show(btnFiltroRangoDias, 0, btnFiltroRangoDias.getHeight() + 2);
    }

    private JButton crearBotonNumeroPagina(int slotIdx) {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                int numPag = obtenerNumeroBotonPagina(slotIdx);
                if (paginaActual != 1) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

                    int arc = Math.max(10, getHeight() / 3);
                    boolean esActiva = (numPag == paginaActual);

                    if (esActiva) {
                        g2.setColor(COLOR_VERDE_PAG);
                        g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, arc, arc);
                        g2.setColor(Color.BLACK);
                    } else {
                        g2.setColor(new Color(14, 18, 12));
                        g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, arc, arc);
                        g2.setColor(COLOR_VERDE_PAG);
                        g2.setStroke(new BasicStroke(1.6f));
                        g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, arc, arc);
                        g2.setColor(Color.WHITE);
                    }

                    int fontSz = Math.max(11, (int) (getHeight() * 0.48));
                    g2.setFont(new Font("Segoe UI", Font.BOLD, fontSz));
                    String txt = String.valueOf(numPag);
                    FontMetrics fm = g2.getFontMetrics();
                    int tx = (getWidth() - fm.stringWidth(txt)) / 2;
                    int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(txt, tx, ty);
                    g2.dispose();
                }

                if (MODO_GUIA_SENSORES) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(new Color(200, 0, 255, 80));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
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

    private JButton crearBotonInvisible(Color colorGuia) {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                if (MODO_GUIA_SENSORES) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(colorGuia);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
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

    private void agregarListenerFiltro(JTextField campo) {
        campo.getDocument().addDocumentListener(new DocumentListener() {
            private void cambio() {
                paginaActual = 1;
                aplicarFiltros();
            }

            @Override public void insertUpdate(DocumentEvent e) { cambio(); }
            @Override public void removeUpdate(DocumentEvent e) { cambio(); }
            @Override public void changedUpdate(DocumentEvent e) { cambio(); }
        });
    }

    // ── Posicionamiento proporcional exacto (2636 x 1472) ────────────────────

    private void ajustarPosiciones(int w, int h) {
        double sx = w / ORIG_WIDTH;
        double sy = h / ORIG_HEIGHT;

        // 1. Botones superiores de ventana [-] y [X]
        btnMinimizar.setBounds((int) (2409 * sx), (int) (25 * sy), (int) (89 * sx), (int) (85 * sy));
        btnCerrar.setBounds((int) (2529 * sx), (int) (25 * sy), (int) (88 * sx), (int) (85 * sy));

        // 2. Filtros superiores
        int fontFiltroSize = Math.max(11, (int) (25 * sy));
        Font fontFiltro = new Font("Segoe UI", Font.PLAIN, fontFiltroSize);
        txtBuscarApellido.setFont(fontFiltro);
        txtBuscarDni.setFont(fontFiltro);

        txtBuscarApellido.setBorder(BorderFactory.createEmptyBorder(0, (int) (75 * sx), 0, (int) (18 * sx)));
        txtBuscarDni.setBorder(BorderFactory.createEmptyBorder(0, (int) (76 * sx), 0, (int) (18 * sx)));

        txtBuscarApellido.setBounds((int) (1611 * sx), (int) (305 * sy), (int) (344 * sx), (int) (72 * sy));
        btnFiltroRangoDias.setBounds((int) (1972 * sx), (int) (305 * sy), (int) (184 * sx), (int) (72 * sy));
        txtBuscarDni.setBounds((int) (2177 * sx), (int) (305 * sy), (int) (406 * sx), (int) (72 * sy));

        // 3. Celdas de la tabla (5 filas x 9 columnas)
        int fontCeldaSize = Math.max(11, (int) (28 * sy));
        Font fontCelda = new Font("Segoe UI", Font.BOLD, fontCeldaSize);

        for (int fila = 0; fila < FILAS_POR_PAGINA; fila++) {
            int ry = (int) (FILA_Y[fila] * sy);
            int rh = (int) (FILA_H[fila] * sy);
            for (int col = 0; col < COLUMNAS; col++) {
                int cx = (int) (COL_X[col] * sx);
                int cw = (int) (COL_W[col] * sx);
                JTextField celda = celdasTabla[fila][col];
                celda.setFont(fontCelda);
                celda.setBounds(cx, ry, cw, rh);
            }
        }

        // 4. Botones de paginación inferiores (<, 1, 2, 3, >)
        int py = (int) (1188 * sy);
        int ph = (int) (70 * sy);
        btnPagAnterior.setBounds((int) (1115 * sx), py, (int) (74 * sx), ph);
        btnPag1.setBounds((int) (1198 * sx), py, (int) (74 * sx), ph);
        btnPag2.setBounds((int) (1282 * sx), py, (int) (73 * sx), ph);
        btnPag3.setBounds((int) (1364 * sx), py, (int) (74 * sx), ph);
        btnPagSiguiente.setBounds((int) (1448 * sx), py, (int) (74 * sx), ph);
    }

    // ── Carga de datos (1 a 7 días ascendente), filtrado y paginación ────────

    public final void recargarDatos() {
        // Carga exclusivamente los clientes que vencen entre 1 y 7 días en orden ascendente (1 -> 7)
        clientesProximos = BaseDatosYguana.listarClientesProximosAVencer(1, 7);
        aplicarFiltros();
    }

    private void aplicarFiltros() {
        String qApellido = normalizarTexto(txtBuscarApellido != null ? txtBuscarApellido.getText() : "");
        String qDni = (txtBuscarDni != null ? txtBuscarDni.getText() : "")
                .trim().replace(".", "").replace(" ", "");

        List<ClienteBoxeo> resultado = new ArrayList<>();
        for (ClienteBoxeo c : clientesProximos) {
            long dias = c.getDiasParaVencer();

            if (!qApellido.isEmpty()) {
                String apeNorm = normalizarTexto(c.getApellido());
                String nomCompletoNorm = normalizarTexto(c.getApellido() + " " + c.getNombre());
                if (!apeNorm.contains(qApellido) && !nomCompletoNorm.contains(qApellido)) {
                    continue;
                }
            }

            if (!qDni.isEmpty()) {
                if (c.getDni() == null || !c.getDni().contains(qDni)) {
                    continue;
                }
            }

            boolean pasaRango = switch (rangoSeleccionado) {
                case "URGENTE" -> dias >= 1 && dias <= 2;
                case "PROXIMO" -> dias >= 3 && dias <= 4;
                case "SEMANAL" -> dias >= 5 && dias <= 7;
                default -> dias >= 1 && dias <= 7;
            };
            if (!pasaRango) {
                continue;
            }

            resultado.add(c);
        }

        // El orden ascendente 1 -> 7 ya se conserva desde clientesProximos
        clientesFiltrados = resultado;
        int totalPaginas = obtenerTotalPaginas();
        if (paginaActual > totalPaginas) {
            paginaActual = totalPaginas;
        }
        if (paginaActual < 1) {
            paginaActual = 1;
        }
        renderizarPaginaActual();
    }

    private int obtenerTotalPaginas() {
        if (clientesFiltrados.isEmpty()) {
            return 1;
        }
        return (clientesFiltrados.size() + FILAS_POR_PAGINA - 1) / FILAS_POR_PAGINA;
    }

    private int obtenerNumeroBotonPagina(int slotIdx) {
        int totalPaginas = obtenerTotalPaginas();
        int maxBase = Math.max(1, totalPaginas - 2);
        int base = Math.max(1, Math.min(paginaActual - 1, maxBase));
        return base + slotIdx;
    }

    private void irAPagina(int nuevaPagina) {
        int maxPag = obtenerTotalPaginas();
        if (nuevaPagina < 1 || nuevaPagina > maxPag || nuevaPagina == paginaActual) {
            return;
        }
        paginaActual = nuevaPagina;
        renderizarPaginaActual();
    }

    private void renderizarPaginaActual() {
        int offset = (paginaActual - 1) * FILAS_POR_PAGINA;

        for (int fila = 0; fila < FILAS_POR_PAGINA; fila++) {
            int idxCliente = offset + fila;
            if (idxCliente < clientesFiltrados.size()) {
                ClienteBoxeo c = clientesFiltrados.get(idxCliente);
                String apodoTxt = (c.getApodo() != null && !c.getApodo().isBlank()) ? c.getApodo() : "—";
                long dias = c.getDiasParaVencer();

                celdasTabla[fila][0].setText(c.getDni());
                celdasTabla[fila][1].setText(c.getApellido());
                celdasTabla[fila][2].setText(c.getNombre());
                celdasTabla[fila][3].setText(apodoTxt);
                celdasTabla[fila][4].setText(String.valueOf(c.getEdad()));
                celdasTabla[fila][5].setText(c.getTelefono());
                celdasTabla[fila][6].setText(c.getFechaIngresoFormateada());
                celdasTabla[fila][7].setText(c.getFechaVencimientoFormateada());
                celdasTabla[fila][8].setText(String.valueOf(dias));

                celdasTabla[fila][3].setForeground("—".equals(apodoTxt) ? COLOR_APODO_VACIO : COLOR_TEXTO_FILA);

                Color colorDias;
                if (dias <= 2) {
                    colorDias = COLOR_URGENTE_ROJO;
                } else if (dias <= 4) {
                    colorDias = COLOR_PROXIMO_AMBAR;
                } else {
                    colorDias = COLOR_VERDE_NEON;
                }
                celdasTabla[fila][8].setForeground(colorDias);

                for (int col = 0; col < COLUMNAS; col++) {
                    celdasTabla[fila][col].setCaretPosition(0);
                }
            } else {
                for (int col = 0; col < COLUMNAS; col++) {
                    celdasTabla[fila][col].setText("");
                }
            }
        }

        if (btnPag1 != null) {
            btnPag1.repaint();
            btnPag2.repaint();
            btnPag3.repaint();
        }
        repaint();
    }

    private static String normalizarTexto(String s) {
        if (s == null) return "";
        String norm = Normalizer.normalize(s.trim().toLowerCase(), Normalizer.Form.NFD);
        return norm.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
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
            recargarDatos();
            setLocationRelativeTo(null);
        }
        super.setVisible(b);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            BaseDatosYguana.inicializar();
            new Interfaz_InformeRapido().setVisible(true);
        });
    }
}
