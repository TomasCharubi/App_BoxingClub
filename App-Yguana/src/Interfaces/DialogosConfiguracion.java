package Interfaces;

import Dato.ClienteBoxeo;
import Run.BaseDatosYguana;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Ventanas de las 3 funciones de Configuración de Yguana Boxing Club:
 * - Modificar Cliente: cambia UN campo de un cliente (se refleja en todas las
 * pantallas porque todas leen de la misma base de datos).
 * - Modificar Precio: guarda el precio de la cuota (para uso futuro).
 * - Eliminar Cliente: borra al cliente y sus pagos de todas las tablas.
 */
public final class DialogosConfiguracion {

    private static final Color VERDE = new Color(145, 225, 25);
    private static final Color PANEL = new Color(30, 35, 28);
    private static final Color BORDE = new Color(70, 85, 60);
    private static final Color TEXTO = new Color(236, 242, 230);
    private static final Color GRIS = new Color(150, 162, 145);
    private static final Color AVISO = new Color(255, 196, 70);
    private static final Color ROJO = new Color(235, 70, 70);
    private static final Font FUENTE = new Font("Segoe UI", Font.PLAIN, 16);
    private static final Font FUENTE_NEGRITA = new Font("Segoe UI", Font.BOLD, 15);

    private DialogosConfiguracion() {
    }

    // =========================================================================
    // 1. MODIFICAR CLIENTE
    // =========================================================================

    private static final String[] CAMPOS = { "Nombre", "Apellido", "DNI", "Edad", "Teléfono", "Apodo",
            "Fecha de ingreso", "Fecha de vencimiento" };

    public static void modificarCliente(Window padre) {
        final BaseDialogo dlg = new BaseDialogo(padre, "MODIFICAR CLIENTE",
                "Buscá al cliente por DNI o apellido y elegí el campo a cambiar", 620, 640);
        final int[] idx = { 0 };

        final JLabel lblCampo = new JLabel("", SwingConstants.CENTER);
        final JLabel lblActual = new JLabel(" ");
        final CampoYguana txtNuevo = new CampoYguana("Nuevo valor");
        final boolean[] cargandoSelector = { false };

        final Runnable refrescarSelector = () -> {
            lblCampo.setText(CAMPOS[idx[0]]);
            ClienteBoxeo c = null;
            lblActual.setText(" ");
            txtNuevo.setText("");
            if (dlg.buscador != null) {
                c = dlg.buscador.seleccionado;
            }
            if (c != null) {
                String actual = valorActual(idx[0], c);
                lblActual.setText("Valor actual: " + actual);
                txtNuevo.setText(actual);
                txtNuevo.selectAll();
            }
        };

        dlg.buscador = new BuscadorCliente(dlg, 40, 96, 540, c -> refrescarSelector.run());

        dlg.agregarEtiqueta("Campo a modificar", 40, 310, 300, 22);
        JButton btnAnt = DialogosConfiguracion.boton("<", PANEL, VERDE);
        btnAnt.setBounds(40, 336, 50, 42);
        dlg.root.add(btnAnt);
        JButton btnSig = DialogosConfiguracion.boton(">", PANEL, VERDE);
        btnSig.setBounds(530, 336, 50, 42);
        dlg.root.add(btnSig);
        lblCampo.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblCampo.setForeground(VERDE);
        lblCampo.setBounds(98, 336, 424, 42);
        dlg.root.add(lblCampo);

        lblActual.setFont(FUENTE);
        lblActual.setForeground(GRIS);
        lblActual.setBounds(40, 392, 540, 24);
        dlg.root.add(lblActual);

        txtNuevo.setBounds(40, 420, 540, 44);
        dlg.root.add(txtNuevo);
        configurarFechaAuto(txtNuevo, () -> idx[0] >= 6);

        dlg.hint.setBounds(40, 478, 540, 50);
        dlg.root.add(dlg.hint);

        JButton btnGuardar = boton("GUARDAR CAMBIO", VERDE, new Color(15, 20, 10));
        btnGuardar.setBounds(40, 550, 260, 50);
        dlg.root.add(btnGuardar);
        JButton btnCancelar = boton("CANCELAR", PANEL, TEXTO);
        btnCancelar.setBounds(320, 550, 260, 50);
        dlg.root.add(btnCancelar);
        dlg.getRootPane().setDefaultButton(btnGuardar);

        btnAnt.addActionListener(e -> {
            idx[0] = (idx[0] + CAMPOS.length - 1) % CAMPOS.length;
            refrescarSelector.run();
            txtNuevo.requestFocusInWindow();
        });
        btnSig.addActionListener(e -> {
            idx[0] = (idx[0] + 1) % CAMPOS.length;
            refrescarSelector.run();
            txtNuevo.requestFocusInWindow();
        });
        btnCancelar.addActionListener(e -> dlg.dispose());
        btnGuardar.addActionListener(e -> guardarCambioCliente(dlg, idx[0], txtNuevo, refrescarSelector));

        refrescarSelector.run();
        dlg.setVisible(true);
    }

