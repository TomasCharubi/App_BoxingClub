package Run;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Motor híbrido de respaldo y sincronización para Yguana Boxing Club:
 * 1) Respaldo local atómico en caliente (SQLite VACUUM INTO) conservando el
 *    último estado y hasta 30 copias diarias.
 * 2) Sincronización automática en segundo plano con TiDB Cloud / MySQL por
 *    SSL/TLS con control de revisión (_sync_revision / sync_control) para:
 *    - Subir los datos cargados en una PC hacia la nube.
 *    - Descargar todo automáticamente al instalar en una PC nueva.
 *    - Evitar que una PC con datos viejos pise datos más nuevos del club.
 */
public final class SincronizadorNubeYguana {

    public static final String ARCHIVO_PROPIEDADES = "yguana_cloud.properties";
    static final String KEY_SYNC_REV = "_sync_revision";
    static final String KEY_SYNC_BASE = "_sync_base_rev";
    static final String KEY_SYNC_PEND = "_sync_pendiente";
    static final String KEY_SYNC_OK = "_sync_ultimo_ok";

    private static final int DIAS_RETENCION_LOCAL = 30;
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Object SYNC_LOCK = new Object();
    private static final AtomicBoolean TAREA_ENCOLADA = new AtomicBoolean(false);
    private static final AtomicBoolean INICIADO = new AtomicBoolean(false);

    // Permite inyectar un conector en pruebas automatizadas sin depender de red
    @FunctionalInterface
    public interface ConectorRemoto {
        Connection abrir() throws SQLException;
    }

    private static volatile ConectorRemoto conectorPrueba = null;
    private static volatile String ultimoEstadoSincronizacion = "Pendiente de inicio";

