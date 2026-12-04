package Interfaces;

import Dato.EstadisticaMensual;
import Run.BaseDatosYguana;
import Run.EstadisticasYguana;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

/**
 * Interfaz de Estadísticas de Yguana Boxing Club.
 * Utiliza como fondo "estadisticas_yguana.jpg" (2688 x 1512), borrando los datos
 * de ejemplo que trae la imagen y reemplazándolos por los datos reales:
 * - 4 tarjetas del mes elegido: recaudación, socios activos, cuotas vencidas y
 * nuevos socios.
 * - Tabla por mes/período (del mes elegido hacia atrás) con paginación.
 * - Filtros MES y AÑO.
 */
public class Interfaz_Estadisticas extends JFrame {

    // Cambiar a true solo si se desea visualizar con color las cajas de los sensores
    private static final boolean MODO_GUIA_SENSORES = false;

    private static final double ORIG_WIDTH = 2688.0;
    private static final double ORIG_HEIGHT = 1512.0;

    private static final int FILAS_POR_PAGINA = 5;
    private static final int COLUMNAS = 6;

    private static final Color COLOR_VERDE_OSCURO = new Color(35, 75, 15);
    private static final Color COLOR_VERDE_NEON = new Color(145, 225, 25);
    private static final Color COLOR_VERDE_PAG = new Color(126, 212, 16);
    private static final Color COLOR_AMBAR = new Color(255, 195, 45);
    private static final Color COLOR_ROJO = new Color(255, 85, 85);
    private static final Color COLOR_TEXTO = new Color(242, 245, 242);
    private static final Color COLOR_TEXTO_FILTRO = new Color(232, 238, 226);

    private static final String[] MESES = { "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio",
            "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre" };

    // Filas de la tabla (bandas de 5 meses) y columnas, medidas sobre 2688 x 1512
    private static final int[] FILA_Y = { 924, 992, 1061, 1128, 1195 };
    private static final int[] FILA_H = { 63, 64, 62, 62, 62 };
    // 0:MES/PERÍODO | 1:RECAUDACIÓN | 2:SOCIOS ACTIVOS | 3:NUEVOS SOCIOS | 4:CUOTAS VENCIDAS | 5:RENDIMIENTO
    private static final int[] COL_X = { 175, 466, 757, 1048, 1338, 1630 };
    private static final int[] COL_W = { 282, 270, 270, 270, 270, 270 };

    // Zonas de datos de ejemplo de la imagen que se borran: x0, x1, y0, y1, muestraIzq, muestraDer
    private static final int[][] ZONAS_MUESTRA = {
            // Valores de las 4 tarjetas
            { 170, 566, 612, 700, 164, 570 },
            { 778, 1010, 612, 700, 772, 1014 },
            { 1390, 1610, 612, 700, 1384, 1614 },
            { 2002, 2210, 612, 700, 1996, 2214 },
            // Textos de los filtros "Diciembre" y "2026"
            { 1898, 2048, 68, 100, 1893, 2054 },
            { 2224, 2308, 68, 100, 2218, 2314 },
            // Nombres de mes de las 5 filas de ejemplo
            { 176, 446, 931, 977, 171, 450 },
            { 176, 446, 1000, 1046, 171, 450 },
            { 176, 446, 1067, 1113, 171, 450 },
            { 176, 446, 1136, 1182, 171, 450 },
            { 176, 446, 1203, 1249, 171, 450 }
    };

    private final JFrame ventanaPadre;
    private Point mouseClickPoint;

    private JButton btnMinimizar;
    private JButton btnCerrar;
    private JButton btnMes;
    private JButton btnAnio;

    private final JLabel[] kpis = new JLabel[4]; // recaudación, activos, vencidas, nuevos
    private final JTextField[][] celdas = new JTextField[FILAS_POR_PAGINA][COLUMNAS];

    private JButton btnPagAnterior;
    private JButton btnPag1;
    private JButton btnPag2;
    private JButton btnPag3;
    private JButton btnPagSiguiente;

