package Interfaces;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Random;

/**
 * Comprobante digital de REEMBOLSO.
 * Usa la imagen plantilla del polideportivo como fondo y superpone los datos
 * del alquiler cancelado en las posiciones correspondientes a cada campo.
 * Incluye botones CERRAR y DESCARGAR (JPG).
 */
public class TicketRembolso extends JDialog {

    // -- Colores institucionales
    private static final Color AZUL_INSTITUCIONAL = new Color(13, 71, 161);
    private static final Color TEXTO_VALOR = new Color(15, 40, 100);

    // -- Dimensiones del ticket (imagen vertical ~680x930 -> mostrada a 530x750)
    private static final int TICKET_W = 530;
    private static final int TICKET_H = 750;
    private static final int BTN_BAR_H = 62;
    private static final int DIALOG_W = TICKET_W + 10;
    private static final int DIALOG_H = TICKET_H + BTN_BAR_H + 10;

    private final String codigoRembolso;
    private JPanel panelImagen;

    public TicketRembolso(Frame parent,
            String espacio,
            String horario,
            String fechaTurno,
            String metodoPago,
            String dniTitular) {
        super(parent, "Comprobante de Reembolso", true);
        this.codigoRembolso = generarCodigo();
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));
        buildUI(espacio, horario, fechaTurno, metodoPago);
        setSize(DIALOG_W, DIALOG_H);
        setLocationRelativeTo(null);
        setShape(new RoundRectangle2D.Double(0, 0, DIALOG_W, DIALOG_H, 20, 20));
    }

    private void buildUI(String espacio, String horario, String fechaTurno, String metodoPago) {
        Image imgFondo = null;
        try {
            imgFondo = new ImageIcon(
                    getClass().getResource("/Imagenes/jpg_socio-cliente_2.png")).getImage();
        } catch (Exception ex) {
            System.err.println("No se pudo cargar imagen del ticket de reembolso: " + ex.getMessage());
        }
        final Image fondo = imgFondo;

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(Color.WHITE);

        // Panel de imagen con datos superpuestos
        // Imagen plantilla: ~680x930 px originales -> escalada a 530x750 px.
        // Escala H: 530/680 = 0.779 | Escala V: 750/930 = 0.806
        //
        // Posiciones de los valores (a la DERECHA de cada etiqueta en la imagen):
        // Reserva original x=290, y=383
        // Horario x=290, y=428
        // Fecha del alquiler x=290, y=472
        // Metodo de pago x=290, y=516
        // Codigo de reembolso x=165, y=625
        panelImagen = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                if (fondo != null) {
                    g2.drawImage(fondo, 0, 0, getWidth(), getHeight(), this);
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

        agregarValor(panelImagen, espacio, 275, 312, 220, 26);
        agregarValor(panelImagen, horario, 277, 347, 220, 26);
        agregarValor(panelImagen, fechaTurno, 277, 380, 220, 26);
        agregarValor(panelImagen, metodoPago, 277, 412, 220, 26);
        agregarValorPequeno(panelImagen, codigoRembolso, 105, 563, 220, 20);

        root.add(panelImagen);
        root.add(crearBarraBotones());
        setContentPane(root);
    }

    private void agregarValor(JPanel panel, String texto, int x, int y, int w, int h) {
        JLabel lbl = new JLabel(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 200));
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

    private void agregarValorPequeno(JPanel panel, String texto, int x, int y, int w, int h) {
        JLabel lbl = new JLabel(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(255, 255, 255, 160));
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

    private JPanel crearBarraBotones() {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 11));
        barra.setBackground(new Color(248, 250, 252));
        barra.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)));
        barra.setMaximumSize(new Dimension(Integer.MAX_VALUE, BTN_BAR_H));
        barra.setMinimumSize(new Dimension(TICKET_W, BTN_BAR_H));

        // Botón CERRAR — Cápsula Outline / Secundario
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

        // Botón DESCARGAR — Cápsula Verde Institucional con ícono
        JButton btnDescargar = new JButton("📥  Descargar (JPG)") {
            private final RippleButton.Animator ripple = new RippleButton.Animator(this, new Color(255, 255, 255, 90));
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean hover = getModel().isRollover();
                boolean press = getModel().isPressed();

                Color base = press ? new Color(20, 83, 45) : (hover ? new Color(22, 163, 74) : new Color(21, 128, 61));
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

    private void descargarComoJPG() {
        int w = panelImagen.getWidth();
        int h = panelImagen.getHeight();

        BufferedImage imagen = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = imagen.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, w, h);
        panelImagen.printAll(g2);
        g2.dispose();

        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String nombreArchivo = "Rembolso_" + codigoRembolso + "_" + timestamp + ".jpg";

        JFileChooser chooser = new JFileChooser(
                System.getProperty("user.home") + File.separator + "Downloads");
        chooser.setDialogTitle("Guardar comprobante de reembolso");
        chooser.setSelectedFile(new File(chooser.getCurrentDirectory(), nombreArchivo));
        chooser.setFileFilter(
                new javax.swing.filechooser.FileNameExtensionFilter("Imagen JPG", "jpg", "jpeg"));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File destino = chooser.getSelectedFile();
            if (!destino.getName().toLowerCase().endsWith(".jpg") &&
                    !destino.getName().toLowerCase().endsWith(".jpeg")) {
                destino = new File(destino.getAbsolutePath() + ".jpg");
            }
            try {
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
                DialogoUtil.exito(this, "Comprobante de reembolso guardado en:\n" + destino.getAbsolutePath(), "Descarga exitosa");
            } catch (Exception ex) {
                DialogoUtil.error(this, "Error al guardar: " + ex.getMessage(), "Error");
            }
        }
    }

    private String generarCodigo() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random rnd = new Random();
        StringBuilder sb = new StringBuilder("RMB-");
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