    private static String valorActual(int campo, ClienteBoxeo c) {
        return switch (campo) {
            case 0 -> c.getNombre();
            case 1 -> c.getApellido();
            case 2 -> c.getDni();
            case 3 -> String.valueOf(c.getEdad());
            case 4 -> c.getTelefono();
            case 5 -> c.getApodo();
            case 6 -> c.getFechaIngresoFormateada();
            default -> c.getFechaVencimientoFormateada();
        };
    }

    private static void guardarCambioCliente(BaseDialogo dlg, int campo, CampoYguana txtNuevo,
            Runnable refrescarSelector) {
        ClienteBoxeo c = dlg.buscador.seleccionado;
        if (c == null) {
            DialogoUtil.advertencia(dlg, "Primero seleccioná un cliente escribiendo su DNI o su apellido.",
                    "Cliente no seleccionado");
            return;
        }
        String nuevo = txtNuevo.getText().trim();
        if (nuevo.equals(valorActual(campo, c))) {
            DialogoUtil.info(dlg, "El valor ingresado es igual al actual.\nNo hay nada para modificar.",
                    "Sin cambios");
            return;
        }

        String nombre = c.getNombre();
        String apellido = c.getApellido();
        String dni = c.getDni();
        String edad = String.valueOf(c.getEdad());
        String telefono = c.getTelefono();
        String apodo = c.getApodo();
        String ingreso = c.getFechaIngresoFormateada();
        LocalDate venc = c.getFechaVencimiento();

        try {
            switch (campo) {
                case 0 -> nombre = nuevo;
                case 1 -> apellido = nuevo;
                case 2 -> dni = nuevo;
                case 3 -> edad = nuevo;
                case 4 -> telefono = nuevo;
                case 5 -> apodo = nuevo;
                case 6 -> ingreso = nuevo;
                default -> venc = parsearVencimiento(nuevo);
            }

            ClienteBoxeo validado = Interfaz_AnadirCliente.validarYConstruirCliente(
                    nombre, apellido, dni, edad, telefono, apodo, ingreso);

            if (validado.getFechaIngreso().isAfter(venc)) {
                if (campo == 7) {
                    throw new FechaInvalidaException("La fecha de vencimiento no puede ser anterior a la fecha de "
                            + "ingreso (" + validado.getFechaIngresoFormateada() + ").");
                }
                throw new FechaInvalidaException("La fecha de ingreso no puede ser posterior al vencimiento actual ("
                        + c.getFechaVencimientoFormateada() + ").\nModificá primero el vencimiento.");
            }

            validado.setId(c.getId());
            validado.setActivo(true);
            validado.setFechaVencimiento(venc);

            ClienteBoxeo guardado = BaseDatosYguana.actualizarCliente(c.getDni(), validado);
            dlg.buscador.mostrar(guardado);
            refrescarSelector.run();
            DialogoUtil.exito(dlg,
                    CAMPOS[campo] + " actualizado correctamente para " + guardado.getNombreCompleto() + ".\n"
                            + "El cambio ya se ve en todas las pantallas del sistema.",
                    "Cliente modificado");
        } catch (DatosClienteInvalidosException ex) {
            DialogoUtil.advertencia(dlg, ex.getMessage(), "Dato inválido");
            txtNuevo.requestFocusInWindow();
        } catch (FechaInvalidaException ex) {
            DialogoUtil.error(dlg, ex.getMessage(), "Fecha inválida");
            txtNuevo.requestFocusInWindow();
        } catch (ClienteDuplicadoException ex) {
            DialogoUtil.advertencia(dlg, ex.getMessage() + "\nVerificá el número de documento ingresado.",
                    "DNI ya registrado");
            txtNuevo.requestFocusInWindow();
        } catch (ClienteNoEncontradoException ex) {
            DialogoUtil.error(dlg, ex.getMessage(), "Cliente no encontrado");
        } catch (SQLException ex) {
            DialogoUtil.error(dlg, "No se pudo guardar el cambio en la base de datos:\n" + ex.getMessage(),
                    "Error de Base de Datos");
        }
    }

