package Interfaces;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;

/**
 * Diálogo obligatorio para que el cliente/socio suba su comprobante de pago
 * en formato JPG / JPEG / PNG al seleccionar el método de Transferencia bancaria.
 */
public class DialogoSubirComprobante extends JDialog {

    private static final Color COLOR_PRIMARIO = new Color(114, 16, 16);
    private static final Color AZUL_OSCURO    = new Color(10, 31, 66);
    private static final Color VERDE_CONFIRMAR= new Color(22, 163, 74);
    private static final Color TEXTO_TITULO   = new Color(20, 25, 45);

    public static class ComprobanteAdjunto {
        public final byte[] bytes;
        public final String nombreArchivo;

        public ComprobanteAdjunto(byte[] bytes, String nombreArchivo) {
            this.bytes = bytes;
            this.nombreArchivo = nombreArchivo;
        }
    }

    private ComprobanteAdjunto resultado = null;
    private File archivoSeleccionado = null;
    private JLabel lblPreview;
    private JLabel lblInfoArchivo;
    private JButton btnConfirmar;

    public static ComprobanteAdjunto pedirComprobante(Window padre, String concepto, int monto) {
        DialogoSubirComprobante dlg = new DialogoSubirComprobante(padre, concepto, monto);
        dlg.setVisible(true);
        return dlg.resultado;
    }

    public DialogoSubirComprobante(Window padre, String concepto, int monto) {
        super(padre, "Adjuntar Comprobante de Transferencia", ModalityType.APPLICATION_MODAL);
        initComponents(concepto, monto);
    }

    private void initComponents(String concepto, int monto) {
        setUndecorated(true);
        setSize(560, 580);
        setLocationRelativeTo(getOwner());

        JPanel panelRaiz = new JPanel(new BorderLayout(0, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Fondo degradado claro
                GradientPaint gp = new GradientPaint(0, 0, new Color(255, 255, 255),
                        0, getHeight(), new Color(242, 246, 252));
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                // Borde guinda institucional
                g2.setColor(COLOR_PRIMARIO);
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 18, 18);
                g2.dispose();
            }
        };
        panelRaiz.setBorder(new EmptyBorder(18, 22, 18, 22));

        // ── Cabecera ────────────────────────────────────────────────────────
        JPanel panelCabecera = new JPanel(new BorderLayout(10, 0));
        panelCabecera.setOpaque(false);

