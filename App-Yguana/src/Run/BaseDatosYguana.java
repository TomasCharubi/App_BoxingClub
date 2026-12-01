package Run;

import Dato.ClienteBoxeo;
import Interfaces.ClienteDuplicadoException;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Gestor de base de datos relacional SQLite exclusivo para Yguana Boxing Club.
 * Crea y administra el archivo local "yguana_boxing.db" con las tablas:
 * - administrador (usuario único YGUANA con contraseña cifrada PBKDF2)
 * - clientes (nombre, apellido, dni, edad, telefono, apodo, fecha_ingreso)
 * - pagos_cuotas (preparada para el registro de cuotas mensuales y reportes)
 */
public class BaseDatosYguana {

    public static final String ADMIN_USUARIO_DEFAULT = "YGUANA";
    public static final String ADMIN_PASS_DEFAULT = "2026";
    private static final String DB_FILENAME = "yguana_boxing.db";
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static volatile String jdbcUrl = null;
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
     * tanto al ejecutar desde VS Code / raíz del proyecto, desde App-Yguana, o instalado.
     */
    public static synchronized File obtenerArchivoBaseDatos() {
        // 1. Si existe la subcarpeta App-Yguana desde el directorio actual (ejecución desde raíz)
        File dirAppYguana = new File("App-Yguana");
        if (dirAppYguana.isDirectory() && dirAppYguana.canWrite()) {
            return new File(dirAppYguana, DB_FILENAME);
        }

        // 2. Si ya estamos parados dentro de App-Yguana y es escribible
        File cwd = new File(".").getAbsoluteFile();
        if (cwd.canWrite() && (new File("src/Imagenes").exists() || new File("lib/sqlite-jdbc.jar").exists())) {
            return new File(DB_FILENAME);
        }

        // 3. Fallback seguro en %APPDATA%/YguanaBoxingClub (para instalaciones en Archivos de Programa)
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

    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(obtenerUrl());
        try (Statement pragmas = conn.createStatement()) {
            pragmas.execute("PRAGMA foreign_keys = ON;");
            pragmas.execute("PRAGMA busy_timeout = 5000;");
        }
        return conn;
    }

    public static String getUltimoError() {
        return ultimoError;
    }

    /**
     * Inicializa el esquema limpio de Yguana Boxing Club y asegura la cuenta YGUANA.
     */
    public static synchronized void inicializar() {
        try (Connection conn = getConnection();
                Statement stmt = conn.createStatement()) {

            stmt.execute("PRAGMA journal_mode = WAL;");

            // 1. Tabla de administrador único
            stmt.execute("CREATE TABLE IF NOT EXISTS administrador ("
                    + "usuario TEXT PRIMARY KEY,"
                    + "contrasena_hash TEXT NOT NULL,"
                    + "fecha_actualizacion TEXT NOT NULL"
                    + ");");

            // 2. Tabla de clientes del club de boxeo (fiel al Formulario de Cliente)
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
                    + "activo INTEGER NOT NULL DEFAULT 1,"
                    + "creado_en TEXT NOT NULL"
                    + ");");

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_clientes_nombre ON clientes(apellido, nombre);");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_clientes_ingreso ON clientes(fecha_ingreso_iso);");

            // 3. Tabla de pagos mensuales de cuotas (relacionada con clientes por DNI)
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

            asegurarAdminPorDefecto(conn);
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al inicializar BaseDatosYguana: " + e.getMessage());
        }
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

    /**
     * Verifica el usuario y contraseña contra la tabla administrador.
     */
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

    /**
     * Actualiza la contraseña cifrada (PBKDF2 + Salt) del administrador único.
     */
    public static boolean actualizarContrasenaAdmin(String usuario, String nuevaContrasena) {
        inicializar();
        String sql = "UPDATE administrador SET contrasena_hash = ?, fecha_actualizacion = ? WHERE UPPER(usuario) = UPPER(?)";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, PasswordHasher.hash(nuevaContrasena));
            ps.setString(2, LocalDateTime.now().format(TS_FMT));
            ps.setString(3, usuario.trim());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al actualizar contraseña de administrador: " + e.getMessage());
            return false;
        }
    }

    // =========================================================================
    // GESTIÓN DE CLIENTES DE YGUANA BOXING CLUB
    // =========================================================================

    /**
     * Comprueba si ya existe un cliente registrado con ese DNI.
     */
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

    /**
     * Registra un nuevo cliente en la base de datos de Yguana Boxing Club.
     *
     * @throws ClienteDuplicadoException si el DNI ya está registrado.
     * @throws SQLException              si ocurre un error de escritura en SQLite.
     */
    public static void guardarCliente(ClienteBoxeo cliente) throws ClienteDuplicadoException, SQLException {
        inicializar();

        if (existeClientePorDni(cliente.getDni())) {
            throw new ClienteDuplicadoException(cliente.getDni());
        }

        String sql = "INSERT INTO clientes "
                + "(dni, nombre, apellido, edad, telefono, apodo, fecha_ingreso, fecha_ingreso_iso, activo, creado_en) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cliente.getDni());
            ps.setString(2, cliente.getNombre());
            ps.setString(3, cliente.getApellido());
            ps.setInt(4, cliente.getEdad());
            ps.setString(5, cliente.getTelefono());
            ps.setString(6, cliente.getApodo());
            ps.setString(7, cliente.getFechaIngresoFormateada());
            ps.setString(8, cliente.getFechaIngresoIso());
            ps.setInt(9, cliente.isActivo() ? 1 : 0);
            ps.setString(10, LocalDateTime.now().format(TS_FMT));

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    cliente.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            if (e.getMessage() != null && e.getMessage().toUpperCase().contains("UNIQUE")) {
                throw new ClienteDuplicadoException(cliente.getDni());
            }
            throw e;
        }
    }

    /**
     * Busca y devuelve un cliente por su DNI, o null si no existe.
     */
    public static ClienteBoxeo obtenerClientePorDni(String dni) {
        String sql = "SELECT id, nombre, apellido, dni, edad, telefono, apodo, fecha_ingreso_iso, activo "
                + "FROM clientes WHERE dni = ?";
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
     * Lista todos los clientes activos ordenados alfabéticamente por apellido y nombre.
     */
    public static List<ClienteBoxeo> listarClientesActivos() {
        List<ClienteBoxeo> lista = new ArrayList<>();
        String sql = "SELECT id, nombre, apellido, dni, edad, telefono, apodo, fecha_ingreso_iso, activo "
                + "FROM clientes WHERE activo = 1 ORDER BY apellido ASC, nombre ASC";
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
     * Cuenta el total de clientes activos registrados en el club.
     */
    public static int contarClientesActivos() {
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

    private static ClienteBoxeo mapearCliente(ResultSet rs) throws SQLException {
        String iso = rs.getString("fecha_ingreso_iso");
        LocalDate fecha = (iso != null && !iso.isBlank()) ? LocalDate.parse(iso) : LocalDate.now();
        return new ClienteBoxeo(
                rs.getInt("id"),
                rs.getString("nombre"),
                rs.getString("apellido"),
                rs.getString("dni"),
                rs.getInt("edad"),
                rs.getString("telefono"),
                rs.getString("apodo"),
                fecha,
                rs.getInt("activo") == 1);
    }
}