    private static LocalDate parsearVencimiento(String texto) throws FechaInvalidaException {
        try {
            return Interfaz_AnadirCliente.parsearFechaIngreso(texto);
        } catch (FechaInvalidaException ex) {
            throw new FechaInvalidaException(ex.getMessage().replace("fecha de ingreso", "fecha de vencimiento"));
        }
    }

    // =========================================================================
    // 2. MODIFICAR PRECIO
    // =========================================================================

    public static void modificarPrecio(Window padre) {
        final BaseDialogo dlg = new BaseDialogo(padre, "MODIFICAR PRECIO",
                "Precio de la cuota mensual del club", 560, 420);

        dlg.agregarEtiqueta("Precio actual", 40, 100, 300, 22);
        final JLabel lblPrecio = new JLabel(formatearPrecio(BaseDatosYguana.obtenerPrecioCuota()));
        lblPrecio.setFont(new Font("Segoe UI", Font.BOLD, 36));
        lblPrecio.setForeground(VERDE);
        lblPrecio.setBounds(40, 124, 480, 50);
        dlg.root.add(lblPrecio);

        dlg.agregarEtiqueta("Nuevo precio", 40, 190, 300, 22);
        final CampoYguana txtPrecio = new CampoYguana("Ej: 15000");
        txtPrecio.setBounds(40, 216, 480, 44);
        dlg.root.add(txtPrecio);

        dlg.hint.setBounds(40, 270, 480, 50);
        dlg.root.add(dlg.hint);
        dlg.hint(
                "Este valor queda guardado para uso futuro. Por ahora no se aplica a los pagos de cuotas.",
                GRIS);

        JButton btnGuardar = boton("GUARDAR PRECIO", VERDE, new Color(15, 20, 10));
        btnGuardar.setBounds(40, 340, 230, 50);
        dlg.root.add(btnGuardar);
        JButton btnCancelar = boton("CANCELAR", PANEL, TEXTO);
        btnCancelar.setBounds(290, 340, 230, 50);
        dlg.root.add(btnCancelar);
        dlg.getRootPane().setDefaultButton(btnGuardar);

        btnCancelar.addActionListener(e -> dlg.dispose());
        btnGuardar.addActionListener(e -> {
            try {
                double nuevo = parsearPrecio(txtPrecio.getText());
                BaseDatosYguana.actualizarPrecioCuota(nuevo);
                lblPrecio.setText(formatearPrecio(BaseDatosYguana.obtenerPrecioCuota()));
                txtPrecio.setText("");
                DialogoUtil.exito(dlg, "El precio de la cuota quedó guardado en " + formatearPrecio(nuevo) + ".",
                        "Precio actualizado");
            } catch (DatosClienteInvalidosException ex) {
                DialogoUtil.advertencia(dlg, ex.getMessage(), "Precio inválido");
                txtPrecio.requestFocusInWindow();
            } catch (SQLException ex) {
                DialogoUtil.error(dlg, "No se pudo guardar el precio en la base de datos:\n" + ex.getMessage(),
                        "Error de Base de Datos");
            }
        });

        dlg.setVisible(true);
    }

