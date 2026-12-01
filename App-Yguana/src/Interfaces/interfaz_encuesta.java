package Interfaces;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import Run.DatabaseManager;

public class interfaz_encuesta extends JFrame {

    private final String dniSocio;
    private JFrame ventanaPadre;
    private int calificacionSeleccionada = 5;
    private int calificacionHover = 0;
    private JTextArea txtOpinion;
    private JLabel lblPlaceholder;
    private JLabel lblContador;
    private JLabel lblBadgeRating;
    private JPanel panelEstrellas;
    private Point mouseClickPoint;

    private static final String[] TEXTOS_CALIFICACION = {
            "1 / 5 — Muy mala",
            "2 / 5 — Regular",
            "3 / 5 — Buena",
            "4 / 5 — Muy buena",
            "5 / 5 — ¡Excelente!"
    };

    public interfaz_encuesta(String dni) {
        this(dni, null);
    }

    public interfaz_encuesta(String dni, JFrame parent) {
        this.dniSocio = dni;
        this.ventanaPadre = parent;
        initComponents();
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setUndecorated(true);
        setSize(1000, 562); // Relación 16:9
        setLocationRelativeTo(null);

        // Cargar imagen de fondo
        ImageIcon backgroundIcon = null;
        try {
            java.net.URL imgUrl = getClass().getResource("/Imagenes/jpg_socio_1.png");
            if (imgUrl != null) {
                backgroundIcon = new ImageIcon(imgUrl);
            }
        } catch (Exception e) {
            System.err.println("Error al cargar el fondo de la encuesta: " + e.getMessage());
        }
        final Image backgroundImg = (backgroundIcon != null) ? backgroundIcon.getImage() : null;

        // Panel principal con imagen de fondo
        JPanel panelFondo = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (backgroundImg != null) {
                    Graphics2D g2d = (Graphics2D) g;
                    g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2d.drawImage(backgroundImg, 0, 0, getWidth(), getHeight(), this);
                } else {
                    Graphics2D g2d = (Graphics2D) g;
                    GradientPaint gp = new GradientPaint(0, 0, new Color(245, 247, 250), 0, getHeight(),
                            new Color(230, 235, 245));
                    g2d.setPaint(gp);
                    g2d.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };
        panelFondo.setLayout(null);
        panelFondo.setBorder(BorderFactory.createLineBorder(new Color(114, 16, 16), 2));

        // Permitir arrastrar la ventana sin bordes
        panelFondo.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getY() < 60) {
                    mouseClickPoint = e.getPoint();
                } else {
                    mouseClickPoint = null;
                }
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

        // Botón Minimizar
        JButton btnMinimizar = BotonVentana.crearMinimizar(895, 10);
        btnMinimizar.addActionListener(e -> setState(JFrame.ICONIFIED));
        panelFondo.add(btnMinimizar);

        // Botón Cerrar
        JButton btnCerrar = BotonVentana.crearCerrar(945, 10);
        btnCerrar.addActionListener(e -> cerrarVentana());
        panelFondo.add(btnCerrar);

        // =====================================================================
        // TARJETA CONTENEDORA ESTÉTICA DE LA ENCUESTA
        // =====================================================================
        JPanel cardEncuesta = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Sombra suave
                g2.setColor(new Color(0, 0, 0, 15));
                g2.fillRoundRect(2, 3, getWidth() - 4, getHeight() - 3, 20, 20);

