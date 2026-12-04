package Interfaces;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.ByteLookupTable;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.awt.image.LookupOp;
import java.io.File;
import java.io.InputStream;
import java.net.URL;

/**
 * Motor centralizado de procesado y renderizado de imágenes en máxima definición
 * para Yguana Boxing Club.
 *
 * Soluciona el pixelado de Java Swing mediante:
 * 1. Carga sin pérdidas con ImageIO en BufferedImage directo.
 * 2. Curva inteligente de claridad/iluminación que aclara sombras y medios tonos
 *    sin quemar blancos ni alterar recuadros claros.
 * 3. Escalado progresivo multipaso (bicúbico por etapas) que evita el aliasing
 *    al reducir imágenes 2K/3K (2752x1536 o 1672x941).
 * 4. Máscara de enfoque suave (Unsharp Mask 3x3) para máxima nitidez en textos y bordes.
 * 5. Renderizado nativo 1:1 en píxeles físicos reales del monitor (soporte HiDPI 100%/125%/150%).
 */
public final class ImagenCalidadUtil {

    // Tamaño HD 16:9 óptimo que aprovecha mucha más definición que 1000x563 y entra en cualquier notebook
    private static final int ANCHO_BASE_HD = 1200;
    private static final int ALTO_BASE_HD = 675;

    private ImagenCalidadUtil() {
    }

    /**
     * Calcula el tamaño óptimo 16:9 de ventana adaptándose a la resolución de pantalla del usuario.
     */
    public static Dimension obtenerTamanoOptimoVentana() {
        try {
            Rectangle areaUtil = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getMaximumWindowBounds();
            int maxW = (int) (areaUtil.width * 0.88);
            int maxH = (int) (areaUtil.height * 0.88);

            int w = Math.min(ANCHO_BASE_HD, maxW);
            int h = (int) Math.round(w * (941.0 / 1672.0));
            if (h > maxH) {
                h = maxH;
                w = (int) Math.round(h * (1672.0 / 941.0));
            }
            return new Dimension(Math.max(1000, w), Math.max(563, h));
        } catch (Exception e) {
            return new Dimension(ANCHO_BASE_HD, ALTO_BASE_HD);
        }
    }

    /**
     * Carga una imagen desde el classpath o carpeta src/Imagenes y aplica mejora de claridad/luz.
     *
     * @param nombreArchivo nombre del archivo dentro de Imagenes (ej: "Inicio_jpg.png")
     * @param gammaClaridad valor menor a 1.0 aclara sombras y medios tonos (ej: 0.84 aclara bastante,
     *                      0.90 aclara moderado, 1.0 mantiene brillo original).
     */
    public static BufferedImage cargarImagenOptimizada(String nombreArchivo, double gammaClaridad) {
        return cargarImagenOptimizada(nombreArchivo, gammaClaridad, null);
    }

    /**
     * Igual que {@link #cargarImagenOptimizada(String, double)}, pero permite retocar la imagen
     * original (por ejemplo, borrar datos de muestra) antes de aclararla y escalarla.
     */
    public static BufferedImage cargarImagenOptimizada(String nombreArchivo, double gammaClaridad,
            java.util.function.Consumer<BufferedImage> retoque) {
        BufferedImage raw = leerBufferedImage(nombreArchivo);
        if (raw == null) {
            return null;
        }
        BufferedImage rgb = asegurarFormatoRGB(raw);
        if (retoque != null) {
            retoque.accept(rgb);
        }
        if (gammaClaridad > 0.0 && Math.abs(gammaClaridad - 1.0) > 0.01) {
            return aclararSombrasYMediosTonos(rgb, gammaClaridad);
        }
        return rgb;
    }

    private static BufferedImage leerBufferedImage(String nombreArchivo) {
        try {
            URL url = ImagenCalidadUtil.class.getResource("/Imagenes/" + nombreArchivo);
            if (url != null) {
                try (InputStream in = url.openStream()) {
                    BufferedImage img = ImageIO.read(in);
                    if (img != null) return img;
                }
            }
            File f1 = new File("src/Imagenes/" + nombreArchivo);
            if (!f1.exists()) {
                f1 = new File("App-Yguana/src/Imagenes/" + nombreArchivo);
            }
            if (f1.exists()) {
                return ImageIO.read(f1);
            }
        } catch (Exception e) {
            System.err.println("No se pudo leer imagen optimizada '" + nombreArchivo + "': " + e.getMessage());
        }
        return null;
    }

    private static BufferedImage asegurarFormatoRGB(BufferedImage src) {
        if (src.getType() == BufferedImage.TYPE_INT_RGB) {
            return src;
        }
        BufferedImage copia = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = copia.createGraphics();
        g2.setColor(Color.BLACK);
        g2.fillRect(0, 0, src.getWidth(), src.getHeight());
        g2.drawImage(src, 0, 0, null);
        g2.dispose();
        return copia;
    }