    private static double parsearPrecio(String raw) throws DatosClienteInvalidosException {
        String s = raw == null ? "" : raw.trim().replace("$", "").replace(" ", "");
        if (s.isEmpty()) {
            throw new DatosClienteInvalidosException("PRECIO", "Por favor ingresá el nuevo precio.");
        }
        if (s.contains(",")) {
            s = s.replace(".", "").replace(",", ".");
        } else if (s.matches("\\d{1,3}(\\.\\d{3})+")) {
            s = s.replace(".", "");
        }
        double valor;
        try {
            valor = Double.parseDouble(s);
        } catch (NumberFormatException ex) {
            throw new DatosClienteInvalidosException("PRECIO",
                    "El precio debe ser un número válido (ejemplo: 15000 o 15000,50).");
        }
        if (Double.isNaN(valor) || Double.isInfinite(valor) || valor <= 0) {
            throw new DatosClienteInvalidosException("PRECIO", "El precio debe ser mayor que cero.");
        }
        if (valor > 100_000_000) {
            throw new DatosClienteInvalidosException("PRECIO", "El precio ingresado es demasiado alto.");
        }
        return Math.round(valor * 100.0) / 100.0;
    }

    private static String formatearPrecio(double precio) {
        if (precio <= 0) {
            return "Sin definir";
        }
        return String.format(Locale.forLanguageTag("es-AR"), "$ %,.2f", precio);
    }

    // =========================================================================
    // 3. ELIMINAR CLIENTE
    // =========================================================================

    public static void eliminarCliente(Window padre) {
        final BaseDialogo dlg = new BaseDialogo(padre, "ELIMINAR CLIENTE",
                "Buscá al cliente por DNI o apellido para eliminarlo del sistema", 620, 520);

        dlg.buscador = new BuscadorCliente(dlg, 40, 96, 540, c -> {
        });

        dlg.hint.setBounds(40, 320, 540, 56);
        dlg.root.add(dlg.hint);
        dlg.hint("Se eliminará el cliente y todos sus pagos registrados. Esta acción no se puede deshacer.", AVISO);

        JButton btnEliminar = boton("ELIMINAR CLIENTE", ROJO, Color.WHITE);
        btnEliminar.setBounds(40, 410, 260, 50);
        dlg.root.add(btnEliminar);
        JButton btnCancelar = boton("CERRAR", PANEL, TEXTO);
        btnCancelar.setBounds(320, 410, 260, 50);
        dlg.root.add(btnCancelar);

        btnCancelar.addActionListener(e -> dlg.dispose());
        btnEliminar.addActionListener(e -> {
            ClienteBoxeo c = dlg.buscador.seleccionado;
            if (c == null) {
                DialogoUtil.advertencia(dlg, "Primero seleccioná un cliente escribiendo su DNI o su apellido.",
                        "Cliente no seleccionado");
                return;
            }
            boolean confirmado = DialogoUtil.confirmar(dlg,
                    "¿Seguro que querés eliminar a " + c.getNombreCompleto() + " (DNI " + c.getDni() + ")?\n"
                            + "Se borrarán también todos sus pagos registrados.\n"
                            + "Esta acción no se puede deshacer.",
                    "Confirmar eliminación");
            if (!confirmado) {
                return;
            }
            try {
                int pagos = BaseDatosYguana.eliminarClientePorDni(c.getDni());
                dlg.buscador.limpiar();
                dlg.hint("Se eliminará el cliente y todos sus pagos registrados. Esta acción no se puede deshacer.",
                        AVISO);
                DialogoUtil.exito(dlg,
                        c.getNombreCompleto() + " fue eliminado del sistema"
                                + (pagos > 0 ? " junto con " + pagos + " pago(s) registrado(s)." : "."),
                        "Cliente eliminado");
            } catch (ClienteNoEncontradoException ex) {
                dlg.buscador.limpiar();
                DialogoUtil.error(dlg, ex.getMessage(), "Cliente no encontrado");
            } catch (SQLException ex) {
                DialogoUtil.error(dlg, "No se pudo eliminar el cliente de la base de datos:\n" + ex.getMessage(),
                        "Error de Base de Datos");
            }
        });

        dlg.setVisible(true);
    }