                // Fondo blanco puro
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 2, getHeight() - 2, 20, 20);

                // Borde elegante sutil
                g2.setColor(new Color(228, 231, 238));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 2, getHeight() - 2, 20, 20);
                g2.dispose();
            }
        };
        cardEncuesta.setOpaque(false);
        cardEncuesta.setBounds(44, 276, 616, 160);

        // 1. Título de la sección
        JLabel lblTitulo = new JLabel("¿Qué te pareció tu experiencia?");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTitulo.setForeground(new Color(30, 41, 59));
        lblTitulo.setBounds(20, 10, 230, 24);
        cardEncuesta.add(lblTitulo);

        // 2. Badge de Calificación (Píldora con feedback visual)
        lblBadgeRating = new JLabel("5 / 5 — ¡Excelente!", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(254, 243, 199)); // Fondo ámbar pastel suave
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.setColor(new Color(253, 230, 138)); // Borde ámbar suave
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lblBadgeRating.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblBadgeRating.setForeground(new Color(180, 83, 9));
        lblBadgeRating.setBounds(455, 8, 145, 28);
        cardEncuesta.add(lblBadgeRating);

        // 3. Componente Interactivo de 5 Estrellas
        panelEstrellas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int displayRating = (calificacionHover > 0) ? calificacionHover : calificacionSeleccionada;
                int starSize = 24;
                int gap = 5;
                int startX = 2;
                int startY = 4;

                for (int i = 1; i <= 5; i++) {
                    int x = startX + (i - 1) * (starSize + gap);
                    int y = startY;
                    boolean activa = i <= displayRating;

                    Path2D starPath = crearPoligonoEstrella(x + starSize / 2.0, y + starSize / 2.0,
                            starSize / 2.0, starSize / 4.2);

                    if (activa) {
                        // Sombra dorada
                        g2.setColor(new Color(245, 158, 11, 50));
                        Path2D shadow = crearPoligonoEstrella(x + starSize / 2.0, y + starSize / 2.0 + 1.5,
                                starSize / 2.0, starSize / 4.2);
                        g2.fill(shadow);

                        // Relleno dorado degradado
                        GradientPaint gp = new GradientPaint(
                                x, y, new Color(255, 215, 0),
                                x, y + starSize, new Color(245, 158, 11));
                        g2.setPaint(gp);
                        g2.fill(starPath);

                        // Borde dorado nítido
                        g2.setColor(new Color(217, 119, 6));
                        g2.setStroke(new BasicStroke(1.2f));
                        g2.draw(starPath);
                    } else {
                        // Estrella inactiva refinada
                        g2.setColor(new Color(226, 232, 240));
                        g2.fill(starPath);
                        g2.setColor(new Color(203, 213, 225));
                        g2.setStroke(new BasicStroke(1.2f));
                        g2.draw(starPath);
                    }
                }
                g2.dispose();
            }
        };
        panelEstrellas.setOpaque(false);
        panelEstrellas.setBounds(290, 6, 155, 32);
        panelEstrellas.setCursor(new Cursor(Cursor.HAND_CURSOR));

        MouseAdapter maEstrellas = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int star = calcularEstrella(e.getX());
                if (star != calificacionHover) {
                    calificacionHover = star;
                    actualizarTextoRating();
                    panelEstrellas.repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                calificacionHover = 0;
                actualizarTextoRating();
                panelEstrellas.repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int star = calcularEstrella(e.getX());
                if (star >= 1 && star <= 5) {
                    calificacionSeleccionada = star;
                    actualizarTextoRating();
                    panelEstrellas.repaint();
                }
            }
        };
        panelEstrellas.addMouseListener(maEstrellas);
        panelEstrellas.addMouseMotionListener(maEstrellas);
        cardEncuesta.add(panelEstrellas);

        // 4. Contenedor estilizado para el área de texto
        final boolean[] inputFocused = new boolean[] { false };
        JPanel textContainer = new JPanel(new BorderLayout(5, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Fondo del input
                g2.setColor(new Color(248, 250, 252));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);

                // Borde activo (guinda institucional) o inactivo
                if (inputFocused[0]) {
                    g2.setColor(new Color(114, 16, 16));
                    g2.setStroke(new BasicStroke(1.8f));
                } else {
                    g2.setColor(new Color(226, 232, 240));
                    g2.setStroke(new BasicStroke(1.2f));
                }
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 14, 14);
                g2.dispose();
            }
        };
        textContainer.setOpaque(false);
        textContainer.setBounds(18, 44, 580, 104);
        textContainer.setBorder(new EmptyBorder(8, 12, 6, 12));

        // JTextArea para la opinión
        txtOpinion = new JTextArea();
        txtOpinion.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtOpinion.setForeground(new Color(30, 41, 59));
        txtOpinion.setCaretColor(new Color(114, 16, 16));
        txtOpinion.setLineWrap(true);
        txtOpinion.setWrapStyleWord(true);
        txtOpinion.setOpaque(false);

        // Placeholder
        lblPlaceholder = new JLabel("Escribí tu opinión, sugerencias o comentarios para seguir mejorando...");
        lblPlaceholder.setFont(new Font("Segoe UI", Font.ITALIC, 13));
        lblPlaceholder.setForeground(new Color(148, 163, 184));
        lblPlaceholder.setCursor(new Cursor(Cursor.TEXT_CURSOR));
        lblPlaceholder.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                txtOpinion.requestFocusInWindow();
            }
        });

        // Contador de caracteres
        lblContador = new JLabel("0 / 300 caracteres", SwingConstants.RIGHT);
        lblContador.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblContador.setForeground(new Color(148, 163, 184));

        // Listener para alternar el placeholder y actualizar el contador
        txtOpinion.getDocument().addDocumentListener(new DocumentListener() {
            private void update() {
                String text = txtOpinion.getText();
                lblPlaceholder.setVisible(text.isEmpty());
                int len = text.length();
                lblContador.setText(len + " / 300 caracteres");
                if (len > 300) {
                    lblContador.setForeground(new Color(220, 38, 38)); // Alerta roja si excede
                } else {
                    lblContador.setForeground(new Color(148, 163, 184));
                }
            }

            public void insertUpdate(DocumentEvent e) {
                update();
            }

            public void removeUpdate(DocumentEvent e) {
                update();
            }

            public void changedUpdate(DocumentEvent e) {
                update();
            }
        });

        // Foco visual del contenedor
        txtOpinion.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                inputFocused[0] = true;
                textContainer.repaint();
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                inputFocused[0] = false;
                textContainer.repaint();
            }
        });

        JScrollPane scrollOpinion = new JScrollPane(txtOpinion);
        scrollOpinion.setBorder(BorderFactory.createEmptyBorder());
        scrollOpinion.setOpaque(false);
        scrollOpinion.getViewport().setOpaque(false);

        // Capa superpuesta para el placeholder y el JTextArea
        JPanel panelTextOverlay = new JPanel();
        panelTextOverlay.setOpaque(false);
        panelTextOverlay.setLayout(new OverlayLayout(panelTextOverlay));
        panelTextOverlay.add(lblPlaceholder);
        panelTextOverlay.add(scrollOpinion);

        textContainer.add(panelTextOverlay, BorderLayout.CENTER);
        textContainer.add(lblContador, BorderLayout.SOUTH);
        cardEncuesta.add(textContainer);

        panelFondo.add(cardEncuesta);

        // =====================================================================
        // BOTÓN ENVIAR ENCUESTA (Interactivo con hover sobre el botón del fondo)
        // =====================================================================
        JButton btnEnviar = new JButton() {
            private boolean isHovered = false;

            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        isHovered = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        isHovered = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                if (isHovered) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(255, 255, 255, 38)); // Resplandor translúcido al pasar el cursor
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        btnEnviar.setBounds(230, 444, 220, 36);
        btnEnviar.setContentAreaFilled(false);
        btnEnviar.setBorderPainted(false);
        btnEnviar.setFocusPainted(false);
        btnEnviar.setOpaque(false);
        btnEnviar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnEnviar.setToolTipText("Enviar calificación y opinión");

        // Acción de envío de opinión
        btnEnviar.addActionListener(e -> enviarOpinion());
        panelFondo.add(btnEnviar);

        setContentPane(panelFondo);
    }

    private int calcularEstrella(int x) {
        int starSize = 24;
        int gap = 5;
        int idx = (x - 2) / (starSize + gap) + 1;
        if (idx < 1)
            idx = 1;
        if (idx > 5)
            idx = 5;
        return idx;
    }

    private void actualizarTextoRating() {
        int displayRating = (calificacionHover > 0) ? calificacionHover : calificacionSeleccionada;
        if (displayRating >= 1 && displayRating <= 5) {
            lblBadgeRating.setText(TEXTOS_CALIFICACION[displayRating - 1]);
        }
    }

    private Path2D crearPoligonoEstrella(double cx, double cy, double outerR, double innerR) {
        Path2D path = new Path2D.Double();
        double angle = -Math.PI / 2.0;
        double step = Math.PI / 5.0;

        for (int i = 0; i < 10; i++) {
            double r = (i % 2 == 0) ? outerR : innerR;
            double x = cx + r * Math.cos(angle);
            double y = cy + r * Math.sin(angle);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
            angle += step;
        }
        path.closePath();
        return path;
    }

    private void enviarOpinion() {
        String opinion = txtOpinion.getText().trim();
        if (opinion.isEmpty()) {
            DialogoUtil.advertencia(this, "Por favor, escribí tu opinión antes de enviar para ayudarnos a seguir mejorando.",
                    "Campo Requerido");
            txtOpinion.requestFocusInWindow();
            return;
        }

        if (opinion.length() > 300) {
            DialogoUtil.advertencia(this, "Tu opinión no debe superar los 300 caracteres (actual: " + opinion.length() + ").",
                    "Mensaje Muy Largo");
            txtOpinion.requestFocusInWindow();
            return;
        }

        boolean exito = DatabaseManager.guardarOpinion(dniSocio, opinion, calificacionSeleccionada);
        if (exito) {
            mostrarModalAgradecimiento(calificacionSeleccionada);
            cerrarVentana();
        } else {
            DialogoUtil.error(this, "Hubo un inconveniente al guardar tu opinión. Por favor, intentá nuevamente.",
                    "Error al Guardar");
        }
    }

    private void mostrarModalAgradecimiento(int calificacion) {
        JDialog dialog = new JDialog(this, "Encuesta Enviada", true);
        dialog.setUndecorated(true);
        dialog.setSize(460, 360);
        dialog.setLocationRelativeTo(this);

        final String[] TEXTOS = {
                "1 de 5 Estrellas • Puede mejorar",
                "2 de 5 Estrellas • Regular",
                "3 de 5 Estrellas • Buena",
                "4 de 5 Estrellas • Muy buena",
                "5 de 5 Estrellas • ¡Excelente!"
        };
        final String textoCalificacion = TEXTOS[Math.max(1, Math.min(5, calificacion)) - 1];

        JPanel panelRaiz = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Sombra exterior
                g2.setColor(new Color(0, 0, 0, 45));
                g2.fillRoundRect(2, 4, getWidth() - 4, getHeight() - 4, 26, 26);

                // Fondo degradado dark premium
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(28, 34, 48),
                        0, getHeight(), new Color(16, 20, 29));
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);

                // Borde suave ámbar/dorado sutil
                g2.setColor(new Color(245, 158, 11, 130));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 24, 24);

                g2.dispose();
            }
        };
        panelRaiz.setOpaque(false);

        // Icono circular superior con estrella dorada vectorial
        JPanel panelIcono = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Resplandor exterior
                g2.setColor(new Color(245, 158, 11, 40));
                g2.fillOval(4, 4, getWidth() - 8, getHeight() - 8);

                // Círculo central ámbar suave
                GradientPaint gp = new GradientPaint(
                        0, 0, new Color(254, 243, 199),
                        0, getHeight(), new Color(253, 230, 138));
                g2.setPaint(gp);
                g2.fillOval(10, 10, getWidth() - 20, getHeight() - 20);

                // Borde del círculo
                g2.setColor(new Color(245, 158, 11));
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(10, 10, getWidth() - 20, getHeight() - 20);

                // Estrella central vectorial
                double cx = getWidth() / 2.0;
                double cy = getHeight() / 2.0;
                Path2D star = crearPoligonoEstrella(cx, cy, 16, 7.5);
                g2.setColor(new Color(217, 119, 6));
                g2.fill(star);

                g2.dispose();
            }
        };
        panelIcono.setOpaque(false);
        panelIcono.setBounds(195, 20, 70, 70);
        panelRaiz.add(panelIcono);

        // Título principal blanco nítido
        JLabel lblTitulo = new JLabel("¡Muchas gracias por tu opinión!", SwingConstants.CENTER);
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTitulo.setForeground(Color.WHITE);
        lblTitulo.setBounds(20, 98, 420, 28);
        panelRaiz.add(lblTitulo);

        // Subtítulo
        JLabel lblSubtitulo = new JLabel("Tu respuesta fue registrada con éxito", SwingConstants.CENTER);
        lblSubtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblSubtitulo.setForeground(new Color(148, 163, 184));
        lblSubtitulo.setBounds(20, 126, 420, 20);
        panelRaiz.add(lblSubtitulo);

        // Tarjeta central de estrellas
        JPanel cardEstrellas = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                g2.setColor(new Color(30, 41, 59, 160));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);

                g2.setColor(new Color(51, 65, 85));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);

                int starSize = 22;
                int gap = 8;
                int totalW = 5 * starSize + 4 * gap;
                int startX = (getWidth() - totalW) / 2;
                int startY = 12;

                for (int i = 1; i <= 5; i++) {
                    int x = startX + (i - 1) * (starSize + gap);
                    int y = startY;
                    boolean activa = i <= calificacion;

                    Path2D star = crearPoligonoEstrella(x + starSize / 2.0, y + starSize / 2.0, starSize / 2.0,
                            starSize / 4.2);
                    if (activa) {
                        GradientPaint gp = new GradientPaint(
                                x, y, new Color(255, 215, 0),
                                x, y + starSize, new Color(245, 158, 11));
                        g2.setPaint(gp);
                        g2.fill(star);
                        g2.setColor(new Color(217, 119, 6));
                        g2.setStroke(new BasicStroke(1.2f));
                        g2.draw(star);
                    } else {
                        g2.setColor(new Color(71, 85, 105));
                        g2.fill(star);
                        g2.setColor(new Color(100, 116, 139));
                        g2.setStroke(new BasicStroke(1.2f));
                        g2.draw(star);
                    }
                }

                g2.dispose();
            }
        };
        cardEstrellas.setOpaque(false);
        cardEstrellas.setBounds(50, 156, 360, 72);

        JLabel lblRatingTexto = new JLabel(textoCalificacion, SwingConstants.CENTER);
        lblRatingTexto.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblRatingTexto.setForeground(new Color(251, 191, 36));
        lblRatingTexto.setBounds(0, 42, 360, 24);
        cardEstrellas.add(lblRatingTexto);

        panelRaiz.add(cardEstrellas);

        // Mensaje de feedback
        JLabel lblDesc = new JLabel(
                "<html><center>Tu comentario nos ayuda a seguir brindándote<br>las mejores instalaciones y servicios deportivos.</center></html>",
                SwingConstants.CENTER);
        lblDesc.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblDesc.setForeground(new Color(203, 213, 225));
        lblDesc.setBounds(20, 236, 420, 36);
        panelRaiz.add(lblDesc);

        // Botón Aceptar estilizado
        JButton btnAceptar = new JButton("Aceptar") {
            private boolean isHover = false;
            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        isHover = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        isHover = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color c1 = isHover ? new Color(145, 20, 20) : new Color(114, 16, 16);
                Color c2 = isHover ? new Color(185, 28, 28) : new Color(153, 27, 27);

                GradientPaint gp = new GradientPaint(0, 0, c1, 0, getHeight(), c2);
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);

                if (isHover) {
                    g2.setColor(new Color(255, 255, 255, 40));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                }

                g2.setColor(new Color(239, 68, 68));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);

                g2.dispose();
                super.paintComponent(g);
            }
        };
        btnAceptar.setBounds(140, 286, 180, 42);
        btnAceptar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnAceptar.setForeground(Color.WHITE);
        btnAceptar.setContentAreaFilled(false);
        btnAceptar.setBorderPainted(false);
        btnAceptar.setFocusPainted(false);
        btnAceptar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnAceptar.addActionListener(e -> dialog.dispose());
        panelRaiz.add(btnAceptar);

        dialog.setContentPane(panelRaiz);
        dialog.setVisible(true);
    }

    private void cerrarVentana() {
        dispose();
        if (ventanaPadre != null) {
            ventanaPadre.setLocationRelativeTo(null);
            ventanaPadre.setVisible(true);
        }
    }

    @Override
    public void setVisible(boolean b) {
        if (b) {
            setLocationRelativeTo(null);
        }
        super.setVisible(b);
    }
}
