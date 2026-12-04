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
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

/**
 * Interfaz de Informe General de Yguana Boxing Club.
 * Utiliza como fondo "informe_general_yguana.jpg" (2752 x 1536) con:
 * - 5 filas x 9 JTextFields invisibles alineados exactamente bajo cada columna
 * de la imagen.
 * - Filtros invisibles en tiempo real por Apellido, Estado (AL DÍA / POR VENCER
 * / VENCIDO) y DNI.
 * - Botones invisibles de paginación (<, 1, 2, 3, >) + soporte de rueda del
 * ratón.
 * - Botones invisibles de minimizar [-] y cerrar [X] integrados con el diseño.
 */
public class Interfaz_InformeGeneral extends JFrame {

    // Cambiar a true únicamente si se desea visualizar con color las cajas de los
    // sensores
    private static final boolean MODO_GUIA_SENSORES = false;

    private static final double ORIG_WIDTH = 2752.0;
    private static final double ORIG_HEIGHT = 1536.0;

    private static final int FILAS_POR_PAGINA = 5;
    private static final int COLUMNAS = 9;

    // Colores institucionales para datos y estados sobre las barras oscuras
    private static final Color COLOR_VERDE_OSCURO = new Color(35, 75, 15);
    private static final Color COLOR_VERDE_NEON = new Color(145, 225, 25);
    private static final Color COLOR_VERDE_PAG = new Color(126, 212, 16);
    private static final Color COLOR_POR_VENCER = new Color(255, 195, 45);
    private static final Color COLOR_VENCIDO = new Color(255, 85, 85);
    private static final Color COLOR_TEXTO_FILA = new Color(242, 245, 242);
    private static final Color COLOR_APODO_VACIO = new Color(145, 155, 145);
    private static final Color COLOR_TEXTO_FILTRO = new Color(35, 40, 35);

    // Coordenadas exactas de las 5 barras de filas en la imagen (2752 x 1536)
    private static final int[] FILA_Y = { 611, 734, 858, 980, 1103 };
    private static final int[] FILA_H = { 102, 102, 100, 101, 101 };

    // Coordenadas exactas X y Ancho de las 9 columnas centradas bajo cada
    // encabezado:
    // 0:DNI | 1:APELLIDO | 2:NOMBRE | 3:APODO | 4:EDAD | 5:TELÉFONO | 6:FECHA
    // INGRESO | 7:FECHA A VENCER | 8:ESTADO
    private static final int[] COL_X = { 295, 540, 768, 998, 1210, 1366, 1676, 1904, 2120 };
    private static final int[] COL_W = { 240, 220, 224, 190, 140, 280, 224, 208, 220 };

    private JFrame ventanaPadre;
    private Point mouseClickPoint;

    // Controles de ventana
    private JButton btnMinimizar;
    private JButton btnCerrar;

    // Filtros superiores
    private JTextField txtBuscarApellido;
    private JButton btnFiltroEstado;
    private JTextField txtBuscarDni;
    private String estadoSeleccionado = "TODOS";

    // Grilla 5x9 de JTextFields invisibles sobre la tabla de la imagen
    private final JTextField[][] celdasTabla = new JTextField[FILAS_POR_PAGINA][COLUMNAS];

    // Paginación inferior
    private JButton btnPagAnterior;
    private JButton btnPag1;
    private JButton btnPag2;
    private JButton btnPag3;
    private JButton btnPagSiguiente;

    // Datos en memoria para filtrado instantáneo
    private List<ClienteBoxeo> todosLosClientes = new ArrayList<>();
    private List<ClienteBoxeo> clientesFiltrados = new ArrayList<>();
    private int paginaActual = 1;

    public Interfaz_InformeGeneral() {
        this(null);
    }

