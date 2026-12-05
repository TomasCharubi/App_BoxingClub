package Run;

import Dato.ClienteBoxeo;
import Interfaces.ClienteDuplicadoException;
import Interfaces.ClienteNoEncontradoException;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Gestor de base de datos relacional SQLite exclusivo para Yguana Boxing Club.
 * Crea y administra el archivo local "yguana_boxing.db" con las tablas:
 * - administrador (usuario único YGUANA con contraseña cifrada PBKDF2)
 * - clientes (nombre, apellido, dni, edad, telefono, apodo, fecha_ingreso,
 * fecha_vencimiento)
 * - pagos_cuotas (pagos mensuales vinculados por clave foránea al DNI del
 * cliente)
 */
public class BaseDatosYguana {

    public static final String ADMIN_USUARIO_DEFAULT = "YGUANA";
    public static final String ADMIN_PASS_DEFAULT = "2026";
    private static final String DB_FILENAME = "yguana_boxing.db";
    private static final String CLAVE_PRECIO_CUOTA = "precio_cuota";
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final Object INIT_LOCK = new Object();
    private static volatile File archivoPersonalizado = null;
    private static volatile String jdbcUrl = null;
    private static volatile boolean esquemaInicializado = false;
    private static volatile String ultimoError = "";

    static {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            System.err.println("Error: No se encontró el driver SQLite JDBC en lib/sqlite-jdbc.jar: " + e.getMessage());
        }
    }

    /**
     * Determina de forma consistente la ubicación del archivo yguana_boxing.db
     * tanto al ejecutar desde VS Code / raíz del proyecto, desde App-Yguana, o
     * instalado.
     */
    public static synchronized File obtenerArchivoBaseDatos() {
        if (archivoPersonalizado != null) {
            return archivoPersonalizado;
        }
        File dirAppYguana = new File("App-Yguana");
        if (dirAppYguana.isDirectory() && dirAppYguana.canWrite()) {
            return new File(dirAppYguana, DB_FILENAME);
        }

        File cwd = new File(".").getAbsoluteFile();
        if (cwd.canWrite() && (new File("src/Imagenes").exists() || new File("lib/sqlite-jdbc.jar").exists())) {
            return new File(DB_FILENAME);
        }

        String appData = System.getenv("APPDATA");
        File dirDatos = (appData != null && !appData.isBlank())
                ? new File(appData, "YguanaBoxingClub")
                : new File(System.getProperty("user.home"), ".yguana_boxing_club");
        if (!dirDatos.exists()) {
            dirDatos.mkdirs();
        }
        return new File(dirDatos, DB_FILENAME);
    }

    private static String obtenerUrl() {
        if (jdbcUrl == null) {
            File dbFile = obtenerArchivoBaseDatos();
            jdbcUrl = "jdbc:sqlite:" + dbFile.getAbsolutePath();
        }
        return jdbcUrl;
    }

    static Connection abrirConexionInterna() throws SQLException {
        Connection conn = DriverManager.getConnection(obtenerUrl());
        try (Statement pragmas = conn.createStatement()) {
            pragmas.execute("PRAGMA foreign_keys = ON;");
            pragmas.execute("PRAGMA busy_timeout = 5000;");
        }
        return conn;
    }

    public static Connection getConnection() throws SQLException {
        return abrirConexionInterna();
    }

    static void configurarArchivoBaseDatosParaPrueba(File archivo) {
        synchronized (INIT_LOCK) {
            archivoPersonalizado = archivo;
            jdbcUrl = archivo != null ? "jdbc:sqlite:" + archivo.getAbsolutePath() : null;
            esquemaInicializado = false;
        }
    }

    public static String getUltimoError() {
        return ultimoError;
    }

    /**
     * Inicializa una única vez el esquema SQLite local, asegura la cuenta YGUANA y
     * coordina el respaldo local + recuperación/sincronización con TiDB Cloud.
     */
    public static void inicializar() {
        if (esquemaInicializado) {
            return;
        }
        synchronized (INIT_LOCK) {
            if (esquemaInicializado) {
                return;
            }
            try (Connection conn = abrirConexionInterna();
                    Statement stmt = conn.createStatement()) {

                stmt.execute("PRAGMA journal_mode = WAL;");

                // 1. Tabla de administrador único
                stmt.execute("CREATE TABLE IF NOT EXISTS administrador ("
                        + "usuario TEXT PRIMARY KEY,"
                        + "contrasena_hash TEXT NOT NULL,"
                        + "fecha_actualizacion TEXT NOT NULL"
                        + ");");

                // 2. Tabla de clientes del club de boxeo
                stmt.execute("CREATE TABLE IF NOT EXISTS clientes ("
                        + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                        + "dni TEXT NOT NULL UNIQUE,"
                        + "nombre TEXT NOT NULL,"
                        + "apellido TEXT NOT NULL,"
                        + "edad INTEGER NOT NULL CHECK (edad > 0 AND edad < 120),"
                        + "telefono TEXT NOT NULL,"
                        + "apodo TEXT NOT NULL DEFAULT '',"
                        + "fecha_ingreso TEXT NOT NULL,"
                        + "fecha_ingreso_iso TEXT NOT NULL,"
                        + "fecha_vencimiento_iso TEXT DEFAULT NULL,"
                        + "activo INTEGER NOT NULL DEFAULT 1,"
                        + "creado_en TEXT NOT NULL"
                        + ");");

                try {
                    stmt.execute("ALTER TABLE clientes ADD COLUMN fecha_vencimiento_iso TEXT DEFAULT NULL;");
                } catch (SQLException ignored) {
                }
                stmt.execute("UPDATE clientes SET fecha_vencimiento_iso = date(fecha_ingreso_iso, '+1 month') "
                        + "WHERE fecha_vencimiento_iso IS NULL OR TRIM(fecha_vencimiento_iso) = '';");

                stmt.execute("CREATE INDEX IF NOT EXISTS idx_clientes_nombre ON clientes(apellido, nombre);");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_clientes_ingreso ON clientes(fecha_ingreso_iso);");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_clientes_vencimiento ON clientes(fecha_vencimiento_iso);");

                // 3. Tabla de pagos mensuales de cuotas
                stmt.execute("CREATE TABLE IF NOT EXISTS pagos_cuotas ("
                        + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                        + "dni_cliente TEXT NOT NULL,"
                        + "mes INTEGER NOT NULL CHECK (mes BETWEEN 1 AND 12),"
                        + "anio INTEGER NOT NULL,"
                        + "monto REAL NOT NULL CHECK (monto >= 0),"
                        + "metodo_pago TEXT NOT NULL DEFAULT 'Efectivo',"
                        + "fecha_pago TEXT NOT NULL,"
                        + "fecha_pago_iso TEXT NOT NULL,"
                        + "observaciones TEXT NOT NULL DEFAULT '',"
                        + "FOREIGN KEY (dni_cliente) REFERENCES clientes(dni) ON UPDATE CASCADE ON DELETE RESTRICT"
                        + ");");

                stmt.execute("CREATE INDEX IF NOT EXISTS idx_pagos_dni ON pagos_cuotas(dni_cliente);");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_pagos_periodo ON pagos_cuotas(anio, mes);");

                // 4. Tabla de configuración general y metadatos de sincronización
                stmt.execute("CREATE TABLE IF NOT EXISTS configuracion ("
                        + "clave TEXT PRIMARY KEY,"
                        + "valor TEXT NOT NULL"
                        + ");");
                stmt.execute("INSERT OR IGNORE INTO configuracion (clave, valor) VALUES ('" + CLAVE_PRECIO_CUOTA
                        + "', '0');");

                asegurarAdminPorDefecto(conn);
                inicializarMetadatosSincronizacion(conn);
            } catch (SQLException e) {
                ultimoError = e.getMessage();
                System.err.println("Error al inicializar BaseDatosYguana: " + e.getMessage());
            }

            SincronizadorNubeYguana.iniciarYRecuperarSiCorresponde();
            esquemaInicializado = true;
        }
    }

    private static void inicializarMetadatosSincronizacion(Connection conn) throws SQLException {
        boolean tieneRev = false;
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM configuracion WHERE clave = ?")) {
            ps.setString(1, SincronizadorNubeYguana.KEY_SYNC_REV);
            try (ResultSet rs = ps.executeQuery()) {
                tieneRev = rs.next();
            }
        }
        if (!tieneRev) {
            int cantClientes = 0;
            try (Statement st = conn.createStatement();
                    ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM clientes")) {
                if (rs.next()) {
                    cantClientes = rs.getInt(1);
                }
            }
            // Si la base ya tenía clientes cargados (PC actual), marcarla lista para subir a la nube
            String revInicial = cantClientes > 0 ? "1" : "0";
            String pendInicial = cantClientes > 0 ? "1" : "0";
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT OR IGNORE INTO configuracion (clave, valor) VALUES (?, ?)")) {
                ps.setString(1, SincronizadorNubeYguana.KEY_SYNC_REV);
                ps.setString(2, revInicial);
                ps.executeUpdate();
                ps.setString(1, SincronizadorNubeYguana.KEY_SYNC_BASE);
                ps.setString(2, "0");
                ps.executeUpdate();
                ps.setString(1, SincronizadorNubeYguana.KEY_SYNC_PEND);
                ps.setString(2, pendInicial);
                ps.executeUpdate();
            }
        }
    }

    private static void registrarCambioLocalEnConexion(Connection conn) throws SQLException {
        long revActual = 0L;
        try (PreparedStatement ps = conn.prepareStatement("SELECT valor FROM configuracion WHERE clave = ?")) {
            ps.setString(1, SincronizadorNubeYguana.KEY_SYNC_REV);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    try {
                        revActual = Long.parseLong(rs.getString(1).trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        String sqlMeta = "INSERT INTO configuracion (clave, valor) VALUES (?, ?) "
                + "ON CONFLICT(clave) DO UPDATE SET valor = excluded.valor";
        try (PreparedStatement ps = conn.prepareStatement(sqlMeta)) {
            ps.setString(1, SincronizadorNubeYguana.KEY_SYNC_REV);
            ps.setString(2, Long.toString(revActual + 1));
            ps.executeUpdate();

            ps.setString(1, SincronizadorNubeYguana.KEY_SYNC_PEND);
            ps.setString(2, "1");
            ps.executeUpdate();
        }
    }

    // =========================================================================
    // CONFIGURACIÓN: PRECIO DE LA CUOTA, MODIFICAR Y ELIMINAR CLIENTES
    // =========================================================================

    /**
     * Precio vigente de la cuota mensual del club (aplicado en altas y cobros).
     */
    public static double obtenerPrecioCuota() {
        inicializar();
        String sql = "SELECT valor FROM configuracion WHERE clave = ?";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, CLAVE_PRECIO_CUOTA);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Double.parseDouble(rs.getString(1));
                }
            }
        } catch (SQLException | NumberFormatException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al obtener el precio de la cuota: " + e.getMessage());
        }
        return 0.0;
    }

    public static void actualizarPrecioCuota(double nuevoPrecio) throws SQLException {
        inicializar();
        String sql = "INSERT INTO configuracion (clave, valor) VALUES (?, ?) "
                + "ON CONFLICT(clave) DO UPDATE SET valor = excluded.valor";
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, CLAVE_PRECIO_CUOTA);
                ps.setString(2, Double.toString(nuevoPrecio));
                ps.executeUpdate();
                registrarCambioLocalEnConexion(conn);
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            throw e;
        }
        SincronizadorNubeYguana.solicitarSincronizacionEnSegundoPlano();
    }

    /**
     * Reemplaza los datos del cliente identificado por {@code dniOriginal}.
     * Si el DNI cambia, también se actualizan sus pagos registrados para que
     * toda la información siga vinculada. Todas las pantallas leen de esta
     * misma base, por lo que el cambio se ve en todas ellas.
     */
    public static ClienteBoxeo actualizarCliente(String dniOriginal, ClienteBoxeo nuevo)
            throws ClienteNoEncontradoException, ClienteDuplicadoException, SQLException {
        inicializar();
        String dniViejo = dniOriginal == null ? "" : dniOriginal.trim();
        if (obtenerClientePorDni(dniViejo) == null) {
            throw new ClienteNoEncontradoException("El cliente con DNI " + dniViejo + " ya no existe en el sistema.");
        }
        boolean cambiaDni = !dniViejo.equals(nuevo.getDni());
        if (cambiaDni && existeClientePorDni(nuevo.getDni())) {
            throw new ClienteDuplicadoException(nuevo.getDni());
        }

        String sqlUpd = "UPDATE clientes SET dni = ?, nombre = ?, apellido = ?, edad = ?, telefono = ?, apodo = ?, "
                + "fecha_ingreso = ?, fecha_ingreso_iso = ?, fecha_vencimiento_iso = ? WHERE dni = ?";
        String sqlPagos = "UPDATE pagos_cuotas SET dni_cliente = ? WHERE dni_cliente = ?";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (Statement st = conn.createStatement();
                    PreparedStatement psUpd = conn.prepareStatement(sqlUpd);
                    PreparedStatement psPagos = conn.prepareStatement(sqlPagos)) {
                st.execute("PRAGMA defer_foreign_keys = ON;");

                psUpd.setString(1, nuevo.getDni());
                psUpd.setString(2, nuevo.getNombre());
                psUpd.setString(3, nuevo.getApellido());
                psUpd.setInt(4, nuevo.getEdad());
                psUpd.setString(5, nuevo.getTelefono());
                psUpd.setString(6, nuevo.getApodo());
                psUpd.setString(7, nuevo.getFechaIngresoFormateada());
                psUpd.setString(8, nuevo.getFechaIngresoIso());
                psUpd.setString(9, nuevo.getFechaVencimientoIso());
                psUpd.setString(10, dniViejo);
                psUpd.executeUpdate();

                if (cambiaDni) {
                    psPagos.setString(1, nuevo.getDni());
                    psPagos.setString(2, dniViejo);
                    psPagos.executeUpdate();
                }
                registrarCambioLocalEnConexion(conn);
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                ultimoError = ex.getMessage();
                if (ex.getMessage() != null && ex.getMessage().toUpperCase().contains("UNIQUE")) {
                    throw new ClienteDuplicadoException(nuevo.getDni());
                }
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        SincronizadorNubeYguana.solicitarSincronizacionEnSegundoPlano();
        return obtenerClientePorDni(nuevo.getDni());
    }

    /**
     * Elimina definitivamente al cliente y todos sus pagos registrados.
     *
     * @return cantidad de pagos eliminados junto con el cliente.
     */
    public static int eliminarClientePorDni(String dni) throws ClienteNoEncontradoException, SQLException {
        inicializar();
        String dniLimpio = dni == null ? "" : dni.trim();
        int pagosEliminados;
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psPagos = conn.prepareStatement("DELETE FROM pagos_cuotas WHERE dni_cliente = ?");
                    PreparedStatement psCli = conn.prepareStatement("DELETE FROM clientes WHERE dni = ?")) {
                psPagos.setString(1, dniLimpio);
                pagosEliminados = psPagos.executeUpdate();
                psCli.setString(1, dniLimpio);
                if (psCli.executeUpdate() == 0) {
                    conn.rollback();
                    throw new ClienteNoEncontradoException(
                            "No se encontró ningún cliente con el DNI " + dniLimpio + ".");
                }
                registrarCambioLocalEnConexion(conn);
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                ultimoError = ex.getMessage();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        SincronizadorNubeYguana.solicitarSincronizacionEnSegundoPlano();
        return pagosEliminados;
    }

    private static void asegurarAdminPorDefecto(Connection conn) throws SQLException {
        String sqlCheck = "SELECT 1 FROM administrador WHERE UPPER(usuario) = ?";
        try (PreparedStatement ps = conn.prepareStatement(sqlCheck)) {
            ps.setString(1, ADMIN_USUARIO_DEFAULT);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    String sqlIns = "INSERT INTO administrador (usuario, contrasena_hash, fecha_actualizacion) VALUES (?, ?, ?)";
                    try (PreparedStatement ins = conn.prepareStatement(sqlIns)) {
                        ins.setString(1, ADMIN_USUARIO_DEFAULT);
                        ins.setString(2, PasswordHasher.hash(ADMIN_PASS_DEFAULT));
                        ins.setString(3, LocalDateTime.now().format(TS_FMT));
                        ins.executeUpdate();
                    }
                }
            }
        }
    }

    // =========================================================================
    // AUTENTICACIÓN Y GESTIÓN DE CONTRASEÑA DEL ADMINISTRADOR ÚNICO
    // =========================================================================

    public static boolean verificarLoginAdmin(String usuario, String contrasena) {
        inicializar();
        String sql = "SELECT contrasena_hash FROM administrador WHERE UPPER(usuario) = UPPER(?)";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, usuario.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String hash = rs.getString("contrasena_hash");
                    return PasswordHasher.verificar(contrasena, hash);
                }
            }
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al verificar administrador: " + e.getMessage());
        }
        return false;
    }

    public static boolean actualizarContrasenaAdmin(String usuario, String nuevaContrasena) {
        inicializar();
        String sql = "UPDATE administrador SET contrasena_hash = ?, fecha_actualizacion = ? WHERE UPPER(usuario) = UPPER(?)";
        boolean actualizado = false;
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, PasswordHasher.hash(nuevaContrasena));
                ps.setString(2, LocalDateTime.now().format(TS_FMT));
                ps.setString(3, usuario.trim());
                actualizado = ps.executeUpdate() > 0;
                if (actualizado) {
                    registrarCambioLocalEnConexion(conn);
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al actualizar contraseña de administrador: " + e.getMessage());
            return false;
        }
        if (actualizado) {
            SincronizadorNubeYguana.solicitarSincronizacionEnSegundoPlano();
        }
        return actualizado;
    }

    // =========================================================================
    // GESTIÓN DE CLIENTES E INFORME GENERAL
    // =========================================================================

    public static boolean existeClientePorDni(String dni) {
        String sql = "SELECT 1 FROM clientes WHERE dni = ?";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dni.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al consultar DNI de cliente: " + e.getMessage());
            return false;
        }
    }

    public static void guardarCliente(ClienteBoxeo cliente) throws ClienteDuplicadoException, SQLException {
        inicializar();

        if (existeClientePorDni(cliente.getDni())) {
            throw new ClienteDuplicadoException(cliente.getDni());
        }

        double precioVigente = obtenerPrecioCuota();
        String sql = "INSERT INTO clientes "
                + "(dni, nombre, apellido, edad, telefono, apodo, fecha_ingreso, fecha_ingreso_iso, fecha_vencimiento_iso, activo, creado_en) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, cliente.getDni());
                ps.setString(2, cliente.getNombre());
                ps.setString(3, cliente.getApellido());
                ps.setInt(4, cliente.getEdad());
                ps.setString(5, cliente.getTelefono());
                ps.setString(6, cliente.getApodo());
                ps.setString(7, cliente.getFechaIngresoFormateada());
                ps.setString(8, cliente.getFechaIngresoIso());
                ps.setString(9, cliente.getFechaVencimientoIso());
                ps.setInt(10, cliente.isActivo() ? 1 : 0);
                ps.setString(11, LocalDateTime.now().format(TS_FMT));

                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        cliente.setId(keys.getInt(1));
                    }
                }

                registrarPagoEnTransaccion(conn, cliente.getDni(), cliente.getFechaIngreso(), precioVigente,
                        "Cuota inicial hasta " + cliente.getFechaVencimientoFormateada());
                registrarCambioLocalEnConexion(conn);

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            if (e.getMessage() != null && e.getMessage().toUpperCase().contains("UNIQUE")) {
                throw new ClienteDuplicadoException(cliente.getDni());
            }
            throw e;
        }
        SincronizadorNubeYguana.solicitarSincronizacionEnSegundoPlano();
    }

    public static ClienteBoxeo obtenerClientePorDni(String dni) {
        inicializar();
        String sql = "SELECT c.id, c.nombre, c.apellido, c.dni, c.edad, c.telefono, c.apodo, "
                + "c.fecha_ingreso_iso, c.fecha_vencimiento_iso, c.activo, "
                + "(SELECT MAX(p.fecha_pago_iso) FROM pagos_cuotas p WHERE p.dni_cliente = c.dni) AS ultimo_pago_iso "
                + "FROM clientes c WHERE c.dni = ?";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dni.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearCliente(rs);
                }
            }
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al obtener cliente por DNI: " + e.getMessage());
        }
        return null;
    }

    /**
     * Lista todos los clientes activos para el Informe General, calculando su fecha
     * de vencimiento
     * a partir de su vencimiento registrado o último pago de cuota mensual.
     */
    public static List<ClienteBoxeo> listarClientesActivos() {
        inicializar();
        List<ClienteBoxeo> lista = new ArrayList<>();
        String sql = "SELECT c.id, c.nombre, c.apellido, c.dni, c.edad, c.telefono, c.apodo, "
                + "c.fecha_ingreso_iso, c.fecha_vencimiento_iso, c.activo, "
                + "(SELECT MAX(p.fecha_pago_iso) FROM pagos_cuotas p WHERE p.dni_cliente = c.dni) AS ultimo_pago_iso "
                + "FROM clientes c WHERE c.activo = 1 ORDER BY LOWER(c.apellido) ASC, LOWER(c.nombre) ASC";
        try (Connection conn = getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                lista.add(mapearCliente(rs));
            }
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al listar clientes: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Lista los clientes activos cuyas cuotas están próximas a vencer entre minDias
     * y maxDias
     * (por defecto 1 a 7 días), ordenados de forma ascendente (1, 2, 3... 7) para
     * mostrar
     * primero los vencimientos más inmediatos en el Informe Rápido.
     */
    public static List<ClienteBoxeo> listarClientesProximosAVencer(int minDias, int maxDias) {
        List<ClienteBoxeo> todos = listarClientesActivos();
        List<ClienteBoxeo> proximos = new ArrayList<>();
        for (ClienteBoxeo c : todos) {
            long dias = c.getDiasParaVencer();
            if (dias >= minDias && dias <= maxDias) {
                proximos.add(c);
            }
        }
        proximos.sort(java.util.Comparator
                .comparingLong(ClienteBoxeo::getDiasParaVencer)
                .thenComparing(c -> normalizarComparacion(c.getApellido()))
                .thenComparing(c -> normalizarComparacion(c.getNombre())));
        return proximos;
    }

    public static int contarClientesActivos() {
        inicializar();
        String sql = "SELECT COUNT(*) FROM clientes WHERE activo = 1";
        try (Connection conn = getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            ultimoError = e.getMessage();
        }
        return 0;
    }

    /**
     * Calcula la nueva fecha de vencimiento al abonar la cuota mensual:
     * Siempre extiende exactamente 1 mes a partir del día efectivo de pago (hoy).
     * Ejemplo: si vencía el 02 y el cliente abona el 08, el nuevo vencimiento será
     * el 08 del mes siguiente.
     */
    public static LocalDate calcularNuevoVencimiento(ClienteBoxeo cliente) {
        return LocalDate.now().plusMonths(1);
    }

    /**
     * Busca clientes activos cuyo apellido y/o nombre coincidan (ignorando tildes y
     * mayúsculas).
     */
    public static List<ClienteBoxeo> buscarClientesPorApellidoYNombre(String apellido, String nombre) {
        String apeBuscado = normalizarComparacion(apellido);
        String nomBuscado = normalizarComparacion(nombre);
        List<ClienteBoxeo> coincidencias = new ArrayList<>();
        if (apeBuscado.isEmpty() && nomBuscado.isEmpty()) {
            return coincidencias;
        }

        for (ClienteBoxeo c : listarClientesActivos()) {
            String apeCli = normalizarComparacion(c.getApellido());
            String nomCli = normalizarComparacion(c.getNombre());

            boolean okApe = apeBuscado.isEmpty() || apeCli.equals(apeBuscado) || apeCli.startsWith(apeBuscado);
            boolean okNom = nomBuscado.isEmpty() || nomCli.equals(nomBuscado) || nomCli.startsWith(nomBuscado);
            if (okApe && okNom) {
                coincidencias.add(c);
            }
        }
        return coincidencias;
    }

    /**
     * Acredita el pago de una cuota mensual (+1 mes) a un cliente YA REGISTRADO.
     * Actualiza la fecha de vencimiento en la tabla clientes (lo que actualiza su
     * estado
     * automáticamente en Informe General) y deja constancia en pagos_cuotas.
     *
     * @throws ClienteNoEncontradoException si el DNI no pertenece a ningún cliente
     *                                      registrado.
     * @throws SQLException                 si ocurre un fallo de base de datos.
     */
    public static ClienteBoxeo acreditarPagoCuotaMensual(String dni)
            throws ClienteNoEncontradoException, SQLException {
        inicializar();
        if (dni == null || dni.isBlank()) {
            throw new ClienteNoEncontradoException("Por favor ingresá el DNI del cliente registrado.");
        }

        String dniLimpio = dni.trim();
        ClienteBoxeo existente = obtenerClientePorDni(dniLimpio);
        if (existente == null || !existente.isActivo()) {
            throw new ClienteNoEncontradoException(
                    "No se encontró ningún cliente registrado con el DNI " + dniLimpio + ".\n"
                            + "Recordá que primero debés darlo de alta en 'Añadir Cliente'.");
        }

        LocalDate hoy = LocalDate.now();
        LocalDate nuevoVencimiento = calcularNuevoVencimiento(existente);
        String nuevoVencFmt = nuevoVencimiento.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        String sqlUpdCliente = "UPDATE clientes SET fecha_vencimiento_iso = ? WHERE dni = ?";
        double precioVigente = obtenerPrecioCuota();

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psUpd = conn.prepareStatement(sqlUpdCliente)) {
                psUpd.setString(1, nuevoVencimiento.toString());
                psUpd.setString(2, existente.getDni());
                psUpd.executeUpdate();

                registrarPagoEnTransaccion(conn, existente.getDni(), hoy, precioVigente,
                        "Cuota mensual acreditada hasta " + nuevoVencFmt);
                registrarCambioLocalEnConexion(conn);

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }

        SincronizadorNubeYguana.solicitarSincronizacionEnSegundoPlano();
        return obtenerClientePorDni(existente.getDni());
    }

    private static void registrarPagoEnTransaccion(Connection conn, String dni, LocalDate fechaPago,
            double monto, String observaciones) throws SQLException {
        LocalDate fecha = fechaPago != null ? fechaPago : LocalDate.now();
        String fechaFmt = fecha.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String sqlInsPago = "INSERT INTO pagos_cuotas "
                + "(dni_cliente, mes, anio, monto, metodo_pago, fecha_pago, fecha_pago_iso, observaciones) "
                + "VALUES (?, ?, ?, ?, 'Efectivo', ?, ?, ?)";
        try (PreparedStatement psIns = conn.prepareStatement(sqlInsPago)) {
            psIns.setString(1, dni);
            psIns.setInt(2, fecha.getMonthValue());
            psIns.setInt(3, fecha.getYear());
            psIns.setDouble(4, monto);
            psIns.setString(5, fechaFmt);
            psIns.setString(6, fecha.toString());
            psIns.setString(7, observaciones != null ? observaciones : "");
            psIns.executeUpdate();
        }
    }

    private static String normalizarComparacion(String s) {
        if (s == null)
            return "";
        String norm = Normalizer.normalize(s.trim().toLowerCase(), Normalizer.Form.NFD);
        return norm.replaceAll("\\p{InCombiningDiacriticalMarks}+", "").replaceAll("\\s+", " ");
    }

    private static ClienteBoxeo mapearCliente(ResultSet rs) throws SQLException {
        String isoIngreso = rs.getString("fecha_ingreso_iso");
        LocalDate fechaIngreso = (isoIngreso != null && !isoIngreso.isBlank())
                ? LocalDate.parse(isoIngreso.trim())
                : LocalDate.now();

        LocalDate fechaVenc = fechaIngreso.plusMonths(1);
        String isoVenc = rs.getString("fecha_vencimiento_iso");
        if (isoVenc != null && !isoVenc.isBlank()) {
            try {
                fechaVenc = LocalDate.parse(isoVenc.trim());
            } catch (Exception ignored) {
            }
        }

        String ultimoPagoIso = rs.getString("ultimo_pago_iso");
        if (ultimoPagoIso != null && !ultimoPagoIso.isBlank() && (isoVenc == null || isoVenc.isBlank())) {
            try {
                fechaVenc = LocalDate.parse(ultimoPagoIso.trim()).plusMonths(1);
            } catch (Exception ignored) {
            }
        }

        return new ClienteBoxeo(
                rs.getInt("id"),
                rs.getString("nombre"),
                rs.getString("apellido"),
                rs.getString("dni"),
                rs.getInt("edad"),
                rs.getString("telefono"),
                rs.getString("apodo"),
                fechaIngreso,
                fechaVenc,
                rs.getInt("activo") == 1);
    }
}
