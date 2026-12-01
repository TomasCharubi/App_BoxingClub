package Run;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.*;

/**
 * Clase de utilidades de tema visual: violeta oscuro + celeste.
 * Usar sus métodos en cada JFrame después de initComponents().
 */
public class Tema {

    // ── PALETA DE COLORES ──────────────────────────────────────────────────────
    /** Fondo principal: violeta muy oscuro */
    public static final Color FONDO           = new Color(25, 15, 45);
    /** Fondo secundario (paneles internos) */
    public static final Color FONDO_PANEL     = new Color(35, 20, 65);
    /** Acento principal: violeta medio */
    public static final Color VIOLETA         = new Color(100, 50, 200);
    /** Acento brillante: celeste eléctrico */
    public static final Color CELESTE         = new Color(0, 210, 255);
    /** Celeste medio apagado */
    public static final Color CELESTE_APAGADO = new Color(0, 160, 200);
    /** Rosa/Magenta neón */
    public static final Color ROSA            = new Color(255, 0, 150);
    /** Texto principal: blanco */
    public static final Color TEXTO           = Color.WHITE;
    /** Texto secundario: gris claro */
    public static final Color TEXTO_SECUNDARIO= new Color(180, 170, 220);
    /** Color hover de botones */
    public static final Color HOVER           = new Color(70, 30, 150);

    // ── BORDES LLAMATIVOS ──────────────────────────────────────────────────────
    public static Border bordeCeleste(int grosor) {
        return BorderFactory.createLineBorder(CELESTE, grosor);
    }

    public static Border bordeVioleta(int grosor) {
        return BorderFactory.createLineBorder(VIOLETA, grosor);
    }

    public static Border bordeGlow() {
        // Borde compuesto: celeste grueso + violeta fino encima (efecto glow)
        Border externo = BorderFactory.createLineBorder(CELESTE, 2);
        Border interno = BorderFactory.createLineBorder(new Color(0, 150, 200, 180), 1);
        return BorderFactory.createCompoundBorder(externo, interno);
    }

    public static Border bordeGlowVioleta() {
        Border externo = BorderFactory.createLineBorder(VIOLETA, 2);
        Border interno = BorderFactory.createLineBorder(new Color(80, 0, 180, 150), 1);
        return BorderFactory.createCompoundBorder(externo, interno);
    }

    // ── FUENTES ────────────────────────────────────────────────────────────────
    public static final Font FUENTE_TITULO  = new Font("Segoe UI", Font.BOLD, 28);
    public static final Font FUENTE_LABEL   = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FUENTE_TEXTO   = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FUENTE_BOTON   = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FUENTE_RELOJ   = new Font("Consolas", Font.BOLD, 13);

    // ── MÉTODOS DE APLICACIÓN ─────────────────────────────────────────────────

    /** Pinta el contenedor raíz del JFrame con el fondo oscuro */
    public static void aplicarFondo(JFrame frame) {
        frame.getContentPane().setBackground(FONDO);
    }

