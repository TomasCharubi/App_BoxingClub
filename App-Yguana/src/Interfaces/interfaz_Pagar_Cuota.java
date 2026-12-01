package Interfaces;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.geom.Path2D;
import java.util.concurrent.atomic.AtomicInteger;
import Run.DatabaseManager;

/**
 * Interfaz para que el socio realice el pago de su cuota mensual.
 * Usa la imagen "Pago de cuota en Polideportivo UNSE.png" como fondo completo.
 * Superpone los campos dinámicos (categoría, descuento, total, combo, botones)
 * en las posiciones exactas del diseño.
 */
public class interfaz_Pagar_Cuota extends JDialog {

    private final String dniSocio;
    private final boolean esEstudiante;
    private final int MONTO_BASE = 30000;
    private final int MONTO_DESCUENTO;
    private final int MONTO_FINAL;

    // Dimensiones del diálogo: 560×534 (ratio original 1214:1295, un poco más
    // ancho)
    private static final int W = 560;
    private static final int H = 534;

    private static final Color GUINDA = new Color(114, 16, 16);
    private static final Color GUINDA_HOVER = new Color(145, 22, 22);
    private static final Color VERDE_STUDENT = new Color(34, 197, 94);
    private static final Color GRIS_TEXT = new Color(90, 95, 110);

