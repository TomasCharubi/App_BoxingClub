package Interfaces;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Random;

/**
 * Comprobante digital de alquiler.
 * Usa la imagen de plantilla como fondo exacto y superpone los datos
 * de la reserva en las posiciones correspondientes a cada campo.
 * Incluye botones CERRAR y DESCARGAR (JPG) debajo del ticket.
 */
public class TicketAlquiler extends JDialog {

    // ── Colores institucionales ───────────────────────────────────────────────
    private static final Color AZUL_INSTITUCIONAL = new Color(13, 71, 161);
    private static final Color ROJO_INSTITUCIONAL = new Color(114, 16, 16);
    private static final Color TEXTO_VALOR = new Color(15, 40, 100); // azul oscuro, negrita

    // ── Dimensiones del ticket ────────────────────────────────────────────────
    private static final int TICKET_W = 530; // ancho del panel de imagen
    private static final int TICKET_H = 708; // alto del panel de imagen (ratio 900:1200 ≈ 0.75)
    private static final int BTN_BAR_H = 62; // alto de la barra de botones
    private static final int DIALOG_W = TICKET_W + 10;
    private static final int DIALOG_H = TICKET_H + BTN_BAR_H + 10;

    // ── Código único de reserva ───────────────────────────────────────────────
    private final String codigoReserva;

    // Panel de imagen (lo capturamos para el JPG)
    private JPanel panelImagen;

    public TicketAlquiler(Frame parent,
            String espacio,
            String horario,
            String fecha,
            String metodoPago) {
        this(parent, espacio, horario, fecha, metodoPago, null);
    }