    /**
     * Levanta suavemente la iluminación de las zonas oscuras y tonos medios mediante una
     * curva gamma protegida en altas luces (>= 220), evitando quemar tarjetas blancas o textos claros.
     */
    public static BufferedImage aclararSombrasYMediosTonos(BufferedImage src, double gamma) {
        byte[] lut = new byte[256];
        for (int i = 0; i < 256; i++) {
            double norm = i / 255.0;
            double lifted = Math.pow(norm, gamma) * 255.0;
            // Proteger altas luces (210..255) para no lavar tarjetas blancas ni textos guía
            double valorFinal;
            if (i >= 210) {
                double t = (i - 210) / 45.0; // 0 en 210 -> 1 en 255
                valorFinal = lifted * (1.0 - t) + i * t;
            } else {
                valorFinal = lifted;
            }
            int v = Math.max(0, Math.min(255, (int) Math.round(valorFinal)));
            lut[i] = (byte) v;
        }
        LookupOp op = new LookupOp(new ByteLookupTable(0, lut), null);
        BufferedImage dest = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        op.filter(src, dest);
        return dest;
    }

    /**
     * Escala una imagen de alta resolución en múltiples pasos progresivos bicúbicos (nunca baja
     * más de 35% por paso) y aplica micro-enfoque final para eliminar cualquier rastro de pixelado.
     */
    public static BufferedImage escalarProgresivoNitido(BufferedImage src, int targetW, int targetH, float nitidez) {
        if (src == null || targetW <= 0 || targetH <= 0) {
            return src;
        }

        int curW = src.getWidth();
        int curH = src.getHeight();
        BufferedImage actual = src;

        // Reducción progresiva por etapas (evita el pixelado de reducción directa de 2752px)
        while (curW > targetW * 1.45 || curH > targetH * 1.45) {
            curW = Math.max(targetW, (int) Math.round(curW * 0.68));
            curH = Math.max(targetH, (int) Math.round(curH * 0.68));
            actual = pasoBicubico(actual, curW, curH);
        }

        if (curW != targetW || curH != targetH) {
            actual = pasoBicubico(actual, targetW, targetH);
        }

        if (nitidez > 0.01f) {
            actual = aplicarNitidezSuave(actual, nitidez);
        }
        return actual;
    }

    private static BufferedImage pasoBicubico(BufferedImage img, int w, int h) {
        BufferedImage tmp = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = tmp.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_DITHERING, RenderingHints.VALUE_DITHER_ENABLE);
        g2.drawImage(img, 0, 0, w, h, null);
        g2.dispose();
        return tmp;
    }

    private static BufferedImage aplicarNitidezSuave(BufferedImage src, float s) {
        float centro = 1.0f + 4.0f * s;
        float[] matriz = {
                0f, -s, 0f,
                -s, centro, -s,
                0f, -s, 0f
        };
        ConvolveOp op = new ConvolveOp(new Kernel(3, 3, matriz), ConvolveOp.EDGE_NO_OP, null);
        BufferedImage dest = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        op.filter(src, dest);
        return dest;
    }

    /**
     * Crea un JPanel de fondo que cachea y dibuja la imagen a resolución nativa HiDPI del monitor
     * usando escalado progresivo y filtro de nitidez.
     */
    public static JPanel crearPanelFondoNitido(final BufferedImage imgFuente, final float nitidez) {
        return new JPanel(null) {
            private BufferedImage cacheEscalada = null;
            private int cachePhysW = -1;
            private int cachePhysH = -1;

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int w = getWidth();
                int h = getHeight();
                if (w <= 0 || h <= 0) {
                    return;
                }
                if (imgFuente == null) {
                    g.setColor(new Color(22, 26, 22));
                    g.fillRect(0, 0, w, h);
                    return;
                }

                Graphics2D g2 = (Graphics2D) g.create();
                AffineTransform tx = g2.getTransform();
                double dpiX = Math.hypot(tx.getScaleX(), tx.getShearY());
                double dpiY = Math.hypot(tx.getShearX(), tx.getScaleY());
                if (dpiX <= 0.0) dpiX = 1.0;
                if (dpiY <= 0.0) dpiY = 1.0;

                int physW = Math.max(1, (int) Math.round(w * dpiX));
                int physH = Math.max(1, (int) Math.round(h * dpiY));

                if (cacheEscalada == null || cachePhysW != physW || cachePhysH != physH) {
                    cacheEscalada = escalarProgresivoNitido(imgFuente, physW, physH, nitidez);
                    cachePhysW = physW;
                    cachePhysH = physH;
                }

                // Dibujar 1:1 en píxeles físicos reales del monitor sin re-estiramiento borroso
                g2.scale(1.0 / dpiX, 1.0 / dpiY);
                g2.drawImage(cacheEscalada, 0, 0, null);
                g2.dispose();
            }
        };
    }
}