    // =========================================================================
    // COMPONENTES COMPARTIDOS
    // =========================================================================

    /** Buscador DNI / Apellido con autocompletado bidireccional y ficha del cliente. */
    private static class BuscadorCliente {
        final CampoYguana txtDni = new CampoYguana("Ej: 45659263");
        final CampoYguana txtApellido = new CampoYguana("Ej: Charubi");
        final JLabel lblInfo = new JLabel();
        final BaseDialogo dlg;
        final Consumer<ClienteBoxeo> alSeleccionar;
        ClienteBoxeo seleccionado;
        private boolean auto;
        private boolean dniAuto;
        private boolean apellidoAuto;

        BuscadorCliente(BaseDialogo dlg, int x, int y, int ancho, Consumer<ClienteBoxeo> alSeleccionar) {
            this.dlg = dlg;
            this.alSeleccionar = alSeleccionar;
            int mitad = (ancho - 20) / 2;

            dlg.agregarEtiqueta("DNI", x, y, mitad, 22);
            txtDni.setBounds(x, y + 24, mitad, 44);
            dlg.root.add(txtDni);

            dlg.agregarEtiqueta("Apellido", x + mitad + 20, y, mitad, 22);
            txtApellido.setBounds(x + mitad + 20, y + 24, mitad, 44);
            dlg.root.add(txtApellido);

            JPanel ficha = new JPanel(new BorderLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(PANEL);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.setColor(BORDE);
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
                    g2.dispose();
                }
            };
            ficha.setOpaque(false);
            lblInfo.setFont(FUENTE);
            lblInfo.setForeground(TEXTO);
            lblInfo.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
            ficha.add(lblInfo, BorderLayout.CENTER);
            ficha.setBounds(x, y + 84, ancho, 120);
            dlg.root.add(ficha);

            actualizarInfo();
            alCambiar(txtDni, this::alCambiarDni);
            alCambiar(txtApellido, this::alCambiarApellido);
        }

        private void alCambiarDni() {
            if (auto) {
                return;
            }
            String dni = txtDni.getText().trim().replace(".", "").replace(" ", "");
            dniAuto = false;
            ClienteBoxeo c = dni.length() >= 7 ? BaseDatosYguana.obtenerClientePorDni(dni) : null;
            if (c != null) {
                setTexto(txtApellido, c.getApellido());
                apellidoAuto = true;
                dlg.hint(" ", TEXTO);
            } else {
                if (apellidoAuto) {
                    setTexto(txtApellido, "");
                    apellidoAuto = false;
                }
                if (dni.length() >= 7) {
                    dlg.hint("No hay ningún cliente registrado con el DNI " + dni + ".", ROJO);
                } else {
                    dlg.hint(" ", TEXTO);
                }
            }
            fijar(c);
        }