    private YearMonth seleccionado = YearMonth.now();
    private YearMonth primerPeriodo = YearMonth.now();
    private List<EstadisticaMensual> filas = new ArrayList<>();
    private int paginaActual = 1;

    public Interfaz_Estadisticas() {
        this(null);
    }

    public Interfaz_Estadisticas(JFrame parent) {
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

        // Imagen de fondo sin los datos de ejemplo, escalada en máxima nitidez
        final BufferedImage imgFondo = ImagenCalidadUtil.cargarImagenOptimizada(
                "estadisticas_yguana.jpg", 0.9, Interfaz_Estadisticas::borrarDatosDeEjemplo);
        JPanel panelFondo = ImagenCalidadUtil.crearPanelFondoNitido(imgFondo, 0.16f);
        panelFondo.setBorder(BorderFactory.createLineBorder(COLOR_VERDE_OSCURO, 2, true));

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
        panelFondo.addMouseWheelListener(e -> {
            if (e.getWheelRotation() > 0) {
                irAPagina(paginaActual + 1);
            } else if (e.getWheelRotation() < 0) {
                irAPagina(paginaActual - 1);
            }
        });

        // Botones de ventana [-] y [X]
        btnMinimizar = crearBotonInvisible(new Color(255, 255, 0, 100));
        btnMinimizar.addActionListener(e -> setState(JFrame.ICONIFIED));
        panelFondo.add(btnMinimizar);

        btnCerrar = crearBotonInvisible(new Color(255, 0, 0, 100));
        btnCerrar.addActionListener(e -> volverAlPanel());
        panelFondo.add(btnCerrar);

        // Filtros MES y AÑO
        btnMes = crearBotonFiltro(() -> MESES[seleccionado.getMonthValue() - 1], 17, 214.0);
        btnMes.addActionListener(e -> mostrarMenuMes());
        panelFondo.add(btnMes);

        btnAnio = crearBotonFiltro(() -> String.valueOf(seleccionado.getYear()), 18, 147.0);
        btnAnio.addActionListener(e -> mostrarMenuAnio());
        panelFondo.add(btnAnio);

        // 4 tarjetas
        for (int i = 0; i < kpis.length; i++) {
            kpis[i] = crearCampoKpi();
            panelFondo.add(kpis[i]);
        }

        // Tabla 5 x 6
        for (int fila = 0; fila < FILAS_POR_PAGINA; fila++) {
            for (int col = 0; col < COLUMNAS; col++) {
                celdas[fila][col] = crearCeldaTabla(col == 0);
                panelFondo.add(celdas[fila][col]);
            }
        }

        // Paginación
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

    // ── Borrado de los datos de ejemplo de la imagen ─────────────────────────

    /**
     * Borra los datos de ejemplo dibujados en la imagen (cifras de las tarjetas, filtros y
     * nombres de mes) rellenando cada zona con el degradado horizontal del fondo vecino.
     */
    static void borrarDatosDeEjemplo(BufferedImage img) {
        for (int[] z : ZONAS_MUESTRA) {
            int x0 = z[0], x1 = z[1], y0 = z[2], y1 = z[3], xl = z[4], xr = z[5];
            for (int y = y0; y <= y1 && y < img.getHeight(); y++) {
                int[] izq = promedioHorizontal(img, xl, y);
                int[] der = promedioHorizontal(img, xr, y);
                for (int x = x0; x <= x1 && x < img.getWidth(); x++) {
                    double t = (x - x0) / (double) Math.max(1, x1 - x0);
                    int r = (int) Math.round(izq[0] + (der[0] - izq[0]) * t);
                    int g = (int) Math.round(izq[1] + (der[1] - izq[1]) * t);
                    int b = (int) Math.round(izq[2] + (der[2] - izq[2]) * t);
                    img.setRGB(x, y, (r << 16) | (g << 8) | b);
                }
            }
        }
    }

    private static int[] promedioHorizontal(BufferedImage img, int xc, int y) {
        int r = 0, g = 0, b = 0, n = 0;
        for (int dx = -3; dx <= 3; dx++) {
            int x = Math.max(0, Math.min(img.getWidth() - 1, xc + dx));
            int rgb = img.getRGB(x, y);
            r += (rgb >> 16) & 0xFF;
            g += (rgb >> 8) & 0xFF;
            b += rgb & 0xFF;
            n++;
        }
        return new int[] { r / n, g / n, b / n };
    }

    // ── Componentes invisibles ───────────────────────────────────────────────

    private JLabel crearCampoKpi() {
        JLabel lbl = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                if (MODO_GUIA_SENSORES) {
                    g2.setColor(new Color(255, 140, 0, 70));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                }
                String s = getText();
                if (s != null && !s.isEmpty()) {
                    Font f = getFont();
                    FontMetrics fm = g2.getFontMetrics(f);
                    while (fm.stringWidth(s) > getWidth() && f.getSize() > 10) {
                        f = f.deriveFont((float) (f.getSize() - 2));
                        fm = g2.getFontMetrics(f);
                    }
                    g2.setFont(f);
                    g2.setColor(getForeground());
                    g2.drawString(s, 0, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                }
                g2.dispose();
            }
        };
        lbl.setOpaque(false);
        lbl.setForeground(COLOR_TEXTO);
        lbl.setBorder(BorderFactory.createEmptyBorder());
        lbl.setCursor(Cursor.getDefaultCursor());
        lbl.setToolTipText(null);
        return lbl;
    }