    public TicketAlquiler(Frame parent,
            String espacio,
            String horario,
            String fecha,
            String metodoPago,
            String dniTitular) {
        super(parent, "Comprobante de Alquiler", true);
        codigoReserva = generarCodigo();
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));
        buildUI(espacio, horario, fecha, metodoPago, dniTitular);
        setSize(DIALOG_W, DIALOG_H);
        setLocationRelativeTo(null);
        setShape(new RoundRectangle2D.Double(0, 0, DIALOG_W, DIALOG_H, 20, 20));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Construcción de la UI
    // ─────────────────────────────────────────────────────────────────────────
    private void buildUI(String espacio, String horario, String fecha, String metodoPago, String dniTitular) {

        // Cargar imagen de plantilla
        Image imgFondo = null;
        try {
            imgFondo = new ImageIcon(
                    getClass().getResource("/Imagenes/jpg_socio-cliente_3.png")).getImage();
        } catch (Exception ex) {
            System.err.println("No se pudo cargar imagen del ticket: " + ex.getMessage());
        }
        final Image fondo = imgFondo;

        // ── Panel raíz ───────────────────────────────────────────────────────
        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(Color.WHITE);

        // ── Panel de imagen con datos superpuestos ───────────────────────────
        panelImagen = new JPanel(null) { // null layout para posicionamiento exacto
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                if (fondo != null) {
                    // Escalar imagen para cubrir exactamente el panel
                    g2.drawImage(fondo, 0, 0, getWidth(), getHeight(), this);
                    // Tapar zona donde la plantilla tiene datos de ejemplo (DNI, etc.)
                    // Zona: justo debajo de "Método de pago" (y=414 a y=448)
                    g2.setColor(Color.WHITE);
                    g2.fillRect(170, 410, 360, 42);
                } else {
                    g2.setColor(Color.WHITE);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                }
                g2.dispose();
            }
        };
        panelImagen.setPreferredSize(new Dimension(TICKET_W, TICKET_H));
        panelImagen.setMaximumSize(new Dimension(TICKET_W, TICKET_H));
        panelImagen.setMinimumSize(new Dimension(TICKET_W, TICKET_H));
        panelImagen.setOpaque(false);

        // ── Superponer etiquetas de datos ────────────────────────────────────
        //
        // La imagen tiene ~900px de ancho original, la mostramos a TICKET_W=530.
        // Escala horizontal: 530/900 ≈ 0.589
        // Escala vertical: 708/1200 ≈ 0.59
        //
        // Posiciones de las filas en la imagen original (px):
        // Espacio → y_centro ≈ 590 → 708*590/1200 ≈ 348
        // Horario → y_centro ≈ 680 → 708*680/1200 ≈ 401
        // Fecha → y_centro ≈ 775 → 708*775/1200 ≈ 457
        // Método pago → y_centro ≈ 865 → 708*865/1200 ≈ 510
        //
        // El valor va a la derecha de la etiqueta (desde x≈160 en original →
        // 530*160/900≈94
        // hasta el borde derecho de la tarjeta ≈ x original 870 → scaled ≈ 512)

        // Si fecha y horario vinieron invertidos (horario contiene fecha con '/' y
        // fecha contiene ':' o rango)
        if (horario != null && horario.contains("/") && fecha != null && (fecha.contains(":") || fecha.contains("-"))) {
            String tmp = horario;
            horario = fecha;
            fecha = tmp;
        }

        // Validar que el horario sea una hora real (HH:MM - HH:MM) y no una fecha (con
        // "/")
        // ni un valor vacío/nulo. Si no es válido, mostrar texto genérico.
        boolean horarioEsValido = horario != null
                && !horario.isBlank()
                && !horario.contains("/")
                && (horario.contains(":") || horario.contains("-"));
        String horarioMostrar = horarioEsValido ? horario.trim() : "Turno asignado";

        agregarValor(panelImagen, espacio, 280, 275, 230, 26);
        agregarValor(panelImagen, horarioMostrar, 280, 315, 230, 26);
        agregarValor(panelImagen, fecha, 280, 355, 230, 26);
        agregarValor(panelImagen, metodoPago, 280, 388, 230, 26);

        // Código de reserva sobre la sección QR
        agregarValorPequeno(panelImagen, "#" + codigoReserva, 210, 583, 200, 20);

        // ── Agregar al root ──────────────────────────────────────────────────
        root.add(panelImagen);

        // ── Barra de botones ─────────────────────────────────────────────────
        root.add(crearBarraBotones());

        setContentPane(root);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers para superponer texto
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Agrega una JLabel de valor (negrita azul) en las coordenadas dadas
     * sobre el panel de imagen, con fondo semitransparente para legibilidad.
     */
    private void agregarValor(JPanel panel, String texto, int x, int y, int w, int h) {
        JLabel lbl = new JLabel(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                // Fondo blanco semitransparente para legibilidad sobre la imagen
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 210));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lbl.setBounds(x, y, w, h);
        lbl.setFont(new Font("Arial", Font.BOLD, 13));
        lbl.setForeground(TEXTO_VALOR);
        lbl.setOpaque(false);
        lbl.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        panel.add(lbl);
    }

    /** Valor pequeño para el código de reserva */
    private void agregarValorPequeno(JPanel panel, String texto, int x, int y, int w, int h) {
        JLabel lbl = new JLabel(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(255, 255, 255, 180));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 4, 4);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lbl.setBounds(x, y, w, h);
        lbl.setFont(new Font("Monospaced", Font.BOLD, 13));
        lbl.setForeground(AZUL_INSTITUCIONAL);
        lbl.setOpaque(false);
        lbl.setBorder(BorderFactory.createEmptyBorder(1, 6, 1, 6));
        panel.add(lbl);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Barra de botones con estilo moderno y cápsulas redondeadas
    // ─────────────────────────────────────────────────────────────────────────

    private JPanel crearBarraBotones() {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 11));
        barra.setBackground(new Color(248, 250, 252));
        barra.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)));
        barra.setMaximumSize(new Dimension(Integer.MAX_VALUE, BTN_BAR_H));
        barra.setMinimumSize(new Dimension(TICKET_W, BTN_BAR_H));

        // Botón CERRAR — Estilo cápsula Outline / Secundario
        JButton btnCerrar = new JButton("Cerrar") {
            private final RippleButton.Animator ripple = new RippleButton.Animator(this, new Color(71, 85, 105, 50));

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean hover = getModel().isRollover();
                boolean press = getModel().isPressed();

                g2.setColor(press ? new Color(226, 232, 240) : (hover ? new Color(241, 245, 249) : Color.WHITE));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);

                g2.setColor(hover ? new Color(148, 163, 184) : new Color(203, 213, 225));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);

                g2.dispose();
                super.paintComponent(g);
                ripple.paint(g, 18);
            }
        };
        btnCerrar.setForeground(new Color(71, 85, 105));
        btnCerrar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCerrar.setPreferredSize(new Dimension(120, 40));
        btnCerrar.setOpaque(false);
        btnCerrar.setContentAreaFilled(false);
        btnCerrar.setBorderPainted(false);
        btnCerrar.setFocusPainted(false);
        btnCerrar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCerrar.addActionListener(e -> dispose());

        // Botón DESCARGAR — Estilo cápsula Primaria con ícono y azul institucional
        JButton btnDescargar = new JButton("📥  Descargar (JPG)") {
            private final RippleButton.Animator ripple = new RippleButton.Animator(this, new Color(255, 255, 255, 90));

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean hover = getModel().isRollover();
                boolean press = getModel().isPressed();

                Color base = press ? new Color(10, 56, 128) : (hover ? new Color(21, 101, 192) : AZUL_INSTITUCIONAL);
                g2.setColor(base);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);

                if (hover) {
                    g2.setColor(new Color(255, 255, 255, 30));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                }

                g2.dispose();
                super.paintComponent(g);
                ripple.paint(g, 18);
            }
        };
        btnDescargar.setForeground(Color.WHITE);
        btnDescargar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnDescargar.setPreferredSize(new Dimension(220, 40));
        btnDescargar.setOpaque(false);
        btnDescargar.setContentAreaFilled(false);
        btnDescargar.setBorderPainted(false);
        btnDescargar.setFocusPainted(false);
        btnDescargar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnDescargar.addActionListener(e -> descargarComoJPG());

        barra.add(btnCerrar);
        barra.add(btnDescargar);
        return barra;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Descarga como JPG — captura solo el panelImagen
    // ─────────────────────────────────────────────────────────────────────────

    private void descargarComoJPG() {
        int w = panelImagen.getWidth();
        int h = panelImagen.getHeight();

        // Renderizar el panel a un BufferedImage RGB (sin canal alpha para JPG)
        BufferedImage imagen = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = imagen.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, w, h);
        panelImagen.printAll(g2);
        g2.dispose();

        // Nombre por defecto con código y timestamp
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String nombreArchivo = "Ticket_Alquiler_" + codigoReserva + "_" + timestamp + ".jpg";

        // Selector de destino
        JFileChooser chooser = new JFileChooser(
                System.getProperty("user.home") + File.separator + "Downloads");
        chooser.setDialogTitle("Guardar comprobante de alquiler");
        chooser.setSelectedFile(new File(chooser.getCurrentDirectory(), nombreArchivo));
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Imagen JPG", "jpg", "jpeg"));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File destino = chooser.getSelectedFile();
            if (!destino.getName().toLowerCase().endsWith(".jpg") &&
                    !destino.getName().toLowerCase().endsWith(".jpeg")) {
                destino = new File(destino.getAbsolutePath() + ".jpg");
            }
            try {
                // Calidad JPG alta (0.95)
                javax.imageio.ImageWriter writer = javax.imageio.ImageIO.getImageWritersByFormatName("jpg").next();
                javax.imageio.ImageWriteParam param = writer.getDefaultWriteParam();
                param.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(0.95f);
                try (javax.imageio.stream.FileImageOutputStream out = new javax.imageio.stream.FileImageOutputStream(
                        destino)) {
                    writer.setOutput(out);
                    writer.write(null,
                            new javax.imageio.IIOImage(imagen, null, null), param);
                }
                writer.dispose();
                DialogoUtil.exito(this, "✅ Ticket guardado en:\n" + destino.getAbsolutePath(), "Descarga exitosa");
            } catch (Exception ex) {
                DialogoUtil.error(this, "❌ Error al guardar: " + ex.getMessage(), "Error");
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Utilidades
    // ─────────────────────────────────────────────────────────────────────────

    private String generarCodigo() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random rnd = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            if (i == 4)
                sb.append('-');
            sb.append(chars.charAt(rnd.nextInt(chars.length())));
        }
        return sb.toString();
    }

    @Override
    public void setVisible(boolean b) {
        if (b) {
            setLocationRelativeTo(null);
        }
        super.setVisible(b);
    }
}