    private static final ScheduledExecutorService EXECUTOR = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "Yguana-Cloud-Sync");
        t.setDaemon(true);
        return t;
    });

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ignored) {
            // El driver MySQL se carga cuando está en lib/mysql-connector-j-9.3.0.jar
        }
    }

    private SincronizadorNubeYguana() {
    }

    static void configurarConectorPrueba(ConectorRemoto conector) {
        conectorPrueba = conector;
    }

    public static String getUltimoEstadoSincronizacion() {
        return ultimoEstadoSincronizacion;
    }

    // =========================================================================
    // CICLO DE VIDA E INICIO AUTOMÁTICO
    // =========================================================================

    /**
     * Se invoca una vez al inicializar BaseDatosYguana:
     * - Si la BD local está recién creada/vacía, intenta restaurar primero desde
     *   TiDB Cloud (o en su defecto desde el último respaldo local).
     * - Registra tarea periódica de reintento (cada 60s si hubo cortes de Wi-Fi)
     *   y hook de cierre seguro para no perder cambios recientes al cerrar la app.
     */
    public static void iniciarYRecuperarSiCorresponde() {
        boolean primeraVez = INICIADO.compareAndSet(false, true);

        try {
            if (esBaseLocalVaciaSinHistorial()) {
                boolean restauradoNube = false;
                if (estaNubeConfigurada()) {
                    restauradoNube = sincronizarAhora();
                }
                if (!restauradoNube) {
                    restaurarDesdeRespaldoLocalSiExiste();
                }
            }
        } catch (Exception e) {
            System.err.println("Aviso en verificación inicial de respaldo: " + e.getMessage());
        }

        if (primeraVez) {
            sincronizarCredencialesEnInstaladorLocal();
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    ejecutarRespaldoLocalSilencioso();
                    if (hayCambiosPendientesLocales() && estaNubeConfigurada()) {
                        sincronizarAhora();
                    }
                } catch (Exception ignored) {
                }
            }, "Yguana-Shutdown-Backup"));

            // Sincronización inicial en segundo plano + reintento cada 60s si quedó algo pendiente
            solicitarSincronizacionEnSegundoPlano();
            EXECUTOR.scheduleWithFixedDelay(() -> {
                try {
                    if (estaNubeConfigurada() && hayCambiosPendientesLocales()) {
                        sincronizarAhora();
                    }
                } catch (Exception ignored) {
                }
            }, 60, 60, TimeUnit.SECONDS);
        }
    }

    /**
     * Encola un respaldo local + sincronización a TiDB Cloud en segundo plano
     * sin bloquear jamás la interfaz gráfica.
     */
    public static void solicitarSincronizacionEnSegundoPlano() {
        if (TAREA_ENCOLADA.compareAndSet(false, true)) {
            EXECUTOR.schedule(() -> {
                try {
                    ejecutarRespaldoLocalSilencioso();
                    if (estaNubeConfigurada()) {
                        sincronizarAhora();
                    } else {
                        ultimoEstadoSincronizacion = "Respaldo local OK (nube no configurada aún)";
                    }
                } finally {
                    TAREA_ENCOLADA.set(false);
                    if (estaNubeConfigurada() && hayCambiosPendientesLocales() && conectorPrueba != null) {
                        // En pruebas rápidas, asegura vaciar cambios consecutivos
                    }
                }
            }, 250, TimeUnit.MILLISECONDS);
        }
    }

    // =========================================================================
    // RESPALDO LOCAL ATÓMICO (SQLite VACUUM INTO)
    // =========================================================================

    public static File obtenerCarpetaRespaldosLocales() {
        File dbFile = BaseDatosYguana.obtenerArchivoBaseDatos().getAbsoluteFile();
        File parent = dbFile.getParentFile();
        File dirBackups = new File(parent, "backups");
        if (!dirBackups.exists()) {
            dirBackups.mkdirs();
        }
        return dirBackups;
    }

    public static void ejecutarRespaldoLocalSilencioso() {
        synchronized (SYNC_LOCK) {
            File dir = obtenerCarpetaRespaldosLocales();
            File tmp = new File(dir, "yguana_respaldo_tmp.db");
            File ultimo = new File(dir, "yguana_ultimo_respaldo.db");
            File diario = new File(dir, "yguana_backup_" + LocalDate.now() + ".db");

            if (tmp.exists()) {
                tmp.delete();
            }

            String rutaEscapada = tmp.getAbsolutePath().replace("'", "''");
            try (Connection conn = BaseDatosYguana.abrirConexionInterna();
                    Statement st = conn.createStatement()) {
                st.execute("PRAGMA wal_checkpoint(PASSIVE);");
                st.execute("VACUUM INTO '" + rutaEscapada + "';");
            } catch (SQLException e) {
                if (tmp.exists()) {
                    tmp.delete();
                }
                System.err.println("Aviso: no se pudo generar respaldo local: " + e.getMessage());
                return;
            }

            try {
                Files.move(tmp.toPath(), ultimo.toPath(),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception exMove) {
                try {
                    Files.move(tmp.toPath(), ultimo.toPath(), StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception ignored) {
                }
            }

            try {
                if (ultimo.exists()) {
                    Files.copy(ultimo.toPath(), diario.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
                limpiarRespaldosDiariosAntiguos(dir);
            } catch (Exception ignored) {
            }
        }
    }

    private static void limpiarRespaldosDiariosAntiguos(File dir) {
        LocalDate limite = LocalDate.now().minusDays(DIAS_RETENCION_LOCAL);
        File[] archivos = dir.listFiles((d, name) -> name.startsWith("yguana_backup_") && name.endsWith(".db"));
        if (archivos == null) {
            return;
        }
        for (File f : archivos) {
            String nombre = f.getName();
            String fechaTxt = nombre.substring("yguana_backup_".length(), nombre.length() - 3);
            try {
                LocalDate fechaArchivo = LocalDate.parse(fechaTxt);
                if (fechaArchivo.isBefore(limite)) {
                    f.delete();
                }
            } catch (Exception ignored) {
            }
        }
    }

    private static boolean restaurarDesdeRespaldoLocalSiExiste() {
        File ultimo = new File(obtenerCarpetaRespaldosLocales(), "yguana_ultimo_respaldo.db");
        if (!ultimo.isFile() || ultimo.length() == 0) {
            return false;
        }
        String urlBackup = "jdbc:sqlite:" + ultimo.getAbsolutePath();
        try (Connection connBkp = DriverManager.getConnection(urlBackup)) {
            InstantaneaDatos datos = leerInstantaneaSQLite(connBkp);
            if (!datos.clientes.isEmpty()) {
                aplicarInstantaneaEnSQLite(datos, datos.revisionLocal, false);
                ultimoEstadoSincronizacion = "Recuperado desde respaldo local (" + datos.clientes.size() + " socios)";
                return true;
            }
        } catch (Exception e) {
            System.err.println("No se pudo restaurar respaldo local: " + e.getMessage());
        }
        return false;
    }

    // =========================================================================
    // CONFIGURACIÓN Y CONEXIÓN A TIDB CLOUD / MYSQL (SSL/TLS)
    // =========================================================================

    public static boolean estaNubeConfigurada() {
        if (conectorPrueba != null) {
            return true;
        }
        ConfigNube cfg = cargarConfigNube();
        return cfg != null && cfg.esValida();
    }

    private static final class ConfigNube {
        final String jdbcUrl;
        final String host;
        final int port;
        final String database;
        final String user;
        final String password;
        final boolean ssl;

        ConfigNube(String jdbcUrl, String host, int port, String database, String user, String password, boolean ssl) {
            this.jdbcUrl = jdbcUrl != null ? jdbcUrl.trim() : "";
            this.host = host != null ? host.trim() : "";
            this.port = port > 0 ? port : 4000;
            this.database = (database != null && !database.isBlank()) ? database.trim() : "yguana_boxing";
            this.user = user != null ? user.trim() : "";
            this.password = password != null ? password.trim() : "";
            this.ssl = ssl;
        }

        boolean esValida() {
            if (user.isEmpty() || password.isEmpty()
                    || user.contains("<") || password.contains("<")
                    || host.contains("<") || jdbcUrl.contains("<")) {
                return false;
            }
            return !jdbcUrl.isEmpty() || !host.isEmpty();
        }

        String construirUrl(String nombreBd) {
            if (!jdbcUrl.isEmpty()) {
                return jdbcUrl;
            }
            String dbPath = (nombreBd != null && !nombreBd.isEmpty()) ? "/" + nombreBd : "";
            return "jdbc:mysql://" + host + ":" + port + dbPath;
        }
    }

    private static ConfigNube cargarConfigNube() {
        Properties props = new Properties();

        // 1. Buscar archivo en ubicaciones conocidas o dentro del JAR empaquetado
        List<File> candidatos = new ArrayList<>();
        candidatos.add(new File("App-Yguana", ARCHIVO_PROPIEDADES));
        candidatos.add(new File(ARCHIVO_PROPIEDADES));
        try {
            File jarFile = new File(SincronizadorNubeYguana.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            File jarDir = jarFile.isFile() ? jarFile.getParentFile() : jarFile;
            if (jarDir != null) {
                candidatos.add(new File(jarDir, ARCHIVO_PROPIEDADES));
            }
        } catch (Exception ignored) {
        }
        File dbParent = BaseDatosYguana.obtenerArchivoBaseDatos().getAbsoluteFile().getParentFile();
        if (dbParent != null) {
            candidatos.add(new File(dbParent, ARCHIVO_PROPIEDADES));
        }

        boolean cargado = false;
        for (File f : candidatos) {
            if (f.isFile() && f.canRead()) {
                try (InputStream in = new FileInputStream(f);
                        InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    props.load(reader);
                    cargado = true;
                    break;
                } catch (Exception ignored) {
                }
            }
        }

        if (!cargado) {
            try (InputStream in = SincronizadorNubeYguana.class.getResourceAsStream("/" + ARCHIVO_PROPIEDADES)) {
                if (in != null) {
                    try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                        props.load(reader);
                    }
                }
            } catch (Exception ignored) {
            }
        }

        // 2. Variables de entorno tienen prioridad si están definidas
        String url = leerPropOEnv(props, "tidb.jdbc_url", "YGUANA_DB_URL", "");
        String host = leerPropOEnv(props, "tidb.host", "YGUANA_DB_HOST", "");
        String portStr = leerPropOEnv(props, "tidb.port", "YGUANA_DB_PORT", "4000");
        String db = leerPropOEnv(props, "tidb.database", "YGUANA_DB_NAME", "yguana_boxing");
        String user = leerPropOEnv(props, "tidb.user", "YGUANA_DB_USER", "");
        String pass = leerPropOEnv(props, "tidb.password", "YGUANA_DB_PASSWORD", "");
        String sslStr = leerPropOEnv(props, "tidb.ssl", "YGUANA_DB_SSL", "true");

        int port = 4000;
        try {
            port = Integer.parseInt(portStr.trim());
        } catch (NumberFormatException ignored) {
        }
        boolean ssl = !"false".equalsIgnoreCase(sslStr.trim());

        return new ConfigNube(url, host, port, db, user, pass, ssl);
    }

    private static String leerPropOEnv(Properties p, String propKey, String envKey, String defecto) {
        String env = System.getenv(envKey);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        String sys = System.getProperty(envKey);
        if (sys != null && !sys.isBlank()) {
            return sys.trim();
        }
        String val = p.getProperty(propKey);
        return (val != null) ? val.trim() : defecto;
    }

    private static Connection abrirConexionNube() throws SQLException {
        if (conectorPrueba != null) {
            return conectorPrueba.abrir();
        }
        ConfigNube cfg = cargarConfigNube();
        if (cfg == null || !cfg.esValida()) {
            throw new SQLException("Configuración de TiDB Cloud incompleta en " + ARCHIVO_PROPIEDADES);
        }

        Properties connProps = crearPropiedadesJdbcNube(cfg);
        try {
            return DriverManager.getConnection(cfg.construirUrl(cfg.database), connProps);
        } catch (SQLException ex) {
            // Si la base "yguana_boxing" aún no existe en TiDB Cloud (error 1049), crearla automáticamente
            if (cfg.jdbcUrl.isEmpty() && (ex.getErrorCode() == 1049
                    || (ex.getMessage() != null && ex.getMessage().toLowerCase().contains("unknown database")))) {
                String dbSegura = cfg.database.replaceAll("[^a-zA-Z0-9_]", "");
                try (Connection connInit = abrirConexionInicialSinBase(cfg, connProps);
                        Statement st = connInit.createStatement()) {
                    st.execute("CREATE DATABASE IF NOT EXISTS `" + dbSegura
                            + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;");
                }
                return DriverManager.getConnection(cfg.construirUrl(dbSegura), connProps);
            }
            throw ex;
        }
    }

    private static Connection abrirConexionInicialSinBase(ConfigNube cfg, Properties connProps) throws SQLException {
        SQLException ultimo = null;
        for (String dbBase : new String[] { "", "test", "sys" }) {
            try {
                return DriverManager.getConnection(cfg.construirUrl(dbBase), connProps);
            } catch (SQLException e) {
                ultimo = e;
            }
        }
        throw ultimo;
    }

    private static Properties crearPropiedadesJdbcNube(ConfigNube cfg) {
        Properties p = new Properties();
        p.setProperty("user", cfg.user);
        p.setProperty("password", cfg.password);
        p.setProperty("characterEncoding", "UTF-8");
        p.setProperty("connectTimeout", "6000");
        p.setProperty("socketTimeout", "15000");
        p.setProperty("rewriteBatchedStatements", "true");
        if (cfg.ssl) {
            p.setProperty("sslMode", "VERIFY_IDENTITY");
            p.setProperty("enabledTLSProtocols", "TLSv1.2,TLSv1.3");
        } else {
            p.setProperty("sslMode", "DISABLED");
        }
        return p;
    }

    // =========================================================================
    // MOTOR DE SINCRONIZACIÓN BIDIRECCIONAL CON CONTROL DE REVISIÓN
    // =========================================================================

    /**
     * Ejecuta una sincronización completa e inmediata entre SQLite local y TiDB Cloud.
     *
     * @return true si la comunicación con la nube fue exitosa.
     */
    public static boolean sincronizarAhora() {
        if (!estaNubeConfigurada()) {
            return false;
        }

        synchronized (SYNC_LOCK) {
            try {
                InstantaneaDatos local;
                try (Connection connLocal = BaseDatosYguana.abrirConexionInterna()) {
                    local = leerInstantaneaSQLite(connLocal);
                }

                try (Connection connRemota = abrirConexionNube()) {
                    asegurarEsquemaRemoto(connRemota);
                    long revRemota = obtenerRevisionRemota(connRemota);

                    boolean localVaciaSinHistorial = local.clientes.isEmpty()
                            && local.revisionLocal == 0 && !local.pendiente;

                    // Caso 1: Instalación limpia en una PC nueva -> descargar todo de TiDB Cloud
                    if (localVaciaSinHistorial && revRemota > 0) {
                        InstantaneaDatos nube = leerInstantaneaRemota(connRemota, revRemota);
                        aplicarInstantaneaEnSQLite(nube, revRemota, false);
                        ejecutarRespaldoLocalSilencioso();
                        ultimoEstadoSincronizacion = "Descargado desde TiDB Cloud (rev " + revRemota
                                + ", " + nube.clientes.size() + " socios)";
                        return true;
                    }

                    // Caso 2: Otra PC subió datos más nuevos y acá no hay cambios locales sin subir
                    if (!local.pendiente && revRemota > local.revisionLocal) {
                        ejecutarRespaldoLocalSilencioso();
                        InstantaneaDatos nube = leerInstantaneaRemota(connRemota, revRemota);
                        aplicarInstantaneaEnSQLite(nube, revRemota, false);
                        ultimoEstadoSincronizacion = "Actualizado desde TiDB Cloud (rev " + revRemota + ")";
                        return true;
                    }

                    // Caso 3: Hay cambios locales pendientes (o la nube está vacía y acá ya hay datos)
                    if (local.pendiente || (revRemota == 0 && !local.clientes.isEmpty())) {
                        InstantaneaDatos aSubir = local;
                        if (revRemota > local.baseRevision && revRemota > 0) {
                            // Conflicto (ambas PCs editaron offline): respaldar y fusionar sin perder socios ni pagos
                            ejecutarRespaldoLocalSilencioso();
                            InstantaneaDatos nube = leerInstantaneaRemota(connRemota, revRemota);
                            aSubir = fusionarInstantaneas(nube, local);
                        }

                        long nuevaRev = Math.max(local.revisionLocal, revRemota) + 1;
                        escribirInstantaneaEnRemoto(connRemota, aSubir, nuevaRev);

                        if (aSubir != local) {
                            aplicarInstantaneaEnSQLite(aSubir, nuevaRev, false);
                        } else {
                            marcarSincronizadoEnSQLite(local.revisionLocal, nuevaRev);
                        }
                        ultimoEstadoSincronizacion = "Sincronizado en TiDB Cloud (rev " + nuevaRev
                                + ", " + aSubir.clientes.size() + " socios)";
                        return true;
                    }

                    ultimoEstadoSincronizacion = "Al día con TiDB Cloud (rev " + revRemota + ")";
                    return true;
                }
            } catch (Exception e) {
                ultimoEstadoSincronizacion = "Sin conexión a la nube (respaldo local activo): " + e.getMessage();
                System.err.println("Aviso de sincronización con TiDB Cloud: " + e.getMessage());
                return false;
            }
        }
    }

    private static void asegurarEsquemaRemoto(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS sync_control ("
                    + "id INT PRIMARY KEY,"
                    + "revision BIGINT NOT NULL,"
                    + "actualizado_en VARCHAR(32) NOT NULL,"
                    + "origen VARCHAR(120) NOT NULL"
                    + ");");

            st.execute("CREATE TABLE IF NOT EXISTS administrador ("
                    + "usuario VARCHAR(64) PRIMARY KEY,"
                    + "contrasena_hash VARCHAR(512) NOT NULL,"
                    + "fecha_actualizacion VARCHAR(32) NOT NULL"
                    + ");");

            st.execute("CREATE TABLE IF NOT EXISTS configuracion ("
                    + "clave VARCHAR(64) PRIMARY KEY,"
                    + "valor VARCHAR(255) NOT NULL"
                    + ");");

            st.execute("CREATE TABLE IF NOT EXISTS clientes ("
                    + "id INT PRIMARY KEY,"
                    + "dni VARCHAR(32) NOT NULL UNIQUE,"
                    + "nombre VARCHAR(120) NOT NULL,"
                    + "apellido VARCHAR(120) NOT NULL,"
                    + "edad INT NOT NULL,"
                    + "telefono VARCHAR(64) NOT NULL,"
                    + "apodo VARCHAR(120) NOT NULL DEFAULT '',"
                    + "fecha_ingreso VARCHAR(32) NOT NULL,"
                    + "fecha_ingreso_iso VARCHAR(32) NOT NULL,"
                    + "fecha_vencimiento_iso VARCHAR(32) DEFAULT NULL,"
                    + "activo INT NOT NULL DEFAULT 1,"
                    + "creado_en VARCHAR(32) NOT NULL"
                    + ");");

            st.execute("CREATE TABLE IF NOT EXISTS pagos_cuotas ("
                    + "id INT PRIMARY KEY,"
                    + "dni_cliente VARCHAR(32) NOT NULL,"
                    + "mes INT NOT NULL,"
                    + "anio INT NOT NULL,"
                    + "monto DOUBLE NOT NULL,"
                    + "metodo_pago VARCHAR(64) NOT NULL DEFAULT 'Efectivo',"
                    + "fecha_pago VARCHAR(32) NOT NULL,"
                    + "fecha_pago_iso VARCHAR(32) NOT NULL,"
                    + "observaciones VARCHAR(500) NOT NULL DEFAULT ''"
                    + ");");
            try {
                st.execute("CREATE INDEX idx_pagos_dni ON pagos_cuotas(dni_cliente);");
            } catch (SQLException ignored) {
                // El índice ya existe
            }
        }
    }

    private static long obtenerRevisionRemota(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery("SELECT revision FROM sync_control WHERE id = 1")) {
            if (rs.next()) {
                return rs.getLong(1);
            }
        }
        return 0L;
    }

    // =========================================================================
    // LECTURA / ESCRITURA DE INSTANTÁNEAS COMPLETAS
    // =========================================================================

    private static final class RegAdmin {
        final String usuario, hash, fecha;
        RegAdmin(String u, String h, String f) { usuario = u; hash = h; fecha = f; }
    }

    private static final class RegCliente {
        final int id, edad, activo;
        final String dni, nombre, apellido, telefono, apodo, fechaIngreso, fechaIngresoIso, fechaVencIso, creadoEn;
        RegCliente(int id, String dni, String nom, String ape, int edad, String tel, String apodo,
                String fi, String fiIso, String fvIso, int act, String creado) {
            this.id = id; this.dni = dni; this.nombre = nom; this.apellido = ape; this.edad = edad;
            this.telefono = tel; this.apodo = apodo != null ? apodo : "";
            this.fechaIngreso = fi; this.fechaIngresoIso = fiIso; this.fechaVencIso = fvIso;
            this.activo = act; this.creadoEn = creado;
        }
    }

    private static final class RegPago {
        final int id, mes, anio;
        final double monto;
        final String dniCliente, metodo, fechaPago, fechaPagoIso, observaciones;
        RegPago(int id, String dni, int mes, int anio, double monto, String met, String fp, String fpIso, String obs) {
            this.id = id; this.dniCliente = dni; this.mes = mes; this.anio = anio; this.monto = monto;
            this.metodo = met != null ? met : "Efectivo"; this.fechaPago = fp; this.fechaPagoIso = fpIso;
            this.observaciones = obs != null ? obs : "";
        }
    }

    private static final class InstantaneaDatos {
        long revisionLocal;
        long baseRevision;
        boolean pendiente;
        final List<RegAdmin> admins = new ArrayList<>();
        final Map<String, String> configPublica = new LinkedHashMap<>();
        final List<RegCliente> clientes = new ArrayList<>();
        final List<RegPago> pagos = new ArrayList<>();
    }

    private static InstantaneaDatos leerInstantaneaSQLite(Connection conn) throws SQLException {
        InstantaneaDatos d = new InstantaneaDatos();
        cargarTablasComunes(conn, d, true);
        return d;
    }

    private static InstantaneaDatos leerInstantaneaRemota(Connection conn, long revRemota) throws SQLException {
        InstantaneaDatos d = new InstantaneaDatos();
        d.revisionLocal = revRemota;
        d.baseRevision = revRemota;
        d.pendiente = false;
        cargarTablasComunes(conn, d, false);
        return d;
    }

    private static void cargarTablasComunes(Connection conn, InstantaneaDatos d, boolean leerMetadatosLocales)
            throws SQLException {
        try (Statement st = conn.createStatement()) {
            try (ResultSet rs = st.executeQuery(
                    "SELECT usuario, contrasena_hash, fecha_actualizacion FROM administrador")) {
                while (rs.next()) {
                    d.admins.add(new RegAdmin(rs.getString(1), rs.getString(2), rs.getString(3)));
                }
            }

            try (ResultSet rs = st.executeQuery("SELECT clave, valor FROM configuracion")) {
                while (rs.next()) {
                    String k = rs.getString(1);
                    String v = rs.getString(2);
                    if (k == null) continue;
                    if (k.startsWith("_sync_")) {
                        if (leerMetadatosLocales) {
                            switch (k) {
                                case KEY_SYNC_REV -> d.revisionLocal = parsearLong(v);
                                case KEY_SYNC_BASE -> d.baseRevision = parsearLong(v);
                                case KEY_SYNC_PEND -> d.pendiente = "1".equals(v);
                            }
                        }
                    } else {
                        d.configPublica.put(k, v != null ? v : "");
                    }
                }
            }

            try (ResultSet rs = st.executeQuery(
                    "SELECT id, dni, nombre, apellido, edad, telefono, apodo, fecha_ingreso, "
                            + "fecha_ingreso_iso, fecha_vencimiento_iso, activo, creado_en FROM clientes ORDER BY id ASC")) {
                while (rs.next()) {
                    d.clientes.add(new RegCliente(
                            rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            rs.getInt(5), rs.getString(6), rs.getString(7), rs.getString(8),
                            rs.getString(9), rs.getString(10), rs.getInt(11), rs.getString(12)));
                }
            }

            try (ResultSet rs = st.executeQuery(
                    "SELECT id, dni_cliente, mes, anio, monto, metodo_pago, fecha_pago, "
                            + "fecha_pago_iso, observaciones FROM pagos_cuotas ORDER BY id ASC")) {
                while (rs.next()) {
                    d.pagos.add(new RegPago(
                            rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4),
                            rs.getDouble(5), rs.getString(6), rs.getString(7),
                            rs.getString(8), rs.getString(9)));
                }
            }
        }
    }

    private static void escribirInstantaneaEnRemoto(Connection conn, InstantaneaDatos d, long nuevaRev)
            throws SQLException {
        String ahora = LocalDateTime.now().format(TS_FMT);
        String origen = obtenerNombreEquipo();

        conn.setAutoCommit(false);
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM pagos_cuotas");
            st.executeUpdate("DELETE FROM clientes");
            st.executeUpdate("DELETE FROM configuracion");
            st.executeUpdate("DELETE FROM administrador");

            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO administrador (usuario, contrasena_hash, fecha_actualizacion) VALUES (?, ?, ?)")) {
                for (RegAdmin a : d.admins) {
                    ps.setString(1, a.usuario);
                    ps.setString(2, a.hash);
                    ps.setString(3, a.fecha);
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO configuracion (clave, valor) VALUES (?, ?)")) {
                for (Map.Entry<String, String> e : d.configPublica.entrySet()) {
                    ps.setString(1, e.getKey());
                    ps.setString(2, e.getValue());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO clientes (id, dni, nombre, apellido, edad, telefono, apodo, "
                            + "fecha_ingreso, fecha_ingreso_iso, fecha_vencimiento_iso, activo, creado_en) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                for (RegCliente c : d.clientes) {
                    ps.setInt(1, c.id);
                    ps.setString(2, c.dni);
                    ps.setString(3, c.nombre);
                    ps.setString(4, c.apellido);
                    ps.setInt(5, c.edad);
                    ps.setString(6, c.telefono);
                    ps.setString(7, c.apodo);
                    ps.setString(8, c.fechaIngreso);
                    ps.setString(9, c.fechaIngresoIso);
                    ps.setString(10, c.fechaVencIso);
                    ps.setInt(11, c.activo);
                    ps.setString(12, c.creadoEn);
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO pagos_cuotas (id, dni_cliente, mes, anio, monto, metodo_pago, "
                            + "fecha_pago, fecha_pago_iso, observaciones) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                for (RegPago p : d.pagos) {
                    ps.setInt(1, p.id);
                    ps.setString(2, p.dniCliente);
                    ps.setInt(3, p.mes);
                    ps.setInt(4, p.anio);
                    ps.setDouble(5, p.monto);
                    ps.setString(6, p.metodo);
                    ps.setString(7, p.fechaPago);
                    ps.setString(8, p.fechaPagoIso);
                    ps.setString(9, p.observaciones);
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            st.executeUpdate("DELETE FROM sync_control WHERE id = 1");
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO sync_control (id, revision, actualizado_en, origen) VALUES (1, ?, ?, ?)")) {
                ps.setLong(1, nuevaRev);
                ps.setString(2, ahora);
                ps.setString(3, origen);
                ps.executeUpdate();
            }

            conn.commit();
        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    private static void aplicarInstantaneaEnSQLite(InstantaneaDatos d, long revConfirmada, boolean dejarPendiente)
            throws SQLException {
        synchronized (BaseDatosYguana.class) {
            try (Connection conn = BaseDatosYguana.abrirConexionInterna()) {
                conn.setAutoCommit(false);
                try (Statement st = conn.createStatement()) {
                    st.execute("PRAGMA defer_foreign_keys = ON;");
                    st.executeUpdate("DELETE FROM pagos_cuotas");
                    st.executeUpdate("DELETE FROM clientes");
                    st.executeUpdate("DELETE FROM configuracion");
                    st.executeUpdate("DELETE FROM administrador");

                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO administrador (usuario, contrasena_hash, fecha_actualizacion) VALUES (?, ?, ?)")) {
                        for (RegAdmin a : d.admins) {
                            ps.setString(1, a.usuario);
                            ps.setString(2, a.hash);
                            ps.setString(3, a.fecha);
                            ps.executeUpdate();
                        }
                    }

                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO configuracion (clave, valor) VALUES (?, ?)")) {
                        for (Map.Entry<String, String> e : d.configPublica.entrySet()) {
                            ps.setString(1, e.getKey());
                            ps.setString(2, e.getValue());
                            ps.executeUpdate();
                        }
                        insertarMetaLocal(ps, KEY_SYNC_REV, String.valueOf(revConfirmada));
                        insertarMetaLocal(ps, KEY_SYNC_BASE, String.valueOf(revConfirmada));
                        insertarMetaLocal(ps, KEY_SYNC_PEND, dejarPendiente ? "1" : "0");
                        insertarMetaLocal(ps, KEY_SYNC_OK, LocalDateTime.now().format(TS_FMT));
                    }

                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO clientes (id, dni, nombre, apellido, edad, telefono, apodo, "
                                    + "fecha_ingreso, fecha_ingreso_iso, fecha_vencimiento_iso, activo, creado_en) "
                                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                        for (RegCliente c : d.clientes) {
                            ps.setInt(1, c.id);
                            ps.setString(2, c.dni);
                            ps.setString(3, c.nombre);
                            ps.setString(4, c.apellido);
                            ps.setInt(5, c.edad);
                            ps.setString(6, c.telefono);
                            ps.setString(7, c.apodo);
                            ps.setString(8, c.fechaIngreso);
                            ps.setString(9, c.fechaIngresoIso);
                            ps.setString(10, c.fechaVencIso);
                            ps.setInt(11, c.activo);
                            ps.setString(12, c.creadoEn);
                            ps.executeUpdate();
                        }
                    }

                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO pagos_cuotas (id, dni_cliente, mes, anio, monto, metodo_pago, "
                                    + "fecha_pago, fecha_pago_iso, observaciones) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                        for (RegPago p : d.pagos) {
                            ps.setInt(1, p.id);
                            ps.setString(2, p.dniCliente);
                            ps.setInt(3, p.mes);
                            ps.setInt(4, p.anio);
                            ps.setDouble(5, p.monto);
                            ps.setString(6, p.metodo);
                            ps.setString(7, p.fechaPago);
                            ps.setString(8, p.fechaPagoIso);
                            ps.setString(9, p.observaciones);
                            ps.executeUpdate();
                        }
                    }

                    conn.commit();
                } catch (SQLException ex) {
                    conn.rollback();
                    throw ex;
                } finally {
                    conn.setAutoCommit(true);
                }
            }
        }
    }

    /**
     * Si dos PCs editaron offline a la vez, une clientes y pagos sin descartar altas ni cobros.
     */
    private static InstantaneaDatos fusionarInstantaneas(InstantaneaDatos nube, InstantaneaDatos local) {
        InstantaneaDatos m = new InstantaneaDatos();
        m.admins.addAll(!local.admins.isEmpty() ? local.admins : nube.admins);
        m.configPublica.putAll(nube.configPublica);
        m.configPublica.putAll(local.configPublica);

        Map<String, RegCliente> porDni = new LinkedHashMap<>();
        for (RegCliente c : nube.clientes) {
            porDni.put(c.dni, c);
        }
        int nextCliId = nube.clientes.stream().mapToInt(c -> c.id).max().orElse(0) + 1;
        for (RegCliente c : local.clientes) {
            RegCliente prev = porDni.get(c.dni);
            if (prev == null) {
                porDni.put(c.dni, new RegCliente(nextCliId++, c.dni, c.nombre, c.apellido, c.edad,
                        c.telefono, c.apodo, c.fechaIngreso, c.fechaIngresoIso, c.fechaVencIso, c.activo, c.creadoEn));
            } else {
                String vencMasNuevo = elegirFechaPosterior(prev.fechaVencIso, c.fechaVencIso);
                porDni.put(c.dni, new RegCliente(prev.id, c.dni, c.nombre, c.apellido, c.edad,
                        c.telefono, c.apodo, c.fechaIngreso, c.fechaIngresoIso, vencMasNuevo, c.activo, prev.creadoEn));
            }
        }
        m.clientes.addAll(porDni.values());

        Set<String> clavesPagos = new LinkedHashSet<>();
        int nextPagoId = 1;
        for (RegPago p : nube.pagos) {
            if (porDni.containsKey(p.dniCliente) && clavesPagos.add(claveUnicaPago(p))) {
                m.pagos.add(new RegPago(nextPagoId++, p.dniCliente, p.mes, p.anio,
                        p.monto, p.metodo, p.fechaPago, p.fechaPagoIso, p.observaciones));
            }
        }
        for (RegPago p : local.pagos) {
            if (porDni.containsKey(p.dniCliente) && clavesPagos.add(claveUnicaPago(p))) {
                m.pagos.add(new RegPago(nextPagoId++, p.dniCliente, p.mes, p.anio,
                        p.monto, p.metodo, p.fechaPago, p.fechaPagoIso, p.observaciones));
            }
        }
        return m;
    }

    private static String elegirFechaPosterior(String isoA, String isoB) {
        if (isoA == null || isoA.isBlank()) return isoB;
        if (isoB == null || isoB.isBlank()) return isoA;
        return isoB.compareTo(isoA) >= 0 ? isoB : isoA;
    }

    private static String claveUnicaPago(RegPago p) {
        return p.dniCliente + "|" + p.fechaPagoIso + "|" + p.monto + "|" + p.observaciones;
    }

    private static void insertarMetaLocal(PreparedStatement ps, String clave, String valor) throws SQLException {
        ps.setString(1, clave);
        ps.setString(2, valor);
        ps.executeUpdate();
    }

    private static void marcarSincronizadoEnSQLite(long revSubida, long nuevaRevRemota) throws SQLException {
        synchronized (BaseDatosYguana.class) {
            try (Connection conn = BaseDatosYguana.abrirConexionInterna()) {
                long revActualLocal = leerLongConfigSQLite(conn, KEY_SYNC_REV);
                boolean huboOtroCambioMientrasSubia = revActualLocal > revSubida;

                String sql = "INSERT INTO configuracion (clave, valor) VALUES (?, ?) "
                        + "ON CONFLICT(clave) DO UPDATE SET valor = excluded.valor";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    insertarMetaLocal(ps, KEY_SYNC_BASE, String.valueOf(nuevaRevRemota));
                    insertarMetaLocal(ps, KEY_SYNC_OK, LocalDateTime.now().format(TS_FMT));
                    if (!huboOtroCambioMientrasSubia) {
                        insertarMetaLocal(ps, KEY_SYNC_REV, String.valueOf(nuevaRevRemota));
                        insertarMetaLocal(ps, KEY_SYNC_PEND, "0");
                    }
                }
                if (huboOtroCambioMientrasSubia) {
                    solicitarSincronizacionEnSegundoPlano();
                }
            }
        }
    }

    private static boolean esBaseLocalVaciaSinHistorial() throws SQLException {
        try (Connection conn = BaseDatosYguana.abrirConexionInterna();
                Statement st = conn.createStatement()) {
            long rev = leerLongConfigSQLite(conn, KEY_SYNC_REV);
            long pend = leerLongConfigSQLite(conn, KEY_SYNC_PEND);
            int clientes = 0;
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM clientes")) {
                if (rs.next()) clientes = rs.getInt(1);
            }
            return clientes == 0 && rev == 0 && pend == 0;
        }
    }

    static boolean hayCambiosPendientesLocales() {
        try (Connection conn = BaseDatosYguana.abrirConexionInterna()) {
            return leerLongConfigSQLite(conn, KEY_SYNC_PEND) == 1L;
        } catch (SQLException e) {
            return false;
        }
    }

    private static long leerLongConfigSQLite(Connection conn, String clave) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT valor FROM configuracion WHERE clave = ?")) {
            ps.setString(1, clave);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return parsearLong(rs.getString(1));
                }
            }
        }
        return 0L;
    }

    private static long parsearLong(String s) {
        if (s == null || s.isBlank()) return 0L;
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private static String obtenerNombreEquipo() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return System.getProperty("user.name", "PC-Club");
        }
    }

    /**
     * Si estamos en la PC de desarrollo y yguana_cloud.properties ya tiene credenciales
     * válidas, las copia automáticamente a la carpeta app/ del instalador local (ignorada en Git)
     * para que al llevar la app a la PC del club ya quede lista sin configurar nada extra.
     */
    private static void sincronizarCredencialesEnInstaladorLocal() {
        try {
            if (!estaNubeConfigurada() || conectorPrueba != null) {
                return;
            }
            File origen = new File("App-Yguana", ARCHIVO_PROPIEDADES);
            if (!origen.isFile()) {
                origen = new File(ARCHIVO_PROPIEDADES);
            }
            if (origen.isFile()) {
                for (String sub : new String[] {
                        "App-Yguana/build_installer/YguanaBoxingClub/app",
                        "App-Yguana/build_installer/AppPolideportivo/app" }) {
                    File dirApp = new File(sub);
                    if (dirApp.isDirectory()) {
                        Files.copy(origen.toPath(), new File(dirApp, ARCHIVO_PROPIEDADES).toPath(),
                                StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Utilidad ejecutable desde terminal o IDE para verificar la conexión a TiDB Cloud
     * y forzar una sincronización + respaldo local inmediato.
     */
    public static void main(String[] args) {
        BaseDatosYguana.inicializar();
        ejecutarRespaldoLocalSilencioso();
        System.out.println("Base local: " + BaseDatosYguana.obtenerArchivoBaseDatos().getAbsolutePath());
        System.out.println("Carpeta de respaldos locales: " + obtenerCarpetaRespaldosLocales().getAbsolutePath());
        System.out.println("Nube configurada: " + estaNubeConfigurada());
        if (estaNubeConfigurada()) {
            boolean ok = sincronizarAhora();
            System.out.println("Resultado sincronización: " + (ok ? "EXITOSO" : "FALLÓ"));
            if (ok) {
                imprimirResumenEnVivoDesdeNube();
            }
        }
        System.out.println("Estado: " + getUltimoEstadoSincronizacion());
    }

    private static void imprimirResumenEnVivoDesdeNube() {
        try (Connection conn = abrirConexionNube()) {
            long rev = obtenerRevisionRemota(conn);
            InstantaneaDatos nube = leerInstantaneaRemota(conn, rev);
            System.out.println("\n=== DATOS LEÍDOS EN VIVO DESDE TIDB CLOUD (yguana_boxing) ===");
            System.out.println("Revisión en nube : " + rev);
            System.out.println("Precio de cuota  : $" + nube.configPublica.getOrDefault("precio_cuota", "0"));
            System.out.println("Socios en nube   : " + nube.clientes.size());
            for (RegCliente c : nube.clientes) {
                System.out.println("  • DNI " + c.dni + " | " + c.nombre + " " + c.apellido
                        + " | Ingreso: " + c.fechaIngreso + " | Vence: " + c.fechaVencIso);
            }
            System.out.println("Pagos en nube    : " + nube.pagos.size());
            for (RegPago p : nube.pagos) {
                System.out.println("  • DNI " + p.dniCliente + " | $" + p.monto
                        + " | Fecha: " + p.fechaPago + " | " + p.observaciones);
            }
            System.out.println("=============================================================\n");
        } catch (Exception e) {
            System.err.println("No se pudo leer resumen en vivo desde TiDB Cloud: " + e.getMessage());
        }
    }
}