    /** Estiliza un JButton con el color principal y borde celeste brillante */
    public static void estilizarBoton(JButton btn) {
        btn.setBackground(VIOLETA);
        btn.setForeground(TEXTO);
        btn.setFont(FUENTE_BOTON);
        btn.setBorder(bordeGlow());
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            Color original = VIOLETA;
            @Override public void mouseEntered(java.awt.event.MouseEvent e) {
                btn.setBackground(CELESTE);
                btn.setForeground(FONDO);
                btn.setBorder(bordeGlowVioleta());
            }
            @Override public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setBackground(original);
                btn.setForeground(TEXTO);
                btn.setBorder(bordeGlow());
            }
        });
    }

    /** Versión para botón pequeño/icono (sin texto) */
    public static void estilizarBotonIcono(JButton btn) {
        btn.setBackground(FONDO_PANEL);
        btn.setBorder(bordeGlow());
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) {
                btn.setBackground(VIOLETA);
            }
            @Override public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setBackground(FONDO_PANEL);
            }
        });
    }

    // Colores del botón cerrar (deprecados/reemplazados por estilo solo icono)

    /**
     * Botón CERRAR estilo neón: fondo oscuro, borde glow multicolor (animado)
     * e ícono X personalizado.
     */
    /**
     * @deprecated Usar estilizarBotonCerrarSoloIcono para el nuevo estilo sin cuadro.
     */
    public static void estilizarBotonCerrar(JButton btn) {
        estilizarBotonCerrarSoloIcono(btn);
    }

    /** Helper para interpolar linealmente entre dos colores */
    public static Color interpolar(Color c1, Color c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) (c1.getRed() + (c2.getRed() - c1.getRed()) * t);
        int g = (int) (c1.getGreen() + (c2.getGreen() - c1.getGreen()) * t);
        int b = (int) (c1.getBlue() + (c2.getBlue() - c1.getBlue()) * t);
        return new Color(r, g, b);
    }

    /**
     * Aplica la animación de color "shimmer" (como la del título) a un icono de botón.
     * Carga el recurso una vez y lo repinta con el color dinámico.
     */
    public static Timer animarIconoBoton(JButton btn, String resourcePath) {
        int[] paso = {0};
        
        // Intentar obtener la imagen original
        java.net.URL imgURL = Tema.class.getResource(resourcePath);
        if (imgURL == null) return null;
        
        final Image originalImg = new ImageIcon(imgURL).getImage();
        // Tamaño objetivo coherente con el estilo solo icono (65x65)
        final int targetW = 65;
        final int targetH = 65;

        Timer t = new Timer(80, e -> {
            paso[0] = (paso[0] + 4) % 360;
            float intensidad = (float)(0.5 + 0.5 * Math.sin(Math.toRadians(paso[0])));
            Color neonColor = interpolar(CELESTE_APAGADO, ROSA, intensidad);

            pintarIconoBoton(btn, originalImg, neonColor, targetW, targetH, intensidad);
        });
        t.start();
        return t;
    }

    /**
     * Versión multicolor del animador de iconos de botón.
     */
    public static Timer animarIconoBotonMulticolor(JButton btn, String resourcePath) {
        int[] hue = {0};
        java.net.URL imgURL = Tema.class.getResource(resourcePath);
        if (imgURL == null) return null;
        final Image originalImg = new ImageIcon(imgURL).getImage();
        final int targetW = 65;
        final int targetH = 65;

        Timer t = new Timer(50, e -> {
            hue[0] = (hue[0] + 3) % 360;
            Color rainbow = Color.getHSBColor(hue[0] / 360f, 0.9f, 1.0f);
            pintarIconoBoton(btn, originalImg, rainbow, targetW, targetH, 0.8f);
        });
        t.start();
        return t;
    }

    private static void pintarIconoBoton(JButton btn, Image originalImg, Color neonColor, int tw, int th, float intens) {
        int padding = 10;
        java.awt.image.BufferedImage glowingImg = new java.awt.image.BufferedImage(
            tw + padding * 2, th + padding * 2, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        
        Graphics2D g2 = glowingImg.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        // 1. Resplandor (halo) sutil
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.2f));
        g2.drawImage(originalImg, padding - 2, padding - 2, tw + 4, th + 4, null);

        // 2. Silueta con el color neón actual
        java.awt.image.BufferedImage silhouette = new java.awt.image.BufferedImage(tw, th, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D gS = silhouette.createGraphics();
        gS.drawImage(originalImg, 0, 0, tw, th, null);
        gS.setComposite(AlphaComposite.SrcAtop);
        gS.setColor(neonColor);
        gS.fillRect(0, 0, tw, th);
        gS.dispose();

        g2.setComposite(AlphaComposite.SrcOver);
        g2.drawImage(silhouette, padding, padding, null);
        
        // 3. Capa blanca interna para que resalte
        float vAlpha = 0.4f + 0.3f * intens;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, vAlpha));
        g2.drawImage(originalImg, padding, padding, tw, th, null);

        g2.dispose();
        btn.setIcon(new ImageIcon(glowingImg));
        btn.repaint();
    }

    /**
     * Versión simplificada del botón cerrar: solo el icono neón, sin borde ni fondo.
     */
    public static void estilizarBotonCerrarSoloIcono(JButton btn) {
        btn.setText("");
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setBorderPainted(false);
        btn.setBorder(null);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        try {
            java.net.URL imgURL = Tema.class.getResource("/Imagenes/icono_cerrar_neon.png");
            if (imgURL != null) {
                ImageIcon icon = new ImageIcon(imgURL);
                // Escalar a un tamaño ligeramente mayor para que se vea bien
                Image img = icon.getImage().getScaledInstance(65, 65, Image.SCALE_SMOOTH);
                btn.setIcon(new ImageIcon(img));
            } else {
                // Fallback: usar una imagen de reserva si existe o no poner nada
                System.err.println("Icono 'icono_cerrar_neon.png' no encontrado. Verifique la ruta.");
            }
        } catch (Exception e) {
            System.err.println("No se pudo cargar el icono de cerrar: " + e.getMessage());
        }
    }

    /**
     * Animación de pulso neón multicolor para el botón cerrar:
     * El borde cicla entre Magenta, Celeste y Violeta simulando luces neón RGB.
     */
    public static Timer animarBotonCerrar(JButton btn) {
        int[] hue = {0}; // Ciclo de colores HSB
        Timer t = new Timer(50, e -> {
            hue[0] = (hue[0] + 3) % 360; // Avanza el color en la rueda
            // Genera colores brillantes simulando neón: Cyan -> Violeta -> Magenta -> Rojo
            Color bordeGlow = Color.getHSBColor(hue[0] / 360f, 0.9f, 1.0f);
            
            Border bExt = BorderFactory.createLineBorder(bordeGlow, 2);
            Border bInt = BorderFactory.createLineBorder(
                new Color(bordeGlow.getRed(), bordeGlow.getGreen(), bordeGlow.getBlue(), 120), 1
            );
            btn.setBorder(BorderFactory.createCompoundBorder(
                bExt,
                BorderFactory.createCompoundBorder(
                    bInt,
                    BorderFactory.createEmptyBorder(4, 10, 4, 10)
                )
            ));
            btn.repaint();
        });
        t.start();
        return t;
    }

    /** Estiliza un JLabel como título */
    public static void estilizarTitulo(JLabel lbl) {
        lbl.setForeground(CELESTE);
        lbl.setFont(FUENTE_TITULO);
        lbl.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    }

    /** Estiliza un JLabel normal */
    public static void estilizarLabel(JLabel lbl) {
        lbl.setForeground(TEXTO_SECUNDARIO);
        lbl.setFont(FUENTE_LABEL);
        lbl.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    }

    /** Estiliza un JTextField */
    public static void estilizarTextField(JTextField tf) {
        tf.setBackground(FONDO_PANEL);
        tf.setForeground(TEXTO);
        tf.setCaretColor(CELESTE);
        tf.setFont(FUENTE_TEXTO);
        tf.setBorder(BorderFactory.createCompoundBorder(
            bordeGlow(),
            BorderFactory.createEmptyBorder(3, 6, 3, 6)
        ));
    }

    /** Estiliza un JPasswordField */
    public static void estilizarPasswordField(JPasswordField pf) {
        pf.setBackground(FONDO_PANEL);
        pf.setForeground(TEXTO);
        pf.setCaretColor(CELESTE);
        pf.setFont(FUENTE_TEXTO);
        pf.setBorder(BorderFactory.createCompoundBorder(
            bordeGlow(),
            BorderFactory.createEmptyBorder(3, 6, 3, 6)
        ));
    }

    /** Estiliza un JComboBox */
    @SuppressWarnings("unchecked")
    public static void estilizarComboBox(JComboBox cb) {
        cb.setBackground(FONDO_PANEL);
        cb.setForeground(TEXTO);
        cb.setFont(FUENTE_TEXTO);
        cb.setBorder(bordeGlow());
    }

    /** Estiliza un JSeparator con color celeste */
    public static void estilizarSeparador(JSeparator sep) {
        sep.setForeground(CELESTE);
        sep.setBackground(CELESTE);
        sep.setBorder(BorderFactory.createLineBorder(CELESTE, 2));
    }

    /** Estiliza un JPanel interior */
    public static void estilizarPanel(JPanel panel) {
        panel.setBackground(FONDO_PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
            bordeGlow(),
            BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));
    }

    /** Estiliza un JLabel de reloj */
    public static void estilizarReloj(JLabel lbl) {
        lbl.setForeground(CELESTE);
        lbl.setFont(FUENTE_RELOJ);
    }

    // ── ANIMACIÓN DE PULSO EN BORDES ──────────────────────────────────────────

    /**
     * Aplica una animación de "pulso" al borde de un componente.
     * El borde alterna suavemente entre celeste brillante y violeta.
     */
    public static Timer animarPulsoBorde(JComponent comp) {
        int[] paso = {0};
        Timer t = new Timer(60, e -> {
            paso[0] = (paso[0] + 3) % 360;
            double angulo = Math.toRadians(paso[0]);
            float intensidad = (float)(0.5 + 0.5 * Math.sin(angulo));
            int r = (int)(VIOLETA.getRed()   + (CELESTE.getRed()   - VIOLETA.getRed())   * intensidad);
            int g = (int)(VIOLETA.getGreen() + (CELESTE.getGreen() - VIOLETA.getGreen()) * intensidad);
            int b_ = (int)(VIOLETA.getBlue() + (CELESTE.getBlue()  - VIOLETA.getBlue())  * intensidad);
            Color c = new Color(r, g, b_);
            comp.setBorder(BorderFactory.createLineBorder(c, 2));
            comp.repaint();
        });
        t.start();
        return t;
    }

    /**
     * Aplica una animación de texto "shimmer": el color del JLabel
     * cambia suavemente entre blanco y celeste.
     */
    /**
     * Toma un JLabel con un icon, y procesa la imagen para que brille
     * en un color neón. Ideal para iconos oscuros que no se ven.
     */
    public static void aplicarEfectoNeonIcono(JLabel label, Color neonColor) {
        Icon icon = label.getIcon();
        if (!(icon instanceof ImageIcon)) return;

        Image originalImg = ((ImageIcon) icon).getImage();
        int w = originalImg.getWidth(null);
        int h = originalImg.getHeight(null);
        if (w <= 0 || h <= 0) return;

        // Crear una imagen con espacio para el resplandor (padding)
        int padding = 10;
        java.awt.image.BufferedImage glowingImg = new java.awt.image.BufferedImage(
            w + padding * 2, h + padding * 2, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        
        Graphics2D g2 = glowingImg.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        // 1. Dibujar el resplandor (halo)
        for (int i = padding; i > 0; i--) {
            float alpha = 0.15f / i;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.drawImage(originalImg, padding - i, padding - i, w + i * 2, h + i * 2, null);
        }

        // 2. Dibujar la silueta en el color neón
        java.awt.image.BufferedImage silhouette = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D gS = silhouette.createGraphics();
        gS.drawImage(originalImg, 0, 0, null);
        gS.setComposite(AlphaComposite.SrcAtop);
        gS.setColor(neonColor);
        gS.fillRect(0, 0, w, h);
        gS.dispose();

        // 3. Dibujar la silueta blanca en el centro para máximo impacto visual
        g2.setComposite(AlphaComposite.SrcOver);
        g2.drawImage(silhouette, padding, padding, null);
        
        // Capa blanca interna para que resalte
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
        g2.drawImage(originalImg, padding, padding, null); // Dibujamos la original encima con opacidad para detalle

        g2.dispose();
        label.setIcon(new ImageIcon(glowingImg));
    }

    /**
     * Aplica una animación de texto "shimmer": el color del JLabel
     * cambia suavemente entre blanco y celeste.
     */
    public static Timer animarTexto(JLabel lbl) {
        int[] paso = {0};
        Timer t = new Timer(80, e -> {
            paso[0] = (paso[0] + 4) % 360;
            float intensidad = (float)(0.5 + 0.5 * Math.sin(Math.toRadians(paso[0])));
            lbl.setForeground(interpolar(CELESTE_APAGADO, ROSA, intensidad));
        });
        t.start();
        return t;
    }

    /**
     * Anima el texto de un JLabel con un ciclo multicolor (Rainbow/HSB).
     */
    public static Timer animarTextoMulticolor(JLabel lbl) {
        int[] hue = {0};
        Timer t = new Timer(50, e -> {
            hue[0] = (hue[0] + 3) % 360;
            lbl.setForeground(Color.getHSBColor(hue[0] / 360f, 0.8f, 1.0f));
        });
        t.start();
        return t;
    }

    /**
     * Devuelve el bloque de estilos CSS para las tablas "Agenda Neon".
     * Cabeceras lavanda, filas oscuras, y columnas destacadas.
     */
    public static String getTablaCSS() {
        return "<style>"
                + "body { font-family: 'Segoe UI', sans-serif; background: #0D051A; margin: 0; padding: 0; text-align: center; }"
                + "table { margin: 10px auto; border-collapse: separate; border-spacing: 0; width: 95%; border: 2px solid #00D2FF; background: #0D051A; border-radius: 15px; overflow: hidden; }"
                + "th { padding: 15px; text-align: center; background-color: #B095FF; color: #FFFFFF; font-size: 14px; "
                + "    font-weight: bold; border-bottom: 2px solid #00D2FF; letter-spacing: 1px; text-transform: uppercase; }"
                + "td { padding: 12px; text-align: center; border-bottom: 1px solid #23144B; color: #FFFFFF; font-size: 13px; }"
                + "tr:last-child td { border-bottom: none; }"
                + ".destacado { color: #00D2FF; font-weight: bold; }"
                + "</style>";
    }

    /**
     * Devuelve solo el título animado en HTML.
     */
    public static String getTituloHTML(String titulo, int move) {
        java.net.URL imgTijeras = Tema.class.getResource("/Imagenes/1753640411738.png");
        java.net.URL imgRayo    = Tema.class.getResource("/Imagenes/rayo_neon.png");
        
        String pathTijeras = (imgTijeras != null) ? imgTijeras.toString() : "";
        String pathRayo    = (imgRayo != null) ? imgRayo.toString() : "";
        
        String offset = move + "px";
        
        String comboLeft = "<div style='display:inline-block; vertical-align:middle;'>"
                + "<img src='" + pathTijeras + "' width='45' height='45' style='margin-right:" + offset + ";'>"
                + "<img src='" + pathRayo + "' width='40' height='40' style='margin-left:-15px;'>"
                + "</div>";
                
        String comboRight = "<div style='display:inline-block; vertical-align:middle;'>"
                + "<img src='" + pathRayo + "' width='40' height='40' style='margin-right:-15px;'>"
                + "<img src='" + pathTijeras + "' width='45' height='45' style='margin-left:" + offset + ";'>"
                + "</div>";
        
        return "<html><style>"
                + "body { font-family: 'Segoe UI', sans-serif; background: #0D051A; margin: 0; padding: 0; text-align: center; }"
                + ".titulo { color: #FFFFFF; font-size: 32px; font-weight: bold; padding: 20px 0; letter-spacing: 2px; }"
                + "</style>"
                + "<div class='titulo'>" + comboLeft + " " + titulo + " " + comboRight + "</div></html>";
    }

    /**
     * Devuelve el bloque de la tabla con estilos.
     */
    public static String getTablaHTML(String innerRows) {
        return "<html>" + getTablaCSS() 
                + "<div style='background:#0D051A; padding:10px 0; text-align:center;'>"
                + "<table>" + innerRows + "</table>"
                + "</div></html>";
    }

    public static String getTablaFooterHTML() {
        return ""; // Ya no se usa individualmente
    }

    /**
     * Borde de caja neón suave para envolver la tabla.
     */
    public static Border bordeNeonCaja() {
        Border neon = BorderFactory.createLineBorder(CELESTE, 3);
        Border glow = BorderFactory.createLineBorder(new Color(0, 210, 255, 100), 1);
        return BorderFactory.createCompoundBorder(neon, glow);
    }
    /**
     * Anima el icono de un JLabel (usado para el banner "POLIDEPORTIVO")
     * sincronizado con la animación de texto de los otros labels.
     */
    public static Timer animarImagenNeon(JLabel lbl, String resourcePath) {
        int[] paso = {0};
        
        // Intentar obtener la imagen original
        java.net.URL imgURL = Tema.class.getResource(resourcePath);
        if (imgURL == null) {
            System.err.println("No se pudo encontrar la imagen para animar: " + resourcePath);
            return null;
        }
        
        Image rawImg = new ImageIcon(imgURL).getImage();
        // Usamos nuestro filtro para eliminar fondos de ajedrez/blancos antes de animar
        final Image originalImg = convertirAIconoNeon(rawImg, Color.WHITE);

        Timer t = new Timer(80, e -> {
            // Sincronización con animarTexto: mismo cálculo de color
            paso[0] = (paso[0] + 4) % 360;
            float intensidad = (float)(0.5 + 0.5 * Math.sin(Math.toRadians(paso[0])));
            Color neonColor = interpolar(CELESTE_APAGADO, ROSA, intensidad);

            int w = lbl.getWidth() > 0 ? lbl.getWidth() : lbl.getPreferredSize().width;
            int h = lbl.getHeight() > 0 ? lbl.getHeight() : lbl.getPreferredSize().height;
            if (w <= 0) w = 250; 
            if (h <= 0) h = 60;

            // Procesamos la imagen con el color neón dinámico (SIN PADDING para evitar desajustes de layout)
            java.awt.image.BufferedImage glowingImg = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            
            Graphics2D g2 = glowingImg.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            // 1. Resplandor sutil (dentro de los límites)
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.2f));
            g2.drawImage(originalImg, -2, -2, w + 4, h + 4, null);

            // 2. Silueta con el color neón actual
            java.awt.image.BufferedImage silhouette = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D gS = silhouette.createGraphics();
            gS.drawImage(originalImg, 0, 0, w, h, null);
            gS.setComposite(AlphaComposite.SrcAtop);
            gS.setColor(neonColor);
            gS.fillRect(0, 0, w, h);
            gS.dispose();

            g2.setComposite(AlphaComposite.SrcOver);
            g2.drawImage(silhouette, 0, 0, null);
            
            // 3. Capa original encima con opacidad
            float vAlpha = 0.4f + 0.3f * intensidad;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, vAlpha));
            g2.drawImage(originalImg, 0, 0, w, h, null);

            g2.dispose();
            lbl.setIcon(new ImageIcon(glowingImg));
            lbl.repaint();
        });
        t.start();
        return t;
    }

    /**
     * Anima el icono de un JLabel con un ciclo multicolor (Rainbow/Spectrum)
     * similar al efecto del borde del botón cerrar.
     */
    public static Timer animarImagenMulticolor(JLabel lbl, String resourcePath) {
        int[] hue = {0};
        
        java.net.URL imgURL = Tema.class.getResource(resourcePath);
        if (imgURL == null) return null;
        
        Image rawImg = new ImageIcon(imgURL).getImage();
        // Usamos nuestro filtro para eliminar fondos de ajedrez/blancos antes de animar
        final Image originalImg = convertirAIconoNeon(rawImg, Color.WHITE);

        Timer t = new Timer(50, e -> {
            hue[0] = (hue[0] + 3) % 360;
            Color rainbowColor = Color.getHSBColor(hue[0] / 360f, 0.9f, 1.0f);

            int w = lbl.getWidth() > 0 ? lbl.getWidth() : lbl.getPreferredSize().width;
            int h = lbl.getHeight() > 0 ? lbl.getHeight() : lbl.getPreferredSize().height;
            if (w <= 0) w = 92; 
            if (h <= 0) h = 87;

            java.awt.image.BufferedImage glowingImg = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = glowingImg.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            // 1. Silueta con el color rainbow actual
            java.awt.image.BufferedImage silhouette = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D gS = silhouette.createGraphics();
            gS.drawImage(originalImg, 0, 0, w, h, null);
            gS.setComposite(AlphaComposite.SrcAtop);
            gS.setColor(rainbowColor);
            gS.fillRect(0, 0, w, h);
            gS.dispose();

            g2.drawImage(silhouette, 0, 0, null);
            
            // 2. Capa blanca interna para brillo
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
            g2.drawImage(originalImg, 0, 0, w, h, null);

            g2.dispose();
            lbl.setIcon(new ImageIcon(glowingImg));
            lbl.repaint();
        });
        t.start();
        return t;
    }

    /**
     * Anima un JButton con su icono original y un efecto de "humo celeste" procedural
     * que emana hacia arriba.
     */
    public static Timer animarIconoConHumo(JButton btn, String resourcePath) {
        java.net.URL imgURL = Tema.class.getResource(resourcePath);
        if (imgURL == null) return null;
        
        Image originalImg = new ImageIcon(imgURL).getImage();
        originalImg = hacerFondoTransparente(originalImg);
        // Tamaño base para evitar que el layout salte
        final int w_base = 120;
        final int h_base = 110;
        
        final SmokeIcon smokeIcon = new SmokeIcon(originalImg, w_base, h_base, CELESTE);
        btn.setIcon(smokeIcon);
        btn.setContentAreaFilled(false); // Para que no tape el fondo con el gris default
        btn.setOpaque(false);

        Timer t = new Timer(50, e -> {
            smokeIcon.update();
            btn.repaint();
        });
        t.start();
        return t;
    }

    /**
     * Sobrecarga de animarIconoConHumo para aplicarlo a un JLabel con dimensiones base.
     */
    public static Timer animarIconoConHumo(JLabel lbl, String resourcePath, int w_base, int h_base) {
        java.net.URL imgURL = Tema.class.getResource(resourcePath);
        if (imgURL == null) return null;
        
        Image originalImg = new ImageIcon(imgURL).getImage();
        originalImg = hacerFondoTransparente(originalImg);
        
        final SmokeIcon smokeIcon = new SmokeIcon(originalImg, w_base, h_base, CELESTE);
        lbl.setIcon(smokeIcon);
        lbl.setOpaque(false);

        Timer t = new Timer(50, e -> {
            smokeIcon.update();
            lbl.repaint();
        });
        t.start();
        return t;
    }

    /**
     * Hace que los colores oscuros pasen a ser transparentes, 
     * preservando el brillo de los colores neón.
     */
    public static Image hacerFondoTransparente(Image img) {
        // Aseguramos que cargue
        new ImageIcon(img);
        int w = img.getWidth(null);
        int h = img.getHeight(null);
        if (w <= 0 || h <= 0) return img;
        
        java.awt.image.BufferedImage bImg = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = bImg.createGraphics();
        g2.drawImage(img, 0, 0, null);
        g2.dispose();
        
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = bImg.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                
                int max = Math.max(r, Math.max(g, b));
                int umbral = 40; // Pixeles más oscuros que esto serán 100% transparentes
                int alpha = 0;
                
                if (max > umbral) {
                    alpha = Math.min(255, (int)((max - umbral) * 2.5f));
                }
                
                bImg.setRGB(x, y, (alpha << 24) | (rgb & 0x00FFFFFF));
            }
        }
        return bImg;
    }

    /**
     * Convierte una imagen (silueta o logo con fondo ajedrez) en un icono neon del color dado.
     * Elimina el fondo blanco/gris y mapea las zonas oscuras al color neon brillante.
     */
    public static Image convertirAIconoNeon(Image img, Color colorNeon) {
        new ImageIcon(img);
        int w = img.getWidth(null);
        int h = img.getHeight(null);
        if (w <= 0 || h <= 0) return img;
        
        java.awt.image.BufferedImage bImg = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = bImg.createGraphics();
        g2.drawImage(img, 0, 0, null);
        g2.dispose();
        
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = bImg.getRGB(x, y);
                int a = (rgb >> 24) & 0xFF;
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                
                if (a < 10) continue; // Ya es transparente
                
                // Detectar si es gris/blanco (fondo de ajedrez típico)
                int maxDif = Math.max(Math.abs(r - g), Math.max(Math.abs(r - b), Math.abs(g - b)));
                if (maxDif < 15 && r > 150) {
                    bImg.setRGB(x, y, 0x00FFFFFF & rgb); // Borrar
                    continue;
                }
                
                // Calcular si es un trazado oscuro (la silueta o logo real)
                int luminancia = (r + g + b) / 3;
                if (luminancia < 150) {
                    // Mapear oscuridad a opacidad (más oscuro = más opaco)
                    float intensidad = 1.0f - (luminancia / 150.0f);
                    int newAlpha = (int)(255 * intensidad);
                    // Aplicar el colorNeon
                    bImg.setRGB(x, y, (newAlpha << 24) | (colorNeon.getRGB() & 0x00FFFFFF));
                } else {
                    // Borrar cualquier otra cosa clara que no sea gris neutro intenso
                    bImg.setRGB(x, y, 0x00FFFFFF & rgb);
                }
            }
        }
        return bImg;
    }

    /**
     * Icono personalizado que dibuja partículas de humo y el logo neón.
     * No extiende de ImageIcon para evitar revalidación constante en setIcon.
     */
    private static class SmokeIcon implements Icon {
        private final Image image;
        private final int width, height;
        private final float[][] particles;
        private long frame;
        private final Color celeste;

        public SmokeIcon(Image image, int w, int h, Color celeste) {
            this.image = image;
            this.width = w;
            this.height = h;
            this.celeste = celeste;
            int num = 8;
            this.particles = new float[num][3];
            for (int i = 0; i < num; i++) {
                particles[i][0] = (float) (Math.random() * w);
                particles[i][1] = (float) (Math.random() * h);
                particles[i][2] = (float) (Math.random());
            }
        }

        public void update() {
            frame++;
            for (int i = 0; i < particles.length; i++) {
                particles[i][1] -= 1.2f; // Sube
                particles[i][0] += Math.sin(frame * 0.1 + i) * 0.5; // Oscila
                particles[i][2] -= 0.015f; // Desvanece

                if (particles[i][1] < 0 || particles[i][2] <= 0) {
                    particles[i][1] = height * 0.85f;
                    particles[i][0] = (float) (Math.random() * width);
                    particles[i][2] = 1.0f;
                }
            }
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            // 1. Dibujar Humo
            for (int i = 0; i < particles.length; i++) {
                float pa = particles[i][2];
                float size = 20 + (1.0f - pa) * 45;
                float px = x + particles[i][0];
                float py = y + particles[i][1];
                
                RadialGradientPaint gradient = new RadialGradientPaint(
                    new java.awt.geom.Point2D.Float(px, py), size / 2,
                    new float[]{0.0f, 1.0f},
                    new Color[]{
                        new Color(celeste.getRed(), celeste.getGreen(), celeste.getBlue(), (int)(110 * pa)),
                        new Color(celeste.getRed(), celeste.getGreen(), celeste.getBlue(), 0)
                    }
                );
                g2.setPaint(gradient);
                g2.fill(new java.awt.geom.Ellipse2D.Float(px - size/2, py - size/2, size, size));
            }

            // 2. Dibujar Icono (un poco más grande: 80% del botón)
            int iconW = (int)(width * 0.8);
            int iconH = (int)(height * 0.8);
            int ix = x + (width - iconW) / 2;
            int iy = y + (height - iconH) / 2;
            
            // Halo sutil
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f));
            g2.drawImage(image, ix - 3, iy - 3, iconW + 6, iconH + 6, null);
            
            // Icono principal
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.95f));
            g2.drawImage(image, ix, iy, iconW, iconH, null);

            g2.dispose();
        }

        @Override public int getIconWidth() { return width; }
        @Override public int getIconHeight() { return height; }
    }
}
