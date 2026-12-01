package Interfaces;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

/**
 * Visor de Comprobante de Transferencia para el Administrador.
 * Muestra la imagen completa subida por el usuario con datos del pago.
 */
public class DialogoVerComprobante extends JDialog {

    private static final Color COLOR_PRIMARIO = new Color(114, 16, 16);
    private static final Color AZUL_OSCURO    = new Color(10, 31, 66);

    public static void mostrar(Window padre, byte[] imageBytes, String nombreTitular, String dni,
                               String concepto, String montoStr, String fecha, String nombreArchivo) {
        if (imageBytes == null || imageBytes.length == 0) {
            DialogoUtil.info(padre,
                    "No se encontró ninguna imagen de comprobante adjunta para este pago.",
                    "Sin comprobante");
            return;
        }

        DialogoVerComprobante dlg = new DialogoVerComprobante(padre, imageBytes, nombreTitular, dni, concepto, montoStr, fecha, nombreArchivo);
        dlg.setVisible(true);
    }

    public DialogoVerComprobante(Window padre, byte[] imageBytes, String nombreTitular, String dni,
                                 String concepto, String montoStr, String fecha, String nombreArchivo) {
        super(padre, "Comprobante de Transferencia Adjunto", ModalityType.APPLICATION_MODAL);
        initComponents(imageBytes, nombreTitular, dni, concepto, montoStr, fecha, nombreArchivo);
    }

    private void initComponents(byte[] imageBytes, String nombreTitular, String dni,
                                String concepto, String montoStr, String fecha, String nombreArchivo) {
        setUndecorated(true);
        setSize(780, 680);
        setLocationRelativeTo(getOwner());

        JPanel panelRaiz = new JPanel(new BorderLayout(0, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(COLOR_PRIMARIO);
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
                g2.dispose();
            }
        };
        panelRaiz.setBorder(new EmptyBorder(16, 20, 16, 20));

        // ── Cabecera ────────────────────────────────────────────────────────
        JPanel panelCabecera = new JPanel(new BorderLayout(10, 0));
        panelCabecera.setOpaque(false);

        JLabel lblIcono = new JLabel("🔍");
        lblIcono.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 26));
        panelCabecera.add(lblIcono, BorderLayout.WEST);

        JPanel panelTextos = new JPanel(new GridLayout(2, 1, 0, 2));
        panelTextos.setOpaque(false);

        JLabel lblTit = new JLabel("COMPROBANTE DE TRANSFERENCIA BANCARIA");
        lblTit.setFont(new Font("Arial Black", Font.BOLD, 14));
        lblTit.setForeground(COLOR_PRIMARIO);
        panelTextos.add(lblTit);

        String desc = "Titular: " + nombreTitular + " (DNI " + dni + ") | " + concepto + " (" + montoStr + ") | " + fecha;
        JLabel lblSub = new JLabel(desc);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(AZUL_OSCURO);
        panelTextos.add(lblSub);

        panelCabecera.add(panelTextos, BorderLayout.CENTER);

        JButton btnX = BotonVentana.crearCerrar();
        btnX.addActionListener(e -> dispose());
        panelCabecera.add(btnX, BorderLayout.EAST);

        panelRaiz.add(panelCabecera, BorderLayout.NORTH);

        // ── Centro: Imagen dentro de JScrollPane ─────────────────────────────
        BufferedImage bImg = null;
        try {
            bImg = ImageIO.read(new ByteArrayInputStream(imageBytes));
        } catch (Exception ex) {
            System.err.println("Error al decodificar imagen del comprobante: " + ex.getMessage());
        }

        JLabel lblImg = new JLabel();
        lblImg.setHorizontalAlignment(SwingConstants.CENTER);

        if (bImg != null) {
            int origW = bImg.getWidth();
            int origH = bImg.getHeight();

            // Si es muy grande, escalar para que entre inicialmente en el viewport (720x540)
            int targetW = 720;
            int targetH = 540;
            if (origW > targetW || origH > targetH) {
                double scale = Math.min((double) targetW / origW, (double) targetH / origH);
                int scW = (int) (origW * scale);
                int scH = (int) (origH * scale);
                Image sc = bImg.getScaledInstance(scW, scH, Image.SCALE_SMOOTH);
                lblImg.setIcon(new ImageIcon(sc));
            } else {
                lblImg.setIcon(new ImageIcon(bImg));
            }
        } else {
            lblImg.setText("<html><center style='color:#e74c3c;'>No se pudo cargar la vista previa de la imagen.</center></html>");
        }

        JScrollPane scroll = new JScrollPane(lblImg);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(210, 220, 235), 1));
        scroll.getViewport().setBackground(new Color(245, 248, 252));
        panelRaiz.add(scroll, BorderLayout.CENTER);

        // ── Pie ─────────────────────────────────────────────────────────────
        JPanel panelPie = new JPanel(new BorderLayout(10, 0));
        panelPie.setOpaque(false);
        panelPie.setBorder(new EmptyBorder(10, 4, 0, 4));

        String infoNom = (nombreArchivo != null && !nombreArchivo.isBlank()) ? "Archivo: " + nombreArchivo : "Comprobante digital adjunto";
        JLabel lblArchivo = new JLabel(infoNom + " (" + (imageBytes.length / 1024) + " KB)");
        lblArchivo.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblArchivo.setForeground(new Color(110, 120, 140));
        panelPie.add(lblArchivo, BorderLayout.WEST);

        JButton btnCerrar = new JButton("Cerrar Visor") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isPressed() ? AZUL_OSCURO.darker() : getModel().isRollover() ? new Color(20, 50, 100) : AZUL_OSCURO);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnCerrar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnCerrar.setForeground(Color.WHITE);
        btnCerrar.setContentAreaFilled(false);
        btnCerrar.setBorderPainted(false);
        btnCerrar.setFocusPainted(false);
        btnCerrar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCerrar.setPreferredSize(new Dimension(120, 34));
        btnCerrar.addActionListener(e -> dispose());
        panelPie.add(btnCerrar, BorderLayout.EAST);

        panelRaiz.add(panelPie, BorderLayout.SOUTH);

        setContentPane(panelRaiz);
    }
}