    public Interfaz_InformeGeneral(JFrame parent) {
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

        // ── Cargar imagen 2.7K aclarada con escalado multipaso sin pixelado ──
        final java.awt.image.BufferedImage imgFondo = ImagenCalidadUtil.cargarImagenOptimizada(
                "informe_general_yguana.jpg", 0.87);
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

        // Cambiar de página suavemente con la rueda del mouse sobre la tabla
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
        // 1. Filtro Buscar Apellido
        txtBuscarApellido = crearCampoFiltroInvisible(
                new Color(238, 237, 234), new Color(228, 227, 223), 360.0, 75.0);
        agregarListenerFiltro(txtBuscarApellido);
        panelFondo.add(txtBuscarApellido);

        // 2. Filtro desplegable ESTADO
        btnFiltroEstado = crearBotonFiltroEstado();
        btnFiltroEstado.addActionListener(e -> mostrarMenuEstado());
        panelFondo.add(btnFiltroEstado);

        // 3. Filtro Buscar DNI
        txtBuscarDni = crearCampoFiltroInvisible(
                new Color(225, 223, 219), new Color(220, 219, 215), 425.0, 75.0);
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

        // Tecla ESC para volver al panel de gestión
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
                    // Cubre el texto guía ("Buscar apellido..." / "Buscar DNI...") respetando la
                    // lupa izquierda
                    int maskX = (int) (68 * sx);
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

    private JButton crearBotonFiltroEstado() {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                if (!"TODOS".equals(estadoSeleccionado)) {
                    double sx = getWidth() / 194.0;
                    double sy = getHeight() / 75.0;
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

                    // Cubre la palabra "ESTADO" conservando intacta la flecha desplegable '▾'
                    // derecha
                    int maskX = (int) (14 * sx);
                    int maskW = (int) (130 * sx);
                    int maskY = (int) (10 * sy);
                    int maskH = getHeight() - (int) (20 * sy);
                    g2.setPaint(new GradientPaint(
                            0, maskY, new Color(243, 242, 241),
                            0, maskY + maskH, new Color(235, 235, 234)));
                    g2.fillRoundRect(maskX, maskY, maskW, maskH, 8, 8);

                    Color colorTxt = switch (estadoSeleccionado) {
                        case "AL DÍA" -> new Color(40, 125, 10);
                        case "POR VENCER" -> new Color(175, 110, 0);
                        case "VENCIDO" -> new Color(195, 35, 35);
                        default -> COLOR_TEXTO_FILTRO;
                    };
                    g2.setColor(colorTxt);
                    int fontSz = Math.max(9, (int) (21 * sy));
                    g2.setFont(new Font("Segoe UI", Font.BOLD, fontSz));
                    FontMetrics fm = g2.getFontMetrics();
                    int tx = maskX + Math.max(2, (maskW - fm.stringWidth(estadoSeleccionado)) / 2);
                    int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(estadoSeleccionado, tx, ty);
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

    private void mostrarMenuEstado() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(new Color(22, 26, 22));
        menu.setBorder(BorderFactory.createLineBorder(COLOR_VERDE_NEON, 1));

        String[][] opciones = {
                { "TODOS", "ESTADO (Todos)" },
                { "AL DÍA", "AL DÍA" },
                { "POR VENCER", "POR VENCER" },
                { "VENCIDO", "VENCIDO" }
        };

        for (String[] op : opciones) {
            final String clave = op[0];
            final String etiqueta = op[1];
            JMenuItem item = new JMenuItem(etiqueta);
            item.setFont(new Font("Segoe UI", Font.BOLD, 12));
            item.setOpaque(true);
            boolean activo = clave.equals(estadoSeleccionado);
            item.setBackground(activo ? COLOR_VERDE_NEON : new Color(22, 26, 22));
            item.setForeground(activo ? Color.BLACK : Color.WHITE);
            item.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
            item.setCursor(new Cursor(Cursor.HAND_CURSOR));
            item.addActionListener(e -> {
                estadoSeleccionado = clave;
                paginaActual = 1;
                aplicarFiltros();
                btnFiltroEstado.repaint();
            });
            menu.add(item);
        }

        menu.show(btnFiltroEstado, 0, btnFiltroEstado.getHeight() + 2);
    }

    /**
     * Crea uno de los 3 botones numéricos de paginación (slots 0, 1, 2).
     * Cuando estamos en la página 1 inicial, permanece 100% transparente para
     * mostrar
     * intacto el arte original de la imagen; al cambiar a páginas 2, 3, etc.,
     * resalta
     * dinámicamente en verde el número de página activo.
     */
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

            @Override
            public void insertUpdate(DocumentEvent e) {
                cambio();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                cambio();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                cambio();
            }
        });
    }

    // ── Posicionamiento proporcional exacto (2752 x 1536) ────────────────────

    private void ajustarPosiciones(int w, int h) {
        double sx = w / ORIG_WIDTH;
        double sy = h / ORIG_HEIGHT;

        // 1. Botones de control de ventana (arriba a la derecha)
        btnMinimizar.setBounds((int) (2515 * sx), (int) (26 * sy), (int) (93 * sx), (int) (89 * sy));
        btnCerrar.setBounds((int) (2640 * sx), (int) (26 * sy), (int) (92 * sx), (int) (89 * sy));

        // 2. Filtros superiores
        int fontFiltroSize = Math.max(11, (int) (26 * sy));
        Font fontFiltro = new Font("Segoe UI", Font.PLAIN, fontFiltroSize);
        txtBuscarApellido.setFont(fontFiltro);
        txtBuscarDni.setFont(fontFiltro);

        txtBuscarApellido.setBorder(BorderFactory.createEmptyBorder(0, (int) (78 * sx), 0, (int) (18 * sx)));
        txtBuscarDni.setBorder(BorderFactory.createEmptyBorder(0, (int) (80 * sx), 0, (int) (18 * sx)));

        txtBuscarApellido.setBounds((int) (1682 * sx), (int) (318 * sy), (int) (360 * sx), (int) (75 * sy));
        btnFiltroEstado.setBounds((int) (2058 * sx), (int) (318 * sy), (int) (194 * sx), (int) (75 * sy));
        txtBuscarDni.setBounds((int) (2272 * sx), (int) (318 * sy), (int) (425 * sx), (int) (75 * sy));

        // 3. Celdas de la tabla (5 filas x 9 columnas)
        int fontCeldaSize = Math.max(11, (int) (29 * sy));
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
        int py = (int) (1240 * sy);
        int ph = (int) (75 * sy);
        btnPagAnterior.setBounds((int) (1164 * sx), py, (int) (77 * sx), ph);
        btnPag1.setBounds((int) (1251 * sx), py, (int) (77 * sx), ph);
        btnPag2.setBounds((int) (1337 * sx), py, (int) (79 * sx), ph);
        btnPag3.setBounds((int) (1423 * sx), py, (int) (80 * sx), ph);
        btnPagSiguiente.setBounds((int) (1511 * sx), py, (int) (79 * sx), ph);
    }

    // ── Carga de datos, filtrado y paginación ────────────────────────────────

    public final void recargarDatos() {
        todosLosClientes = BaseDatosYguana.listarClientesActivos();
        aplicarFiltros();
    }

    private void aplicarFiltros() {
        String qApellido = normalizarTexto(txtBuscarApellido != null ? txtBuscarApellido.getText() : "");
        String qDni = (txtBuscarDni != null ? txtBuscarDni.getText() : "")
                .trim().replace(".", "").replace(" ", "");

        List<ClienteBoxeo> resultado = new ArrayList<>();
        for (ClienteBoxeo c : todosLosClientes) {
            // Filtro por Apellido (tolera acentos y mayúsculas/minúsculas)
            if (!qApellido.isEmpty()) {
                String apeNorm = normalizarTexto(c.getApellido());
                String nomCompletoNorm = normalizarTexto(c.getApellido() + " " + c.getNombre());
                if (!apeNorm.contains(qApellido) && !nomCompletoNorm.contains(qApellido)) {
                    continue;
                }
            }

            // Filtro por DNI
            if (!qDni.isEmpty()) {
                if (c.getDni() == null || !c.getDni().contains(qDni)) {
                    continue;
                }
            }

            // Filtro por Estado
            if (!"TODOS".equals(estadoSeleccionado)) {
                if (!estadoSeleccionado.equalsIgnoreCase(c.getEstadoCuota())) {
                    continue;
                }
            }

            resultado.add(c);
        }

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
                String estado = c.getEstadoCuota();

                celdasTabla[fila][0].setText(c.getDni());
                celdasTabla[fila][1].setText(c.getApellido());
                celdasTabla[fila][2].setText(c.getNombre());
                celdasTabla[fila][3].setText(apodoTxt);
                celdasTabla[fila][4].setText(String.valueOf(c.getEdad()));
                celdasTabla[fila][5].setText(c.getTelefono());
                celdasTabla[fila][6].setText(c.getFechaIngresoFormateada());
                celdasTabla[fila][7].setText(c.getFechaVencimientoFormateada());
                celdasTabla[fila][8].setText(estado);

                // Colores específicos para Apodo vacío y Estado de cuota
                celdasTabla[fila][3].setForeground("—".equals(apodoTxt) ? COLOR_APODO_VACIO : COLOR_TEXTO_FILA);

                Color colorEstado = switch (estado) {
                    case "AL DÍA" -> COLOR_VERDE_NEON;
                    case "POR VENCER" -> COLOR_POR_VENCER;
                    case "VENCIDO" -> COLOR_VENCIDO;
                    default -> COLOR_TEXTO_FILA;
                };
                celdasTabla[fila][8].setForeground(colorEstado);

                // Posicionar cursor al inicio para que textos largos muestren el comienzo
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
            new Interfaz_InformeGeneral().setVisible(true);
        });
    }
}