        private void alCambiarApellido() {
            if (auto) {
                return;
            }
            apellidoAuto = false;
            String ap = txtApellido.getText().trim();
            if (ap.isEmpty()) {
                limpiarDniAuto();
                dlg.hint(" ", TEXTO);
                fijar(null);
                return;
            }
            List<ClienteBoxeo> lista = BaseDatosYguana.buscarClientesPorApellidoYNombre(ap, "");
            if (lista.size() == 1) {
                setTexto(txtDni, lista.get(0).getDni());
                dniAuto = true;
                dlg.hint(" ", TEXTO);
                fijar(lista.get(0));
            } else {
                limpiarDniAuto();
                if (lista.isEmpty()) {
                    dlg.hint("No se encontró ningún cliente con ese apellido.", ROJO);
                } else {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < lista.size() && i < 4; i++) {
                        sb.append(i > 0 ? ", " : "").append(lista.get(i).getNombre()).append(" (")
                                .append(lista.get(i).getDni()).append(")");
                    }
                    dlg.hint("Hay " + lista.size() + " clientes con ese apellido: " + sb
                            + (lista.size() > 4 ? "…" : "") + ".\nIngresá el DNI para elegir uno.", AVISO);
                }
                fijar(null);
            }
        }

        private void limpiarDniAuto() {
            if (dniAuto) {
                setTexto(txtDni, "");
                dniAuto = false;
            }
        }

        private void setTexto(JTextField campo, String texto) {
            auto = true;
            try {
                campo.setText(texto);
            } finally {
                auto = false;
            }
        }

        private void fijar(ClienteBoxeo c) {
            seleccionado = c;
            actualizarInfo();
            alSeleccionar.accept(c);
        }

        /** Muestra un cliente (por ejemplo, tras guardar cambios) sin disparar la búsqueda. */
        void mostrar(ClienteBoxeo c) {
            setTexto(txtDni, c.getDni());
            setTexto(txtApellido, c.getApellido());
            dniAuto = false;
            apellidoAuto = false;
            seleccionado = c;
            actualizarInfo();
        }

        void limpiar() {
            setTexto(txtDni, "");
            setTexto(txtApellido, "");
            dniAuto = false;
            apellidoAuto = false;
            fijar(null);
            txtDni.requestFocusInWindow();
        }

        private void actualizarInfo() {
            if (seleccionado == null) {
                lblInfo.setText("<html><div style='color:#96A291'>Ningún cliente seleccionado.<br>"
                        + "Escribí el DNI o el apellido para buscarlo.</div></html>");
                return;
            }
            ClienteBoxeo c = seleccionado;
            String apodo = c.getApodo().isBlank() ? "" : " &nbsp;<span style='color:#91E119'>\""
                    + esc(c.getApodo()) + "\"</span>";
            String color = switch (c.getEstadoCuota()) {
                case "VENCIDO" -> "#EB4646";
                case "POR VENCER" -> "#FFC446";
                default -> "#91E119";
            };
            lblInfo.setText("<html><b style='font-size:18px'>" + esc(c.getNombre()) + " " + esc(c.getApellido())
                    + "</b>" + apodo + "<br>DNI " + esc(c.getDni()) + " &nbsp;·&nbsp; " + c.getEdad()
                    + " años &nbsp;·&nbsp; Tel. " + esc(c.getTelefono()) + "<br>Ingreso " + c.getFechaIngresoFormateada()
                    + " &nbsp;·&nbsp; Vence " + c.getFechaVencimientoFormateada() + "<br>Estado: <b style='color:"
                    + color + "'>" + c.getEstadoCuota() + "</b></html>");
        }
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static void alCambiar(JTextComponent campo, Runnable accion) {
        campo.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                accion.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                accion.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                accion.run();
            }
        });
    }

    private static void configurarFechaAuto(JTextField campo, java.util.function.BooleanSupplier activo) {
        campo.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (!activo.getAsBoolean()) {
                    return;
                }
                char c = e.getKeyChar();
                if (Character.isISOControl(c)) {
                    return;
                }
                if (!Character.isDigit(c) && c != '/' && c != '-') {
                    e.consume();
                    return;
                }
                String actual = campo.getText();
                if (actual.length() >= 10 && campo.getSelectedText() == null) {
                    e.consume();
                    return;
                }
                if (Character.isDigit(c) && campo.getSelectedText() == null
                        && (actual.length() == 2 || actual.length() == 5)) {
                    campo.setText(actual + "/");
                }
            }
        });
    }

    private static JButton boton(String texto, Color fondo, Color letra) {
        JButton b = new JButton(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                Color c = fondo;
                if (getModel().isPressed()) {
                    c = fondo.darker();
                } else if (getModel().isRollover()) {
                    c = fondo.brighter();
                }
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                if (fondo == PANEL) {
                    g2.setColor(BORDE);
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
                }
                g2.setFont(FUENTE_NEGRITA);
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(letra);
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setRolloverEnabled(true);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Campo de texto oscuro con borde verde al enfocarse. */
    private static class CampoYguana extends JTextField {
        private final String placeholder;

        CampoYguana(String placeholder) {
            this.placeholder = placeholder;
            setOpaque(false);
            setForeground(TEXTO);
            setCaretColor(VERDE);
            setFont(new Font("Segoe UI", Font.PLAIN, 17));
            setSelectionColor(new Color(145, 225, 25, 150));
            setSelectedTextColor(Color.BLACK);
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(PANEL);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g2.setColor(hasFocus() ? VERDE : BORDE);
            g2.setStroke(new BasicStroke(hasFocus() ? 2.2f : 1.5f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 14, 14);
            g2.dispose();
            super.paintComponent(g);
            if (getText().isEmpty() && !hasFocus()) {
                Graphics2D g3 = (Graphics2D) g.create();
                g3.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g3.setColor(new Color(110, 122, 105));
                g3.setFont(getFont());
                FontMetrics fm = g3.getFontMetrics();
                g3.drawString(placeholder, 14, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g3.dispose();
            }
        }
    }

    /** Ventana modal sin marco, con el estilo oscuro/verde de Yguana Boxing Club. */
    private static class BaseDialogo extends JDialog {
        final JPanel root;
        final JLabel hint = new JLabel(" ");
        BuscadorCliente buscador;
        private final int ancho;
        private Point arrastre;

        BaseDialogo(Window owner, String titulo, String subtitulo, int w, int h) {
            super(owner, Dialog.ModalityType.APPLICATION_MODAL);
            this.ancho = w;
            setUndecorated(true);
            setSize(w, h);
            setResizable(false);
            setLocationRelativeTo(owner);
            setShape(new RoundRectangle2D.Double(0, 0, w, h, 26, 26));

            root = new JPanel(null) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setPaint(new GradientPaint(0, 0, new Color(26, 31, 24), 0, getHeight(),
                            new Color(11, 13, 11)));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                    g2.setColor(VERDE);
                    g2.setStroke(new BasicStroke(3f));
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 26, 26);
                    g2.dispose();
                }
            };
            setContentPane(root);

            JLabel lblTitulo = new JLabel(titulo);
            lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 26));
            lblTitulo.setForeground(VERDE);
            lblTitulo.setBounds(40, 20, w - 120, 36);
            root.add(lblTitulo);

            JLabel lblSub = new JLabel(subtitulo);
            lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            lblSub.setForeground(GRIS);
            lblSub.setBounds(40, 56, w - 80, 22);
            root.add(lblSub);

            JButton btnX = boton("X", new Color(30, 35, 28), TEXTO);
            btnX.setBounds(w - 62, 18, 34, 34);
            btnX.addActionListener(e -> dispose());
            root.add(btnX);

            hint.setVerticalAlignment(SwingConstants.TOP);
            hint.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            hint.setForeground(TEXTO);

            root.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    arrastre = e.getPoint();
                }
            });
            root.addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseDragged(MouseEvent e) {
                    if (arrastre != null) {
                        Point p = e.getLocationOnScreen();
                        setLocation(p.x - arrastre.x, p.y - arrastre.y);
                    }
                }
            });

            getRootPane().registerKeyboardAction(e -> dispose(),
                    KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        }

        void agregarEtiqueta(String texto, int x, int y, int w, int h) {
            JLabel l = new JLabel(texto);
            l.setFont(FUENTE_NEGRITA);
            l.setForeground(TEXTO);
            l.setBounds(x, y, w, h);
            root.add(l);
        }

        /** Mensaje de ayuda/estado de la ventana (admite saltos de línea). */
        void hint(String texto, Color color) {
            hint.setForeground(color);
            hint.setText("<html><div style='width:" + (ancho - 100) + "px'>"
                    + esc(texto).replace("\n", "<br>") + "</div></html>");
        }
    }
}