    public interfaz_Pagar_Cuota(Frame parent, String dni) {
        super(parent, "Pagar Cuota Mensual", true);
        this.dniSocio = dni;
        this.esEstudiante = DatabaseManager.esEstudiante(dni);
        this.MONTO_DESCUENTO = esEstudiante ? 6000 : 0;
        this.MONTO_FINAL = MONTO_BASE - MONTO_DESCUENTO;

        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));
        setSize(W, H);
        setLocationRelativeTo(null);
        setShape(new RoundRectangle2D.Double(0, 0, W, H, 24, 24));

        initComponents();
    }

    private void initComponents() {

        // ── Cargar imagen de fondo ──────────────────────────────────────────────
        java.awt.Image bgImg = null;
        try {
            java.net.URL url = getClass().getResource(
                    "/Imagenes/Pago de cuota en Polideportivo UNSE.png");
            if (url != null)
                bgImg = new javax.swing.ImageIcon(url).getImage();
        } catch (Exception e) {
            System.err.println("Error cargando fondo cuota: " + e.getMessage());
        }
        // Pre-escalar la imagen a alta calidad al tamaño exacto del diálogo
        java.awt.Image bgScaled = null;
        if (bgImg != null) {
            bgScaled = bgImg.getScaledInstance(W, H, java.awt.Image.SCALE_SMOOTH);
            // Forzar que la imagen termine de escalar antes de pintar
            new javax.swing.ImageIcon(bgScaled).getImage();
        }
        final java.awt.Image bg = bgScaled;

        // ── Panel fondo ─────────────────────────────────────────────────────────
        JPanel panelFondo = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION,
                        RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING,
                        RenderingHints.VALUE_COLOR_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                        RenderingHints.VALUE_STROKE_PURE);
                if (bg != null) {
                    g2.drawImage(bg, 0, 0, getWidth(), getHeight(), this);
                } else {
                    // Fallback degradado guinda si no hay imagen
                    g2.setPaint(new GradientPaint(
                            0, 0, new Color(80, 10, 20),
                            0, getHeight(), new Color(50, 5, 10)));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                }
                g2.dispose();
            }
        };
        panelFondo.setOpaque(false);

        // ─────────────────────────────────────────────────────────────────────────
        // BADGE de CATEGORÍA – coordenadas en imagen 1214×1295 px original
        // X≈898-1120, Y≈472-520
        // ─────────────────────────────────────────────────────────────────────────
        String catText = esEstudiante ? "Estudiante" : "General";
        Color catBg = esEstudiante
                ? new Color(34, 197, 94, 38)
                : new Color(59, 130, 246, 38);
        Color catBorde = esEstudiante ? VERDE_STUDENT : new Color(59, 130, 246);
        Color catFg = esEstudiante ? VERDE_STUDENT : new Color(59, 130, 246);

        JLabel lblCategoria = new JLabel(catText, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(catBg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
                g2.setColor(catBorde);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lblCategoria.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblCategoria.setForeground(catFg);
        lblCategoria.setOpaque(false);
        // Borde derecho de la tarjeta ≈ X=500px → badge derecha en 500, ancho 118
        lblCategoria.setBounds(350, 185, 120, 24);
        panelFondo.add(lblCategoria);

        // ─────────────────────────────────────────────────────────────────────────
        // DESCUENTO – coordenadas imagen 1214×1295 px original
        // X≈838-1090, Y≈548-600
        // ─────────────────────────────────────────────────────────────────────────
        String descText = esEstudiante ? "-$6.000" : "$0";
        Color descFg = esEstudiante ? new Color(220, 38, 38) : GRIS_TEXT;

        JLabel lblDescuento = new JLabel(descText, SwingConstants.RIGHT);
        // Alineado al mismo borde derecho que el badge (≈X+W=500)
        lblDescuento.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblDescuento.setForeground(descFg);
        lblDescuento.setBounds(335, 224, 128, 22);
        panelFondo.add(lblDescuento);

        // ─────────────────────────────────────────────────────────────────────────
        // TOTAL – coordenadas imagen 1214×1295 px original
        // Barra guinda Y≈636-730, texto alineado derecha X≈700-1100
        // ─────────────────────────────────────────────────────────────────────────
        String totalText = "$" + String.format("%,d", MONTO_FINAL).replace(",", ".");

        JLabel lblTotal = new JLabel(totalText, SwingConstants.RIGHT);
        // Borde derecho tarjeta ≈ 500px, fuente 21 para que entre sin cortar
        lblTotal.setFont(new Font("Segoe UI", Font.BOLD, 21));
        lblTotal.setForeground(Color.WHITE);
        lblTotal.setBounds(240, 260, 215, 38);
        panelFondo.add(lblTotal);

        // ─────────────────────────────────────────────────────────────────────────
        // SELECTOR MÉTODO DE PAGO – completamente personalizado (sin JComboBox nativo)
        // X=90, W=382, Y=345, H=42
        // ─────────────────────────────────────────────────────────────────────────
        final String[] opciones = {
                "Efectivo",
                "Transferencia bancaria"
        };
        // Índice de la opción seleccionada (0 por defecto)
        final AtomicInteger idxSeleccionado = new AtomicInteger(0);

        // Panel principal del selector
        JPanel selectorPanel = new JPanel(null) {
            private boolean hover = false;
            private boolean open  = false;

            // ── Popup oscuro ────────────────────────────────────────────────────
            private JWindow popup;
            private java.awt.event.AWTEventListener popupClickOutsideListener;

            {
                setCursor(new Cursor(Cursor.HAND_CURSOR));

                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { hover = true;  repaint(); }
                    @Override public void mouseExited (MouseEvent e) { hover = false; repaint(); }

                    @Override
                    public void mousePressed(MouseEvent e) {
                        if (open) {
                            cerrarPopup();
                        } else {
                            abrirPopup();
                        }
                    }
                });
            }

            private void abrirPopup() {
                open = true;
                repaint();

                final int ITEM_H = 40;
                final int POP_W  = getWidth();
                final int POP_H  = opciones.length * ITEM_H + 8;

                popup = new JWindow(SwingUtilities.getWindowAncestor(this));
                popup.setSize(POP_W, POP_H);

                // Posición absoluta en pantalla
                Point loc = getLocationOnScreen();
                popup.setLocation(loc.x, loc.y + getHeight() + 4);

                JPanel popPanel = new JPanel(null) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        super.paintComponent(g);
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setPaint(new GradientPaint(
                                0, 0, new Color(22, 28, 40),
                                0, getHeight(), new Color(14, 18, 28)));
                        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                        g2.setColor(new Color(GUINDA.getRed(), GUINDA.getGreen(),
                                GUINDA.getBlue(), 180));
                        g2.setStroke(new BasicStroke(1.5f));
                        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                        g2.dispose();
                    }
                };
                popPanel.setOpaque(false);

                for (int i = 0; i < opciones.length; i++) {
                    final int idx = i;
                    final String texto = opciones[i];
                    JPanel item = new JPanel(null) {
                        private boolean hov = false;
                        {
                            addMouseListener(new MouseAdapter() {
                                @Override public void mouseEntered(MouseEvent e) { hov = true;  repaint(); }
                                @Override public void mouseExited (MouseEvent e) { hov = false; repaint(); }
                                @Override
                                public void mousePressed(MouseEvent e) {
                                    idxSeleccionado.set(idx);
                                    cerrarPopup();
                                    repaint();
                                }
                            });
                            setCursor(new Cursor(Cursor.HAND_CURSOR));
                        }
                        @Override
                        protected void paintComponent(Graphics g) {
                            Graphics2D g2 = (Graphics2D) g.create();
                            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);
                            if (hov || idx == idxSeleccionado.get()) {
                                g2.setColor(new Color(GUINDA.getRed(), GUINDA.getGreen(),
                                        GUINDA.getBlue(), idx == idxSeleccionado.get() ? 220 : 140));
                                g2.fillRoundRect(4, 2, getWidth() - 8, getHeight() - 4, 10, 10);
                            }
                            g2.setFont(new Font("Segoe UI",
                                    idx == idxSeleccionado.get() ? Font.BOLD : Font.PLAIN, 13));
                            g2.setColor(Color.WHITE);
                            g2.drawString(texto, 14, getHeight() / 2 + 5);
                            g2.dispose();
                        }
                    };
                    item.setBounds(0, 4 + i * ITEM_H, POP_W, ITEM_H);
                    popPanel.add(item);
                }

                popup.setContentPane(popPanel);
                popup.setVisible(true);

                // Cerrar si el usuario hace click fuera
                popupClickOutsideListener = ev -> {
                    if (ev instanceof MouseEvent me && me.getID() == MouseEvent.MOUSE_PRESSED) {
                        if (popup != null && !popup.getBounds().contains(me.getLocationOnScreen())) {
                            cerrarPopup();
                        }
                    }
                };
                Toolkit.getDefaultToolkit().addAWTEventListener(
                        popupClickOutsideListener, AWTEvent.MOUSE_EVENT_MASK);
            }

            private void cerrarPopup() {
                open = false;
                // Remover el listener global para evitar memory leak y acumulación
                if (popupClickOutsideListener != null) {
                    Toolkit.getDefaultToolkit().removeAWTEventListener(popupClickOutsideListener);
                    popupClickOutsideListener = null;
                }
                if (popup != null) { popup.dispose(); popup = null; }
                repaint();
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                // Fondo degradado oscuro
                g2.setPaint(new GradientPaint(
                        0, 0, new Color(28, 34, 48),
                        0, getHeight(), new Color(20, 25, 38)));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);

                // Borde guinda (más brillante si hover o abierto)
                Color borde = (hover || open)
                        ? new Color(180, 30, 30)
                        : new Color(GUINDA.getRed(), GUINDA.getGreen(), GUINDA.getBlue(), 160);
                g2.setColor(borde);
                g2.setStroke(new BasicStroke(hover || open ? 1.8f : 1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);

                // Ícono de billetera / método según selección
                String icono;
                switch (idxSeleccionado.get()) {
                    case 1  -> icono = "💳";
                    case 2  -> icono = "🏦";
                    default -> icono = "💵";
                }
                g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 15));
                g2.setColor(Color.WHITE);
                g2.drawString(icono, 14, getHeight() / 2 + 6);

                // Texto de la opción seleccionada
                g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
                g2.setColor(Color.WHITE);
                g2.drawString(opciones[idxSeleccionado.get()], 42, getHeight() / 2 + 5);

                // Flecha chevron ▾ animada
                int ax = getWidth() - 26, ay = getHeight() / 2;
                Path2D flecha = new Path2D.Float();
                if (open) {
                    // Chevron arriba ▴
                    flecha.moveTo(ax,      ay + 4);
                    flecha.lineTo(ax + 8,  ay + 4);
                    flecha.lineTo(ax + 4,  ay - 3);
                } else {
                    // Chevron abajo ▾
                    flecha.moveTo(ax,      ay - 4);
                    flecha.lineTo(ax + 8,  ay - 4);
                    flecha.lineTo(ax + 4,  ay + 3);
                }
                flecha.closePath();
                g2.setColor(new Color(200, 80, 80));
                g2.fill(flecha);

                g2.dispose();
            }
        };
        selectorPanel.setBounds(90, 355, 382, 42);
        selectorPanel.setOpaque(false);
        panelFondo.add(selectorPanel);

        // Wrapper para obtener el texto seleccionado en realizarPago
        JComboBox<String> cbMetodo = new JComboBox<>(opciones);
        cbMetodo.setVisible(false); // solo como portador de la selección
        panelFondo.add(cbMetodo);

        // Sincronizar el índice del selector con el combo (para realizarPago)
        selectorPanel.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                cbMetodo.setSelectedIndex(idxSeleccionado.get());
            }
        });

        // Actualizar cbMetodo antes de usar su valor al pagar
        // (se hace directo en el ActionListener de btnPagar abajo)

        // ─────────────────────────────────────────────────────────────────────────
        // BOTÓN PAGAR CUOTA – dimensiones coincidentes con la barra en la imagen
        // X=90, W=382, Y=404, H=42
        // ─────────────────────────────────────────────────────────────────────────
        JButton btnPagar = new JButton() {
            private boolean hover = false;
            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hover = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hover = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                if (hover) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(255, 255, 255, 35));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.dispose();
                }
            }
        };
        btnPagar.setBounds(90, 404, 382, 42);
        btnPagar.setContentAreaFilled(false);
        btnPagar.setBorderPainted(false);
        btnPagar.setFocusPainted(false);
        btnPagar.setOpaque(false);
        btnPagar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnPagar.setToolTipText("Pagar cuota mensual");
        btnPagar.addActionListener(e -> {
            cbMetodo.setSelectedIndex(idxSeleccionado.get());
            realizarPago(cbMetodo);
        });
        panelFondo.add(btnPagar);

        // ─────────────────────────────────────────────────────────────────────────
        // BOTÓN CANCELAR – dimensiones coincidentes con la barra en la imagen
        // X=90, W=382, Y=464, H=44
        // ─────────────────────────────────────────────────────────────────────────
        JButton btnCancelar = new JButton() {
            private boolean hover = false;
            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hover = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hover = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                if (hover) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(200, 200, 200, 30));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.dispose();
                }
            }
        };
        btnCancelar.setBounds(90, 464, 382, 44);
        btnCancelar.setContentAreaFilled(false);
        btnCancelar.setBorderPainted(false);
        btnCancelar.setFocusPainted(false);
        btnCancelar.setOpaque(false);
        btnCancelar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCancelar.addActionListener(e -> dispose());
        panelFondo.add(btnCancelar);

        setContentPane(panelFondo);
    }

    // ─────────────────────────────────────────────────────────────────────────────
    private void realizarPago(JComboBox<String> cbMetodo) {
        String metodo = ((String) cbMetodo.getSelectedItem()).trim();

        String tipoAntes = DatabaseManager.obtenerTipoCuenta(dniSocio);
        boolean eraCliente = "Cliente".equalsIgnoreCase(tipoAntes);

        if (!eraCliente && DatabaseManager.tieneCuotaAlDia(dniSocio)) {
            String fv = DatabaseManager.obtenerFechaVencimientoCuotaFormateada(dniSocio);
            String msg = (fv != null)
                    ? "Tu cuota ya está activa hasta el " + fv + " (1 mes)."
                    : "Tu cuota ya se encuentra activa para este mes.";
            mostrarInfo(msg, "Cuota Activa");
            dispose();
            return;
        }

        String cat = esEstudiante ? "Estudiante" : "General";
        String montoStr = "$" + String.format("%,d", MONTO_FINAL).replace(",", ".");

        // ── CASO EFECTIVO / TRANSFERENCIA BANCARIA: Estado PENDIENTE con 12 horas de plazo ──
        if (DatabaseManager.tienePagoCuotaEfectivoPendiente(dniSocio)) {
            mostrarInfo("Ya tenés una solicitud de pago de cuota pendiente de confirmación por el administrador.", "Pago Pendiente");
            dispose();
            return;
        }

        // Si es Transferencia bancaria, exigir adjuntar comprobante en JPG
        byte[] comprobanteImg = null;
        String comprobanteNombre = null;
        if (metodo.toLowerCase().contains("transferencia")) {
            DialogoSubirComprobante.ComprobanteAdjunto adjunto = DialogoSubirComprobante.pedirComprobante(
                    this,
                    "Renovación de Carnet (" + cat + ")",
                    MONTO_FINAL
            );
            if (adjunto == null || adjunto.bytes == null || adjunto.bytes.length == 0) {
                mostrarError("Para abonar mediante Transferencia bancaria es obligatorio adjuntar el comprobante de pago (JPG).\nLa solicitud no ha sido procesada.");
                return;
            }
            comprobanteImg = adjunto.bytes;
            comprobanteNombre = adjunto.nombreArchivo;
        }

        boolean reg = DatabaseManager.registrarPagoPendiente(
                dniSocio,
                "Renovación de Carnet",
                "Cuota Mensual (" + cat + ")",
                MONTO_FINAL,
                metodo,
                null,
                comprobanteImg,
                comprobanteNombre
        );

        if (reg) {
            String msg;
            if ("Efectivo".equalsIgnoreCase(metodo)) {
                msg = "Tu solicitud de renovación de carnet ha sido registrada con éxito en estado PENDIENTE.\n\n" +
                        "⚠️ PLAZO DE PAGO: Dispones de un plazo de 12 HORAS para acercarte a la administración del Polideportivo para abonar en efectivo.\n\n" +
                        "• Si transcurren las 12 horas sin confirmación del administrador, la solicitud quedará RECHAZADA.\n" +
                        "• Una vez que el administrador confirme y apruebe el pago, tu carnet quedará activo inmediatamente.";
            } else {
                msg = "Tu solicitud de renovación de carnet ha sido registrada con éxito en estado PENDIENTE.\n" +
                        "Tu comprobante de pago fue adjuntado y enviado a la administración.\n\n" +
                        "⚠️ VERIFICACIÓN DE PAGO: La administración dispone de un plazo de hasta 12 HORAS para verificar tu comprobante y aceptar el pago.\n\n" +
                        "• Si en menos de 12 horas el administrador no confirma el pago o el comprobante no es válido, la solicitud será dada de baja (RECHAZADA).\n" +
                        "• Una vez que el administrador verifique y apruebe el pago, tu carnet quedará activo inmediatamente.";
            }
            mostrarConfirmacionPendiente(montoStr, cat, metodo, msg);
            dispose();
        } else {
            mostrarError("Ocurrió un error al registrar la solicitud de pago.\nIntentá de nuevo.");
        }
    }

    /**
     * Muestra el comprobante estilizado cuando el pago en efectivo queda PENDIENTE de verificación.
     */
    private void mostrarConfirmacionPendiente(String monto, String categoria, String metodo, String mensaje) {
        JDialog dlg = new JDialog(this, "Pago Pendiente de Verificación", true);
        dlg.setUndecorated(true);
        dlg.setSize(440, 360);
        dlg.setLocationRelativeTo(this);

        JPanel p = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(
                        0, 0, new Color(28, 34, 48),
                        0, getHeight(), new Color(16, 20, 29)));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
                g2.setColor(new Color(234, 179, 8, 160)); // Borde dorado de pendiente
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 22, 22);
                g2.dispose();
            }
        };
        p.setOpaque(false);

        // Icono circular reloj / pendiente dorado
        JLabel ico = new JLabel("⏳", SwingConstants.CENTER);
        ico.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 36));
        ico.setBounds(185, 14, 70, 48);
        p.add(ico);

        JLabel tit = new JLabel("PAGO EN EFECTIVO PENDIENTE", SwingConstants.CENTER);
        tit.setFont(new Font("Segoe UI", Font.BOLD, 16));
        tit.setForeground(new Color(234, 179, 8)); // Amarillo / dorado
        tit.setBounds(20, 64, 400, 24);
        p.add(tit);

        // Tarjeta resumen
        JPanel card = new JPanel(new GridLayout(3, 2, 6, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 10));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
        card.setBounds(30, 94, 380, 72);

        agregarFilaResumen(card, "Monto a abonar:", monto);
        agregarFilaResumen(card, "Categoría:", categoria);
        agregarFilaResumen(card, "Método de pago:", metodo);
        p.add(card);

        // Mensaje descriptivo
        JTextArea txt = new JTextArea(mensaje);
        txt.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txt.setForeground(new Color(200, 210, 230));
        txt.setBackground(new Color(0, 0, 0, 0));
        txt.setOpaque(false);
        txt.setEditable(false);
        txt.setFocusable(false);
        txt.setLineWrap(true);
        txt.setWrapStyleWord(true);
        txt.setBounds(30, 178, 380, 110);
        p.add(txt);

        // Botón Entendido
        JButton btnOk = new JButton("ENTENDIDO") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(234, 179, 8));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnOk.setBounds(135, 305, 170, 36);
        btnOk.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnOk.setForeground(new Color(20, 25, 35));
        btnOk.setContentAreaFilled(false);
        btnOk.setBorderPainted(false);
        btnOk.setFocusPainted(false);
        btnOk.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnOk.addActionListener(e -> dlg.dispose());
        p.add(btnOk);

        dlg.setContentPane(p);
        dlg.setVisible(true);
    }

    private void agregarFilaResumen(JPanel panel, String clave, String valor) {
        JLabel lblK = new JLabel(clave);
        lblK.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblK.setForeground(new Color(148, 163, 184));
        panel.add(lblK);

        JLabel lblV = new JLabel(valor, SwingConstants.RIGHT);
        lblV.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblV.setForeground(Color.WHITE);
        panel.add(lblV);
    }

    // ── Diálogos personalizados ──────────────────────────────────────────────────

    private void mostrarConfirmacion(String monto, String categoria,
            String metodo, String mensaje, boolean nuevoSocio) {
        JDialog dlg = new JDialog(this, "Pago Exitoso", true);
        dlg.setUndecorated(true);
        dlg.setSize(440, 340);
        dlg.setLocationRelativeTo(this);

        JPanel p = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(
                        0, 0, new Color(28, 34, 48),
                        0, getHeight(), new Color(16, 20, 29)));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
                g2.setColor(new Color(34, 197, 94, 140));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 22, 22);
                g2.dispose();
            }
        };
        p.setOpaque(false);

        // Icono check circular verde
        JPanel ico = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(34, 197, 94, 40));
                g2.fillOval(4, 4, getWidth() - 8, getHeight() - 8);
                g2.setPaint(new GradientPaint(0, 0, new Color(209, 250, 229),
                        0, getHeight(), new Color(167, 243, 208)));
                g2.fillOval(10, 10, getWidth() - 20, getHeight() - 20);
                g2.setColor(new Color(34, 197, 94));
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(10, 10, getWidth() - 20, getHeight() - 20);
                // Tick
                g2.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(21, 128, 61));
                int cx = getWidth() / 2, cy = getHeight() / 2;
                g2.drawLine(cx - 9, cy, cx - 3, cy + 7);
                g2.drawLine(cx - 3, cy + 7, cx + 9, cy - 6);
                g2.dispose();
            }
        };
        ico.setOpaque(false);
        ico.setBounds(185, 18, 70, 70);
        p.add(ico);

        JLabel t1 = new JLabel("¡Pago registrado con éxito!", SwingConstants.CENTER);
        t1.setFont(new Font("Segoe UI", Font.BOLD, 18));
        t1.setForeground(Color.WHITE);
        t1.setBounds(20, 92, 400, 26);
        p.add(t1);

        // Info rows
        int ry = 128;
        for (String[] row : new String[][] {
                { "Monto abonado:", monto },
                { "Categoría:", categoria },
                { "Método de pago:", metodo }
        }) {
            JLabel k = new JLabel(row[0]);
            k.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            k.setForeground(new Color(148, 163, 184));
            k.setBounds(40, ry, 180, 22);
            p.add(k);

            JLabel v = new JLabel(row[1], SwingConstants.RIGHT);
            v.setFont(new Font("Segoe UI", Font.BOLD, 13));
            v.setForeground(Color.WHITE);
            v.setBounds(220, ry, 170, 22);
            p.add(v);
            ry += 28;
        }

        // Mensaje
        JLabel msg = new JLabel("<html><center>" + mensaje.replace("\n", "<br>") + "</center></html>",
                SwingConstants.CENTER);
        msg.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        msg.setForeground(new Color(203, 213, 225));
        msg.setBounds(20, 215, 400, 50);
        p.add(msg);

        // Botón OK
        JButton ok = crearBotonOK(dlg);
        ok.setBounds(150, 278, 140, 40);
        p.add(ok);

        dlg.setContentPane(p);
        dlg.setVisible(true);
    }

    private void mostrarInfo(String texto, String titulo) {
        mostrarDialogoSimple(texto, titulo, new Color(34, 197, 94, 140));
    }

    private void mostrarError(String texto) {
        mostrarDialogoSimple(texto, "Error", new Color(239, 68, 68, 140));
    }

    private void mostrarDialogoSimple(String texto, String titulo, Color accentBorder) {
        JDialog dlg = new JDialog(this, titulo, true);
        dlg.setUndecorated(true);
        dlg.setSize(400, 210);
        dlg.setLocationRelativeTo(this);

        JPanel p = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, new Color(28, 34, 48),
                        0, getHeight(), new Color(16, 20, 29)));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g2.setColor(accentBorder);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 20, 20);
                g2.dispose();
            }
        };
        p.setOpaque(false);

        JLabel t = new JLabel(titulo, SwingConstants.CENTER);
        t.setFont(new Font("Segoe UI", Font.BOLD, 16));
        t.setForeground(Color.WHITE);
        t.setBounds(20, 22, 360, 24);
        p.add(t);

        JLabel m = new JLabel("<html><center>" + texto.replace("\n", "<br>") + "</center></html>",
                SwingConstants.CENTER);
        m.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        m.setForeground(new Color(203, 213, 225));
        m.setBounds(20, 55, 360, 72);
        p.add(m);

        JButton ok = crearBotonOK(dlg);
        ok.setBounds(130, 148, 140, 38);
        p.add(ok);

        dlg.setContentPane(p);
        dlg.setVisible(true);
    }

    private JButton crearBotonOK(JDialog dlg) {
        JButton b = new JButton("Aceptar") {
            private boolean h = false;
            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        h = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        h = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                Color c1 = h ? new Color(145, 22, 22) : GUINDA;
                Color c2 = h ? new Color(185, 30, 30) : new Color(153, 27, 27);
                g2.setPaint(new GradientPaint(0, 0, c1, 0, getHeight(), c2));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                if (h) {
                    g2.setColor(new Color(255, 255, 255, 35));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                }
                g2.setColor(new Color(239, 68, 68));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(Color.WHITE);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> dlg.dispose());
        return b;
    }

    // ─────────────────────────────────────────────────────────────────────────────

    @Override
    public void setVisible(boolean b) {
        if (b) {
            DatabaseManager.procesarPagosVencidos();
            String tipo = DatabaseManager.obtenerTipoCuenta(dniSocio);
            if (!"Cliente".equalsIgnoreCase(tipo) && DatabaseManager.tieneCuotaAlDia(dniSocio)) {
                String fv = DatabaseManager.obtenerFechaVencimientoCuotaFormateada(dniSocio);
                String msg = (fv != null)
                        ? "Tu cuota ya está activa hasta el " + fv + " (1 mes)."
                        : "Tu cuota ya se encuentra activa para este mes.";
                super.setVisible(true);
                mostrarInfo(msg, "Cuota Activa");
                dispose();
                return;
            }
            setLocationRelativeTo(null);
        }
        super.setVisible(b);
    }
}