    private JTextField crearCeldaTabla(boolean alineadaIzquierda) {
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
        txt.setHorizontalAlignment(alineadaIzquierda ? JTextField.LEFT : JTextField.CENTER);
        txt.setForeground(COLOR_TEXTO);
        txt.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 2));
        txt.setSelectionColor(new Color(145, 225, 25, 110));
        txt.setSelectedTextColor(Color.BLACK);
        txt.setToolTipText(null);
        return txt;
    }

    /** Botón invisible sobre un desplegable de la imagen; dibuja él mismo el valor elegido. */
    private JButton crearBotonFiltro(java.util.function.Supplier<String> texto, int margenIzqOrig, double anchoOrig) {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
                if (MODO_GUIA_SENSORES) {
                    g2.setColor(new Color(255, 180, 0, 80));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                }
                int fontSz = Math.max(11, (int) (getHeight() * 0.63));
                g2.setFont(new Font("Segoe UI", Font.PLAIN, fontSz));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(COLOR_TEXTO_FILTRO);
                int tx = (int) (margenIzqOrig * getWidth() / anchoOrig);
                g2.drawString(texto.get(), tx, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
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
                    int arc = Math.max(10, getHeight() / 4);
                    boolean esActiva = (numPag == paginaActual);

                    g2.setColor(new Color(35, 43, 38));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                    if (esActiva) {
                        g2.setColor(COLOR_VERDE_PAG);
                        g2.setStroke(new BasicStroke(2.4f));
                    } else {
                        g2.setColor(new Color(95, 112, 95));
                        g2.setStroke(new BasicStroke(1.6f));
                    }
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, arc, arc);

                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("Segoe UI", Font.PLAIN, Math.max(11, (int) (getHeight() * 0.46))));
                    String txt = String.valueOf(numPag);
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(txt, (getWidth() - fm.stringWidth(txt)) / 2,
                            (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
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

    // ── Menús de MES y AÑO ───────────────────────────────────────────────────

    private void mostrarMenuMes() {
        List<String> etiquetas = new ArrayList<>();
        List<Boolean> habilitados = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            etiquetas.add(MESES[m - 1]);
            habilitados.add(true);
        }
        mostrarMenu(btnMes, etiquetas, habilitados, seleccionado.getMonthValue() - 1, idx -> {
            seleccionado = YearMonth.of(seleccionado.getYear(), idx + 1);
            alCambiarSeleccion();
        });
    }

    private void mostrarMenuAnio() {
        int inicio = 2026;
        int fin = Math.max(2028, YearMonth.now().getYear());
        List<String> etiquetas = new ArrayList<>();
        List<Boolean> habilitados = new ArrayList<>();
        final List<Integer> anios = new ArrayList<>();
        for (int a = inicio; a <= fin; a++) {
            anios.add(a);
            etiquetas.add(String.valueOf(a));
            habilitados.add(true);
        }
        int idxActual = anios.indexOf(seleccionado.getYear());
        mostrarMenu(btnAnio, etiquetas, habilitados, idxActual, idx -> {
            seleccionado = YearMonth.of(anios.get(idx), seleccionado.getMonthValue());
            alCambiarSeleccion();
        });
    }

    private void mostrarMenu(JButton ancla, List<String> etiquetas, List<Boolean> habilitados, int idxActivo,
            IntConsumer alElegir) {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(new Color(22, 26, 22));
        menu.setBorder(BorderFactory.createLineBorder(COLOR_VERDE_NEON, 1));
        for (int i = 0; i < etiquetas.size(); i++) {
            final int idx = i;
            JMenuItem item = new JMenuItem(etiquetas.get(i));
            item.setFont(new Font("Segoe UI", Font.BOLD, 13));
            item.setOpaque(true);
            boolean activo = (i == idxActivo);
            item.setBackground(activo ? COLOR_VERDE_NEON : new Color(22, 26, 22));
            item.setForeground(activo ? Color.BLACK : (habilitados.get(i) ? Color.WHITE : new Color(110, 120, 110)));
            item.setEnabled(habilitados.get(i));
            item.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
            item.setCursor(new Cursor(Cursor.HAND_CURSOR));
            item.addActionListener(e -> alElegir.accept(idx));
            menu.add(item);
        }
        menu.show(ancla, 0, ancla.getHeight() + 2);
    }

    private void alCambiarSeleccion() {
        paginaActual = 1;
        recargarDatos();
    }

    // ── Posicionamiento proporcional (2688 x 1512) ───────────────────────────

    private void ajustarPosiciones(int w, int h) {
        double sx = w / ORIG_WIDTH;
        double sy = h / ORIG_HEIGHT;

        // Botones de ventana [-] y [X]
        btnMinimizar.setBounds((int) (2427 * sx), (int) (40 * sy), (int) (90 * sx), (int) (85 * sy));
        btnCerrar.setBounds((int) (2548 * sx), (int) (40 * sy), (int) (91 * sx), (int) (85 * sy));

        // Filtros MES y AÑO (desplegables dibujados en la imagen)
        btnMes.setBounds((int) (1886 * sx), (int) (59 * sy), (int) (214 * sx), (int) (48 * sy));
        btnAnio.setBounds((int) (2213 * sx), (int) (59 * sy), (int) (147 * sx), (int) (48 * sy));

        // Tarjetas: recaudación | socios activos | cuotas vencidas | nuevos socios
        int[] kx = { 175, 786, 1398, 2010 };
        int[] kw = { 395, 300, 300, 300 };
        Font fKpi = new Font("Segoe UI", Font.BOLD, Math.max(14, (int) (72 * sy)));
        for (int i = 0; i < kpis.length; i++) {
            kpis[i].setFont(fKpi);
            kpis[i].setBounds((int) (kx[i] * sx), (int) (612 * sy), (int) (kw[i] * sx), (int) (88 * sy));
        }

        // Celdas de la tabla
        Font fCelda = new Font("Segoe UI", Font.PLAIN, Math.max(11, (int) (31 * sy)));
        Font fCeldaNegrita = new Font("Segoe UI", Font.BOLD, Math.max(11, (int) (31 * sy)));
        for (int fila = 0; fila < FILAS_POR_PAGINA; fila++) {
            for (int col = 0; col < COLUMNAS; col++) {
                JTextField celda = celdas[fila][col];
                celda.setFont(col == 5 ? fCeldaNegrita : fCelda);
                if (col == 0) {
                    celda.setBorder(BorderFactory.createEmptyBorder(0, (int) (10 * sx), 0, 2));
                }
                celda.setBounds((int) (COL_X[col] * sx), (int) (FILA_Y[fila] * sy),
                        (int) (COL_W[col] * sx), (int) (FILA_H[fila] * sy));
            }
        }

        // Paginación (<, 1, 2, 3, >)
        int py = (int) (1286 * sy);
        int ph = (int) (53 * sy);
        btnPagAnterior.setBounds((int) (871 * sx), py, (int) (54 * sx), ph);
        btnPag1.setBounds((int) (941 * sx), py, (int) (54 * sx), ph);
        btnPag2.setBounds((int) (1011 * sx), py, (int) (53 * sx), ph);
        btnPag3.setBounds((int) (1081 * sx), py, (int) (53 * sx), ph);
        btnPagSiguiente.setBounds((int) (1150 * sx), py, (int) (54 * sx), ph);
    }

    // ── Datos, tarjetas, tabla y paginación ──────────────────────────────────

    public final void recargarDatos() {
        primerPeriodo = EstadisticasYguana.primerPeriodoConDatos();
        if (seleccionado.getYear() < 2026) {
            seleccionado = YearMonth.of(2026, seleccionado.getMonthValue());
        }
        YearMonth desde = primerPeriodo.isBefore(seleccionado) ? primerPeriodo : seleccionado;
        filas = EstadisticasYguana.calcular(desde, seleccionado);

        if (!filas.isEmpty()) {
            EstadisticaMensual actual = filas.get(0);
            kpis[0].setText(formatearMoneda(actual.getRecaudacion()));
            kpis[1].setText(String.valueOf(actual.getSociosActivos()));
            kpis[2].setText(String.valueOf(actual.getCuotasVencidas()));
            kpis[3].setText(String.valueOf(actual.getNuevosSocios()));
        } else {
            kpis[0].setText(formatearMoneda(0));
            kpis[1].setText("0");
            kpis[2].setText("0");
            kpis[3].setText("0");
        }

        int total = obtenerTotalPaginas();
        if (paginaActual > total) {
            paginaActual = total;
        }
        if (paginaActual < 1) {
            paginaActual = 1;
        }
        renderizarPaginaActual();
        for (JLabel k : kpis) {
            if (k != null) {
                k.repaint();
            }
        }
        if (btnMes != null) {
            btnMes.repaint();
            btnAnio.repaint();
        }
        getContentPane().repaint();
    }

    private static String formatearMoneda(double v) {
        Locale ar = Locale.forLanguageTag("es-AR");
        if (Math.abs(v - Math.rint(v)) < 0.005) {
            return String.format(ar, "$%,.0f", v);
        }
        return String.format(ar, "$%,.2f", v);
    }

    private int obtenerTotalPaginas() {
        if (filas.isEmpty()) {
            return 1;
        }
        return (filas.size() + FILAS_POR_PAGINA - 1) / FILAS_POR_PAGINA;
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
            int idx = offset + fila;
            if (idx < filas.size()) {
                EstadisticaMensual e = filas.get(idx);
                int rend = e.getRendimiento();
                celdas[fila][0].setText(MESES[e.getPeriodo().getMonthValue() - 1] + " " + e.getPeriodo().getYear());
                celdas[fila][1].setText(formatearMoneda(e.getRecaudacion()));
                celdas[fila][2].setText(String.valueOf(e.getSociosActivos()));
                celdas[fila][3].setText(String.valueOf(e.getNuevosSocios()));
                celdas[fila][4].setText(String.valueOf(e.getCuotasVencidas()));
                celdas[fila][5].setText(rend < 0 ? "—" : rend + "%");
                celdas[fila][5].setForeground(rend < 0 ? new Color(145, 155, 145)
                        : rend >= 80 ? COLOR_VERDE_NEON : rend >= 60 ? COLOR_AMBAR : COLOR_ROJO);
                for (int col = 0; col < COLUMNAS; col++) {
                    celdas[fila][col].setCaretPosition(0);
                }
            } else {
                for (int col = 0; col < COLUMNAS; col++) {
                    celdas[fila][col].setText("");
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
            new Interfaz_Estadisticas().setVisible(true);
        });
    }
}