        JLabel lblIcono = new JLabel("📄");
        lblIcono.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 28));
        panelCabecera.add(lblIcono, BorderLayout.WEST);

        JPanel panelTitulos = new JPanel(new GridLayout(2, 1, 0, 2));
        panelTitulos.setOpaque(false);

        JLabel lblTit = new JLabel("SUBIR COMPROBANTE DE TRANSFERENCIA");
        lblTit.setFont(new Font("Arial Black", Font.BOLD, 14));
        lblTit.setForeground(COLOR_PRIMARIO);
        panelTitulos.add(lblTit);

        String montoFmt = "$" + String.format("%,d", monto).replace(",", ".");
        JLabel lblSub = new JLabel("<html><b>Trámite:</b> " + concepto + " &nbsp;|&nbsp; <b>Total:</b> " + montoFmt + "</html>");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(AZUL_OSCURO);
        panelTitulos.add(lblSub);

        panelCabecera.add(panelTitulos, BorderLayout.CENTER);

        JButton btnX = BotonVentana.crearCerrar();
        btnX.addActionListener(e -> {
            resultado = null;
            dispose();
        });
        panelCabecera.add(btnX, BorderLayout.EAST);

        panelRaiz.add(panelCabecera, BorderLayout.NORTH);

        // ── Centro: Instrucciones + Botón Selección + Área de Vista Previa ──
        JPanel panelCentro = new JPanel(null);
        panelCentro.setOpaque(false);
        panelCentro.setPreferredSize(new Dimension(516, 420));

        JLabel lblAviso = new JLabel("<html><div style='text-align:center; color:#2c3e50; font-size:11px;'>"
                + "<b>Requisito obligatorio:</b> Para verificar y autorizar el pago por transferencia bancaria,<br>"
                + "debes subir una foto o captura clara del comprobante emitido por tu banco o billetera virtual."
                + "</div></html>", SwingConstants.CENTER);
        lblAviso.setBounds(10, 8, 496, 32);
        panelCentro.add(lblAviso);

        // Botón Elegir Archivo
        JButton btnElegir = new JButton("📁  Seleccionar imagen del comprobante (JPG)") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed()) {
                    g2.setColor(AZUL_OSCURO.darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(new Color(20, 50, 100));
                } else {
                    g2.setColor(AZUL_OSCURO);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnElegir.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnElegir.setForeground(Color.WHITE);
        btnElegir.setContentAreaFilled(false);
        btnElegir.setBorderPainted(false);
        btnElegir.setFocusPainted(false);
        btnElegir.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnElegir.setBounds(88, 48, 340, 36);
        btnElegir.addActionListener(e -> seleccionarArchivo());
        panelCentro.add(btnElegir);

        // Caja de vista previa
        JPanel panelCajaPreview = new JPanel(new BorderLayout());
        panelCajaPreview.setBounds(88, 92, 340, 240);
        panelCajaPreview.setBackground(Color.WHITE);
        panelCajaPreview.setBorder(BorderFactory.createDashedBorder(new Color(160, 180, 210), 2f, 4f, 2f, true));

        lblPreview = new JLabel("<html><center style='color:#7f8c8d; font-size:11px;'>"
                + "📷<br>Aún no se ha seleccionado ninguna imagen.<br>Hacé clic en el botón de arriba para elegir tu comprobante.<br>"
                + "<span style='font-size:9px; color:#95a5a6;'>(Formatos admitidos: .jpg, .jpeg, .png)</span>"
                + "</center></html>", SwingConstants.CENTER);
        lblPreview.setHorizontalAlignment(SwingConstants.CENTER);
        panelCajaPreview.add(lblPreview, BorderLayout.CENTER);
        panelCentro.add(panelCajaPreview);

        lblInfoArchivo = new JLabel("Ningún archivo seleccionado", SwingConstants.CENTER);
        lblInfoArchivo.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblInfoArchivo.setForeground(new Color(90, 105, 125));
        lblInfoArchivo.setBounds(10, 338, 496, 20);
        panelCentro.add(lblInfoArchivo);

        panelRaiz.add(panelCentro, BorderLayout.CENTER);

        // ── Pie: Botones Cancelar / Confirmar ─────────────────────────────────
        JPanel panelPie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        panelPie.setOpaque(false);

        JButton btnCancelar = new JButton("Cancelar");
        btnCancelar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnCancelar.setForeground(new Color(70, 80, 100));
        btnCancelar.setBackground(new Color(230, 235, 245));
        btnCancelar.setFocusPainted(false);
        btnCancelar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCancelar.setPreferredSize(new Dimension(100, 36));
        btnCancelar.addActionListener(e -> {
            resultado = null;
            dispose();
        });
        panelPie.add(btnCancelar);

        btnConfirmar = new JButton("Confirmar y Enviar Comprobante") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (!isEnabled()) {
                    g2.setColor(new Color(180, 190, 205));
                } else if (getModel().isPressed()) {
                    g2.setColor(VERDE_CONFIRMAR.darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(new Color(34, 197, 94));
                } else {
                    g2.setColor(VERDE_CONFIRMAR);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnConfirmar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnConfirmar.setForeground(Color.WHITE);
        btnConfirmar.setContentAreaFilled(false);
        btnConfirmar.setBorderPainted(false);
        btnConfirmar.setFocusPainted(false);
        btnConfirmar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnConfirmar.setPreferredSize(new Dimension(240, 36));
        btnConfirmar.setEnabled(false); // Deshabilitado hasta que elija una imagen
        btnConfirmar.addActionListener(e -> confirmarEnvio());
        panelPie.add(btnConfirmar);

        panelRaiz.add(panelPie, BorderLayout.SOUTH);

        setContentPane(panelRaiz);
    }

    private void seleccionarArchivo() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Seleccionar comprobante de transferencia");
        fc.setAcceptAllFileFilterUsed(false);
        FileNameExtensionFilter filtro = new FileNameExtensionFilter("Imágenes de comprobante (*.jpg, *.jpeg, *.png)", "jpg", "jpeg", "png");
        fc.addChoosableFileFilter(filtro);

        int res = fc.showOpenDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            if (f != null && f.exists() && f.isFile()) {
                String nom = f.getName().toLowerCase();
                if (!nom.endsWith(".jpg") && !nom.endsWith(".jpeg") && !nom.endsWith(".png")) {
                    DialogoUtil.advertencia(this,
                            "El archivo seleccionado debe ser una imagen en formato JPG, JPEG o PNG.",
                            "Formato no admitido");
                    return;
                }

                // Cargar vista previa
                try {
                    BufferedImage img = ImageIO.read(f);
                    if (img == null) {
                        DialogoUtil.error(this,
                                "No se pudo leer la imagen seleccionada. Verificá que sea un archivo válido.",
                                "Error de imagen");
                        return;
                    }

                    archivoSeleccionado = f;

                    // Escalar imagen proporcionalmente a la caja (330x230)
                    int maxW = 330;
                    int maxH = 230;
                    int origW = img.getWidth();
                    int origH = img.getHeight();
                    double scale = Math.min((double) maxW / origW, (double) maxH / origH);
                    int newW = (int) (origW * scale);
                    int newH = (int) (origH * scale);

                    Image thumb = img.getScaledInstance(newW, newH, Image.SCALE_SMOOTH);
                    lblPreview.setIcon(new ImageIcon(thumb));
                    lblPreview.setText("");

                    long kb = f.length() / 1024;
                    lblInfoArchivo.setText("✓ " + f.getName() + " (" + kb + " KB) — Imagen cargada correctamente");
                    lblInfoArchivo.setForeground(VERDE_CONFIRMAR);

                    btnConfirmar.setEnabled(true);

                } catch (Exception ex) {
                    DialogoUtil.error(this,
                            "Error al procesar el archivo: " + ex.getMessage(),
                            "Error");
                }
            }
        }
    }

    private void confirmarEnvio() {
        if (archivoSeleccionado == null || !archivoSeleccionado.exists()) {
            DialogoUtil.advertencia(this,
                    "Debes seleccionar una imagen válida del comprobante antes de confirmar.",
                    "Comprobante requerido");
            return;
        }

        try {
            byte[] bytes = Files.readAllBytes(archivoSeleccionado.toPath());
            if (bytes.length == 0) {
                DialogoUtil.error(this, "El archivo seleccionado está vacío.", "Error");
                return;
            }
            if (bytes.length > 12 * 1024 * 1024) { // Límite de 12 MB
                DialogoUtil.advertencia(this,
                        "La imagen es demasiado pesada (" + (bytes.length / (1024 * 1024)) + " MB). El límite máximo es 12 MB.",
                        "Archivo muy grande");
                return;
            }

            resultado = new ComprobanteAdjunto(bytes, archivoSeleccionado.getName());
            dispose();

        } catch (Exception ex) {
            DialogoUtil.error(this,
                    "Error al leer el comprobante: " + ex.getMessage(),
                    "Error de lectura");
        }
    }
}

