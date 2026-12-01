package Run;

import Almacenamiento.Lseo;
import Dato.Cliente;
import Dato.Fecha;
import java.sql.*;

/**
 * Gestor de la base de datos MySQL remota (Railway.app) para persistencia de
 * datos.
 *
 * ─────────────────────────────────────────────────────────────────────────────
 * CONFIGURACIÓN: Completar con las credenciales de tu proyecto en Railway.app
 * Menú del proyecto → MySQL plugin → "Connect" → Variables de entorno
 * ─────────────────────────────────────────────────────────────────────────────
 */
public class DatabaseManager {

    // =========================================================================
    // CREDENCIALES DE RAILWAY (Soporta variables de entorno para mayor seguridad)
    // =========================================================================
    private static String getEnv(String name, String defaultValue) {
        String val = System.getenv(name);
        if (val == null || val.isBlank()) {
            val = System.getProperty(name);
        }
        return (val != null && !val.isBlank()) ? val : defaultValue;
    }

    private static final String DB_HOST = getEnv("MYSQL_HOST", "localhost");
    private static final String DB_PORT = getEnv("MYSQL_PORT", "3306");
    private static final String DB_NAME = getEnv("MYSQL_DATABASE", "yguana_boxing");
    private static final String DB_USER = getEnv("MYSQL_USER", "root");
    private static final String DB_PASS = getEnv("MYSQL_PASSWORD", "");
    // =========================================================================

    /**
     * Construye la URL de conexión JDBC para MySQL con parámetros de seguridad
     * (TLS/SSL)
     * y timeout para no congelar la UI si no hay internet.
     */
    private static String buildURL() {
        return "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/" + DB_NAME
                + "?useSSL=true"
                + "&allowPublicKeyRetrieval=true"
                + "&serverTimezone=America/Argentina/Buenos_Aires"
                + "&connectTimeout=5000"
                + "&socketTimeout=15000"
                + "&autoReconnect=true"
                + "&cachePrepStmts=true"
                + "&prepStmtCacheSize=250"
                + "&prepStmtCacheSqlLimit=2048"
                + "&useServerPrepStmts=true"
                + "&rewriteBatchedStatements=true";
    }

    private static final String URL = buildURL();
    private static String ultimoError = "";

    // =========================================================================
    // POOL DE CONEXIONES LIVIANO (evita abrir TCP+SSL en cada query)
    // =========================================================================
    private static final int POOL_MAX = 5;
    private static final java.util.concurrent.LinkedBlockingDeque<Connection> pool =
            new java.util.concurrent.LinkedBlockingDeque<>(POOL_MAX);
    private static final java.util.concurrent.atomic.AtomicInteger poolSize =
            new java.util.concurrent.atomic.AtomicInteger(0);

    static {
        // Cerrar todas las conexiones al terminar la aplicación
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            Connection c;
            while ((c = pool.poll()) != null) {
                try { c.close(); } catch (SQLException ignored) {}
            }
        }));
        // Cargar el driver JDBC una sola vez (evita carga repetida en cada getConnection)
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException | NoClassDefFoundError e) {
            throw new ExceptionInInitializerError(
                "Falta la librería MySQL Connector. Asegurate de incluir " +
                "'mysql-connector-j-X.X.X.jar' en la carpeta 'lib' junto al .jar del programa.");
        }
    }

    public static String getUltimoError() {
        return ultimoError;
    }

    /**
     * Obtiene la conexión a la base de datos MySQL remota de forma robusta.
     * Usa un pool interno para reutilizar conexiones y evitar la latencia de
     * abrir una conexión TCP+SSL nueva en cada operación (~100-300ms por conexión).
     * Retorna un proxy que al hacer close() devuelve la conexión al pool en vez
     * de cerrarla, así los try-with-resources existentes funcionan sin cambios.
     */
    public static Connection getConnection() throws SQLException {
        Connection raw = obtenerConexionReal();
        // Envolver en proxy para que close() devuelva al pool en vez de cerrar
        return (Connection) java.lang.reflect.Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{ Connection.class },
                (proxy, method, args) -> {
                    if ("close".equals(method.getName())) {
                        returnConnection(raw);
                        return null;
                    }
                    try {
                        return method.invoke(raw, args);
                    } catch (java.lang.reflect.InvocationTargetException ite) {
                        throw ite.getCause();
                    }
                }
        );
    }

    /** Obtiene una conexión real (del pool o nueva). */
    private static Connection obtenerConexionReal() throws SQLException {
        // Intentar reutilizar una conexión del pool
        Connection conn = pool.poll();
        if (conn != null) {
            try {
                if (!conn.isClosed()) {
                    return conn;
                }
                conn.close();
                poolSize.decrementAndGet();
            } catch (SQLException e) {
                poolSize.decrementAndGet();
            }
        }

        // Crear una conexión nueva
        try {
            Connection newConn = DriverManager.getConnection(URL, DB_USER, DB_PASS);
            poolSize.incrementAndGet();
            return newConn;
        } catch (SQLException e) {
            if (e.getMessage() != null && (e.getMessage().contains("Communications link failure") ||
                    e.getMessage().contains("connect timed out") ||
                    e.getMessage().contains("Connection refused"))) {
                throw new SQLException(
                        "No se pudo conectar al servidor. " +
                                "Verificá tu conexión a internet e intentá de nuevo.");
            }
            throw e;
        }
    }

    /**
     * Devuelve una conexión al pool para reutilización futura.
     * Si el pool está lleno, cierra la conexión directamente.
     */
    private static void returnConnection(Connection conn) {
        if (conn == null) return;
        try {
            if (!conn.isClosed()) {
                if (!pool.offer(conn)) {
                    conn.close();
                    poolSize.decrementAndGet();
                }
            } else {
                conn.close();
                poolSize.decrementAndGet();
            }
        } catch (SQLException e) {
            poolSize.decrementAndGet();
            try { conn.close(); } catch (SQLException ignored) {}
        }
    }

    /**
     * Pre-calienta el pool de conexiones en un hilo de fondo.
     * Se debe llamar al inicio de la app para que el primer login sea inmediato.
     */
    public static void preCalientarConexion() {
        Thread warmup = new Thread(() -> {
            try {
                Connection conn = obtenerConexionReal();
                if (conn != null) {
                    // Verificar con una query liviana y devolver al pool
                    try (Statement s = conn.createStatement()) {
                        s.execute("SELECT 1");
                    }
                    returnConnection(conn);
                }
            } catch (Exception ignored) {
                // Si falla el warmup no importa, el sistema funciona normalmente
            }
        }, "DB-Warmup");
        warmup.setDaemon(true);
        warmup.start();
    }

    /**
     * Inicializa la base de datos y crea las tablas si no existen.
     * Usa sintaxis MySQL (AUTO_INCREMENT en lugar de AUTOINCREMENT de SQLite).
     */
    public static void inicializar() {
        try (Connection conn = getConnection()) {
            if (conn != null) {
                Statement stmt = conn.createStatement();

                // Tabla turnos
                String sql = "CREATE TABLE IF NOT EXISTS turnos ("
                        + "id INT AUTO_INCREMENT PRIMARY KEY,"
                        + "instructor VARCHAR(255) NOT NULL,"
                        + "nombre_cliente VARCHAR(255) NOT NULL,"
                        + "celular VARCHAR(50) NOT NULL DEFAULT '',"
                        + "horario INT NOT NULL,"
                        + "monto INT NOT NULL,"
                        + "dia INT NOT NULL,"
                        + "mes INT NOT NULL,"
                        + "anio INT NOT NULL,"
                        + "clave INT UNIQUE NOT NULL"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";
                stmt.execute(sql);

                // Tabla cuentas
                String sqlCuentas = "CREATE TABLE IF NOT EXISTS cuentas ("
                        + "dni VARCHAR(20) PRIMARY KEY,"
                        + "nombre VARCHAR(255) NOT NULL,"
                        + "apellido VARCHAR(255) NOT NULL,"
                        + "contrasena VARCHAR(255) NOT NULL,"
                        + "tipo VARCHAR(50) NOT NULL,"
                        + "es_estudiante TINYINT NOT NULL DEFAULT 0,"
                        + "fecha_pago_cuota VARCHAR(20) DEFAULT NULL,"
                        + "tiene_rembolso TINYINT NOT NULL DEFAULT 0"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";
                stmt.execute(sqlCuentas);

                // Tabla opiniones
                String sqlOpiniones = "CREATE TABLE IF NOT EXISTS opiniones ("
                        + "id INT AUTO_INCREMENT PRIMARY KEY,"
                        + "dni VARCHAR(20) NOT NULL,"
                        + "calificacion INT NOT NULL DEFAULT 5,"
                        + "opinion TEXT NOT NULL,"
                        + "fecha VARCHAR(30) NOT NULL"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";
                stmt.execute(sqlOpiniones);

                // Tabla reembolsos
                String sqlReembolsos = "CREATE TABLE IF NOT EXISTS reembolsos ("
                        + "id INT AUTO_INCREMENT PRIMARY KEY,"
                        + "dni VARCHAR(20) NOT NULL,"
                        + "nombre_cliente VARCHAR(255),"
                        + "espacio VARCHAR(255) NOT NULL,"
                        + "horario VARCHAR(50) NOT NULL,"
                        + "fecha_alquiler VARCHAR(20) NOT NULL,"
                        + "metodo_pago VARCHAR(100) NOT NULL,"
                        + "fecha_solicitud VARCHAR(30) NOT NULL,"
                        + "estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE'"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";
                stmt.execute(sqlReembolsos);

                // Tabla pagos en efectivo (Verificación de Pagos)
                String sqlPagos = "CREATE TABLE IF NOT EXISTS pagos ("
                        + "id INT AUTO_INCREMENT PRIMARY KEY,"
                        + "dni VARCHAR(20) NOT NULL,"
                        + "nombre VARCHAR(255) NOT NULL,"
                        + "apellido VARCHAR(255) NOT NULL,"
                        + "tipo_usuario VARCHAR(50) NOT NULL DEFAULT 'Cliente',"
                        + "concepto VARCHAR(100) NOT NULL,"
                        + "detalle VARCHAR(255) NOT NULL,"
                        + "monto INT NOT NULL,"
                        + "metodo_pago VARCHAR(50) NOT NULL DEFAULT 'Efectivo',"
                        + "fecha VARCHAR(30) NOT NULL,"
                        + "estado VARCHAR(20) NOT NULL DEFAULT 'Pendiente',"
                        + "id_referencia INT DEFAULT NULL"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";
                stmt.execute(sqlPagos);

                // Migración segura: agregar columna fecha_creacion si no existe
                // (no falla si ya existe; retrocompatible con instalaciones previas)
                try {
                    stmt.execute("ALTER TABLE cuentas ADD COLUMN fecha_creacion VARCHAR(20) DEFAULT NULL");
                    // Rellenar registros existentes sin fecha con la fecha de hoy
                    stmt.execute("UPDATE cuentas SET fecha_creacion = '" + java.time.LocalDate.now()
                            + "' WHERE fecha_creacion IS NULL");
                } catch (SQLException ex) {
                    // La columna ya existe → ignorar el error silenciosamente
                }

                // Migración segura: agregar columna calificacion a opiniones si no existe
                try {
                    stmt.execute("ALTER TABLE opiniones ADD COLUMN calificacion INT NOT NULL DEFAULT 5");
                } catch (SQLException ex) {
                    // La columna ya existe → ignorar el error silenciosamente
                }

                // Migración segura: agregar columna estado a turnos si no existe
                try {
                    stmt.execute("ALTER TABLE turnos ADD COLUMN estado VARCHAR(20) NOT NULL DEFAULT 'APROBADO'");
                } catch (SQLException ex) {
                    // La columna ya existe → ignorar el error silenciosamente
                }

                // Migración segura: agregar columna ban_alquiler_hasta a cuentas si no existe
                try {
                    stmt.execute("ALTER TABLE cuentas ADD COLUMN ban_alquiler_hasta VARCHAR(20) DEFAULT NULL");
                } catch (SQLException ex) {
                    // La columna ya existe → ignorar el error silenciosamente
                }

                // Migración segura: agregar comprobante_img y comprobante_nombre a pagos si no existen
                try {
                    stmt.execute("ALTER TABLE pagos ADD COLUMN comprobante_img MEDIUMBLOB DEFAULT NULL");
                } catch (SQLException ignored) {
                }
                try {
                    stmt.execute("ALTER TABLE pagos ADD COLUMN comprobante_nombre VARCHAR(255) DEFAULT NULL");
                } catch (SQLException ignored) {
                }

                // Sincronizar turnos registrados previamente en efectivo hacia la tabla de pagos
                try {
                    String syncTurnos = "INSERT INTO pagos (dni, nombre, apellido, tipo_usuario, concepto, detalle, monto, metodo_pago, fecha, estado, id_referencia) "
                            + "SELECT t.nombre_cliente, COALESCE(c.nombre, 'Usuario'), COALESCE(c.apellido, '—'), COALESCE(c.tipo, 'Cliente'), "
                            + "'Alquiler de Espacio', CONCAT(t.instructor, ' (', "
                            + "CASE "
                            + "  WHEN t.horario >= 100 THEN CONCAT(LPAD(FLOOR(t.horario/100),2,'0'), ':00 - ', LPAD(MOD(t.horario,100),2,'0'), ':00') "
                            + "  WHEN t.horario = 1 THEN '08:00 - 10:00' "
                            + "  WHEN t.horario = 2 THEN '10:00 - 12:00' "
                            + "  WHEN t.horario = 3 THEN '12:00 - 14:00' "
                            + "  WHEN t.horario = 4 THEN '14:00 - 16:00' "
                            + "  WHEN t.horario = 5 THEN '16:00 - 18:00' "
                            + "  WHEN t.horario = 6 THEN '18:00 - 20:00' "
                            + "  WHEN t.horario = 7 THEN '20:00 - 22:00' "
                            + "  ELSE '08:00 - 22:00' "
                            + "END, ') - ', LPAD(t.dia,2,'0'), '/', LPAD(t.mes,2,'0'), '/', t.anio), "
                            + "CASE WHEN t.monto > 0 THEN t.monto ELSE 8000 END, 'Efectivo', "
                            + "CONCAT(LPAD(t.dia,2,'0'), '/', LPAD(t.mes,2,'0'), '/', t.anio, ' 00:00:00'), "
                            + "'Pendiente', t.clave "
                            + "FROM turnos t "
                            + "LEFT JOIN cuentas c ON c.dni = t.nombre_cliente "
                            + "WHERE (t.celular LIKE '%Efectivo%' OR t.celular = 'Efectivo') "
                            + "AND NOT EXISTS (SELECT 1 FROM pagos p WHERE p.id_referencia = t.clave)";
                    stmt.execute(syncTurnos);
                } catch (SQLException ignored) {
                }

                // Corregir detalles en pagos que hayan quedado con la fecha en lugar del horario en el paréntesis
                try {
                    String updateDetalle = "UPDATE pagos p "
                            + "JOIN turnos t ON p.id_referencia = t.clave "
                            + "SET p.detalle = CONCAT(t.instructor, ' (', "
                            + "CASE "
                            + "  WHEN t.horario >= 100 THEN CONCAT(LPAD(FLOOR(t.horario/100),2,'0'), ':00 - ', LPAD(MOD(t.horario,100),2,'0'), ':00') "
                            + "  WHEN t.horario = 1 THEN '08:00 - 10:00' "
                            + "  WHEN t.horario = 2 THEN '10:00 - 12:00' "
                            + "  WHEN t.horario = 3 THEN '12:00 - 14:00' "
                            + "  WHEN t.horario = 4 THEN '14:00 - 16:00' "
                            + "  WHEN t.horario = 5 THEN '16:00 - 18:00' "
                            + "  WHEN t.horario = 6 THEN '18:00 - 20:00' "
                            + "  WHEN t.horario = 7 THEN '20:00 - 22:00' "
                            + "  ELSE '08:00 - 22:00' "
                            + "END, ') - ', LPAD(t.dia,2,'0'), '/', LPAD(t.mes,2,'0'), '/', t.anio) "
                            + "WHERE p.concepto = 'Alquiler de Espacio' "
                            + "AND (p.detalle NOT LIKE '%:%' OR p.detalle LIKE '%/%/%') "
                            + "AND p.id_referencia IS NOT NULL";
                    stmt.execute(updateDetalle);
                } catch (SQLException ignored) {
                }

                stmt.close();

                // Asegurar existencia de cuenta Administrador segura en la base de datos
                asegurarCuentaAdmin(conn);
            }
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al inicializar la base de datos: " + e.getMessage());
        }
    }

    /**
     * Verifica si un espacio deportivo ya se encuentra alquilado/reservado
     * para una fecha (día/mes/año) y horario específicos.
     * 
     * @param espacio Nombre del espacio (ej: Cancha de fútbol)
     * @param dia     Día
     * @param mes     Mes
     * @param anio    Año
     * @param horario Índice del horario (1 a 7)
     * @return true si ya está ocupado, false si está disponible
     */
    /**
     * Retorna los intervalos de horas [inicio, fin] que ya se encuentran ocupados
     * para un espacio y fecha específicos.
     */
    public static java.util.List<int[]> obtenerIntervalosOcupados(String espacio, int dia, int mes, int anio) {
        // Ejecutar primero la limpieza de turnos o pagos vencidos para reflejar disponibilidad en tiempo real
        procesarPagosVencidos();
        java.util.List<int[]> lista = new java.util.ArrayList<>();
        if (espacio == null || espacio.trim().isEmpty()) return lista;

        String sql = "SELECT horario FROM turnos WHERE LOWER(instructor) = LOWER(?) AND dia = ? AND mes = ? AND anio = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, espacio.trim());
            ps.setInt(2, dia);
            ps.setInt(3, mes);
            ps.setInt(4, anio);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int h = rs.getInt("horario");
                    int ini, fin;
                    if (h >= 100) {
                        ini = h / 100;
                        fin = h % 100;
                    } else {
                        switch (h) {
                            case 1: ini = 8;  fin = 10; break;
                            case 2: ini = 10; fin = 12; break;
                            case 3: ini = 12; fin = 14; break;
                            case 4: ini = 14; fin = 16; break;
                            case 5: ini = 16; fin = 18; break;
                            case 6: ini = 18; fin = 20; break;
                            case 7: ini = 20; fin = 22; break;
                            default: ini = h; fin = h + 1; break;
                        }
                    }
                    lista.add(new int[]{ini, fin});
                }
            }
        } catch (SQLException e) {
            System.err.println("Error en obtenerIntervalosOcupados: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Verifica si un rango de horas [horaInicio, horaFin) se solapa con algún turno ya reservado.
     * Retorna true si hay colisión/solapamiento con algún turno existente.
     */
    public static boolean estaEspacioOcupadoRango(String espacio, int dia, int mes, int anio, int horaInicio, int horaFin) {
        java.util.List<int[]> ocupados = obtenerIntervalosOcupados(espacio, dia, mes, anio);
        for (int[] r : ocupados) {
            // Dos intervalos [ini1, fin1) e [ini2, fin2) se solapan sii: max(ini1, ini2) < min(fin1, fin2)
            if (Math.max(horaInicio, r[0]) < Math.min(horaFin, r[1])) {
                return true;
            }
        }
        return false;
    }

    /**
     * Verifica si un espacio deportivo ya se encuentra alquilado/reservado
     * para una fecha y horario específicos.
     */
    public static boolean estaEspacioOcupado(String espacio, int dia, int mes, int anio, int horario) {
        if (espacio == null || espacio.trim().isEmpty())
            return false;

        int ini, fin;
        if (horario >= 100) {
            ini = horario / 100;
            fin = horario % 100;
        } else {
            switch (horario) {
                case 1: ini = 8;  fin = 10; break;
                case 2: ini = 10; fin = 12; break;
                case 3: ini = 12; fin = 14; break;
                case 4: ini = 14; fin = 16; break;
                case 5: ini = 16; fin = 18; break;
                case 6: ini = 18; fin = 20; break;
                case 7: ini = 20; fin = 22; break;
                default: ini = horario; fin = horario + 1; break;
            }
        }
        return estaEspacioOcupadoRango(espacio, dia, mes, anio, ini, fin);
    }

    /**
     * Guarda un cliente (turno) en la base de datos.
     */
    public static boolean guardarCliente(Cliente c) {
        if (estaEspacioOcupado(c.getInstructor(), c.getFec().getDia(), c.getFec().getMes(), c.getFec().getAño(),
                c.getHorario())) {
            ultimoError = "El espacio '" + c.getInstructor() + "' ya se encuentra alquilado en esa fecha y horario.";
            System.err.println("Error al guardar cliente: " + ultimoError);
            return false;
        }

        String sql = "INSERT INTO turnos(instructor, nombre_cliente, celular, horario, monto, dia, mes, anio, clave) "
                + "VALUES(?,?,?,?,?,?,?,?,?)";

        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, c.getInstructor());
            pstmt.setString(2, c.getNombre());
            pstmt.setString(3, c.getCelular());
            pstmt.setInt(4, c.getHorario());
            pstmt.setInt(5, c.getMonto());
            pstmt.setInt(6, c.getFec().getDia());
            pstmt.setInt(7, c.getFec().getMes());
            pstmt.setInt(8, c.getFec().getAño());
            pstmt.setInt(9, getClave(c));

            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al guardar cliente: " + e.getMessage());
            return false;
        }
    }

    /**
     * Guarda la opinión de un socio en la tabla opiniones con su calificación (1 a
     * 5 estrellas).
     */
    public static boolean guardarOpinion(String dni, String opinion, int calificacion) {
        String sql = "INSERT INTO opiniones(dni, calificacion, opinion, fecha) VALUES(?,?,?,?)";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            pstmt.setInt(2, Math.max(1, Math.min(5, calificacion)));
            pstmt.setString(3, opinion);
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
            pstmt.setString(4, sdf.format(new java.util.Date()));
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            // Retrocompatibilidad si la columna calificacion aún no existe en el motor
            // remoto
            try (Connection conn = getConnection();
                    PreparedStatement pstmtFallback = conn
                            .prepareStatement("INSERT INTO opiniones(dni, opinion, fecha) VALUES(?,?,?)")) {
                pstmtFallback.setString(1, dni);
                pstmtFallback.setString(2, opinion);
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
                pstmtFallback.setString(3, sdf.format(new java.util.Date()));
                pstmtFallback.executeUpdate();
                return true;
            } catch (SQLException e2) {
                ultimoError = e2.getMessage();
                System.err.println("Error al guardar opinion: " + e2.getMessage());
                return false;
            }
        }
    }

    /**
     * Guarda la opinión de un socio (versión sobrecargada con 5 estrellas por
     * defecto).
     */
    public static boolean guardarOpinion(String dni, String opinion) {
        return guardarOpinion(dni, opinion, 5);
    }

    /**
     * Retorna el historial de encuestas (opiniones) enviadas por los
     * socios/clientes,
     * uniendo los datos de la cuenta asociada.
     * Cada elemento es: [dni, nombre, apellido, tipo, esEstudiante (String), fecha,
     * opinion, id, calificacion]
     */
    public static java.util.List<Object[]> getHistorialEncuestas() {
        java.util.List<Object[]> lista = new java.util.ArrayList<>();
        String sql = "SELECT o.id, o.dni, o.calificacion, o.opinion, o.fecha, c.nombre, c.apellido, c.tipo, c.es_estudiante "
                + "FROM opiniones o "
                + "LEFT JOIN cuentas c ON o.dni = c.dni "
                + "ORDER BY o.id DESC";
        try (Connection conn = getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                int id = rs.getInt("id");
                String dni = rs.getString("dni");
                int calificacion = 5;
                try {
                    calificacion = rs.getInt("calificacion");
                    if (calificacion <= 0) {
                        calificacion = 5;
                    }
                } catch (Exception ignored) {
                }
                String opinion = rs.getString("opinion");
                String fecha = rs.getString("fecha");
                String nombre = rs.getString("nombre");
                String apellido = rs.getString("apellido");
                String tipo = rs.getString("tipo");
                int esEstudiante = rs.getInt("es_estudiante");

                if (nombre == null || nombre.isBlank())
                    nombre = "Desconocido";
                if (apellido == null || apellido.isBlank())
                    apellido = "—";
                if (tipo == null || tipo.isBlank())
                    tipo = "Socio";

                String estudianteStr = (esEstudiante == 1) ? "Sí" : "No";

                lista.add(
                        new Object[] { dni, nombre, apellido, tipo, estudianteStr, fecha, opinion, id, calificacion });
            }
        } catch (SQLException e) {
            // Si la consulta falló por columna calificacion, reintentar sin ella
            String sqlFallback = "SELECT o.id, o.dni, o.opinion, o.fecha, c.nombre, c.apellido, c.tipo, c.es_estudiante "
                    + "FROM opiniones o "
                    + "LEFT JOIN cuentas c ON o.dni = c.dni "
                    + "ORDER BY o.id DESC";
            try (Connection conn = getConnection();
                    Statement stmtFallback = conn.createStatement();
                    ResultSet rs = stmtFallback.executeQuery(sqlFallback)) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    String dni = rs.getString("dni");
                    String opinion = rs.getString("opinion");
                    String fecha = rs.getString("fecha");
                    String nombre = rs.getString("nombre");
                    String apellido = rs.getString("apellido");
                    String tipo = rs.getString("tipo");
                    int esEstudiante = rs.getInt("es_estudiante");

                    if (nombre == null || nombre.isBlank())
                        nombre = "Desconocido";
                    if (apellido == null || apellido.isBlank())
                        apellido = "—";
                    if (tipo == null || tipo.isBlank())
                        tipo = "Socio";

                    String estudianteStr = (esEstudiante == 1) ? "Sí" : "No";

                    lista.add(new Object[] { dni, nombre, apellido, tipo, estudianteStr, fecha, opinion, id, 5 });
                }
            } catch (SQLException eFallback) {
                System.err.println("Error en getHistorialEncuestas: " + eFallback.getMessage());
            }
        }
        return lista;
    }

    /**
     * Carga todos los turnos guardados en la lista Lseo al iniciar la app.
     */
    public static void cargarDatos(Lseo lista) {
        String sql = "SELECT instructor, nombre_cliente, celular, horario, monto, dia, mes, anio, clave FROM turnos";

        try (Connection conn = getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Fecha f = new Fecha(rs.getInt("dia"), rs.getInt("mes"), rs.getInt("anio"));
                Cliente c = new Cliente(
                        rs.getString("instructor"),
                        rs.getString("nombre_cliente"),
                        rs.getString("celular"),
                        rs.getInt("horario"),
                        rs.getInt("monto"),
                        f,
                        rs.getInt("clave"));
                lista.insertar(c);
            }
        } catch (SQLException e) {
            System.err.println("Error al cargar datos: " + e.getMessage());
        }
    }

    /**
     * Elimina un turno por su clave hash.
     */
    public static boolean eliminarCliente(int clave) {
        String sql = "DELETE FROM turnos WHERE clave = ?";

        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, clave);
            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            System.err.println("Error al eliminar cliente: " + e.getMessage());
            return false;
        }
    }

    // Helper para obtener la clave usando el getter
    private static int getClave(Cliente c) {
        return c.getClave();
    }

    /**
     * Obtiene estadísticas generales de un mes/año: total turnos, ingreso total,
     * promedio diario.
     */
    public static java.util.Map<String, Object> getEstadisticasMensuales(int mes, int anio) {
        java.util.Map<String, Object> stats = new java.util.HashMap<>();
        String sql = "SELECT COUNT(*) AS total_turnos, COALESCE(SUM(monto),0) AS ingreso_total, "
                + "COALESCE(AVG(monto),0) AS promedio_monto, COUNT(DISTINCT dia) AS dias_activos "
                + "FROM turnos WHERE mes = ? AND anio = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, mes);
            pstmt.setInt(2, anio);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                int totalTurnos = rs.getInt("total_turnos");
                int ingresoTotal = rs.getInt("ingreso_total");
                int diasActivos = rs.getInt("dias_activos");
                double promedioDiario = diasActivos > 0 ? (double) ingresoTotal / diasActivos : 0;
                stats.put("total_turnos", totalTurnos);
                stats.put("ingreso_total", ingresoTotal);
                stats.put("promedio_diario", (int) promedioDiario);
            }
        } catch (SQLException e) {
            System.err.println("Error en getEstadisticasMensuales: " + e.getMessage());
        }
        return stats;
    }

    /**
     * Obtiene los clientes más frecuentes de un mes/año.
     */
    public static java.util.List<Object[]> getClientesFrecuentes(int mes, int anio, int limite) {
        java.util.List<Object[]> lista = new java.util.ArrayList<>();
        String sql = "SELECT nombre_cliente, COUNT(*) AS visitas, SUM(monto) AS monto_total "
                + "FROM turnos WHERE mes = ? AND anio = ? "
                + "GROUP BY nombre_cliente ORDER BY visitas DESC LIMIT ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, mes);
            pstmt.setInt(2, anio);
            pstmt.setInt(3, limite);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                lista.add(new Object[] {
                        rs.getString("nombre_cliente"),
                        rs.getInt("visitas"),
                        rs.getInt("monto_total")
                });
            }
        } catch (SQLException e) {
            System.err.println("Error en getClientesFrecuentes: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Obtiene el ingreso por día de un mes/año (para gráfico de barras).
     */
    public static java.util.Map<Integer, Integer> getIngresosPorDia(int mes, int anio) {
        java.util.Map<Integer, Integer> mapa = new java.util.LinkedHashMap<>();
        String sql = "SELECT dia, SUM(monto) AS ingreso FROM turnos WHERE mes = ? AND anio = ? GROUP BY dia ORDER BY dia";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, mes);
            pstmt.setInt(2, anio);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                mapa.put(rs.getInt("dia"), rs.getInt("ingreso"));
            }
        } catch (SQLException e) {
            System.err.println("Error en getIngresosPorDia: " + e.getMessage());
        }
        return mapa;
    }

    /**
     * Estadísticas agrupadas por instructor para un mes/año.
     */
    public static java.util.List<Object[]> getEstadisticasPorInstructor(int mes, int anio) {
        java.util.List<Object[]> lista = new java.util.ArrayList<>();
        String sql = "SELECT instructor, COUNT(*) AS turnos, SUM(monto) AS ingreso_total "
                + "FROM turnos WHERE mes = ? AND anio = ? "
                + "GROUP BY instructor ORDER BY ingreso_total DESC";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, mes);
            pstmt.setInt(2, anio);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                lista.add(new Object[] {
                        rs.getString("instructor"),
                        rs.getInt("turnos"),
                        rs.getInt("ingreso_total")
                });
            }
        } catch (SQLException e) {
            System.err.println("Error en getEstadisticasPorInstructor: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Asegura que exista una cuenta con rol ADMIN en la base de datos con
     * contraseña hasheada. Migra automáticamente el dni 'ADMIN' → 'YGUANA' si existe.
     */
    private static void asegurarCuentaAdmin(Connection conn) {
        // Migrar cuenta anterior 'ADMIN' → 'YGUANA' si aún existe el dni viejo
        try (Statement sm = conn.createStatement()) {
            int rows = sm.executeUpdate(
                "UPDATE cuentas SET dni = 'YGUANA', apellido = 'Yguana Boxing Club'" +
                " WHERE dni = 'ADMIN' AND LOWER(tipo) = 'admin'");
            if (rows > 0) {
                System.out.println("Cuenta ADMIN migrada a 'YGUANA' correctamente.");
            }
        } catch (SQLException e) {
            System.err.println("Nota al migrar cuenta admin: " + e.getMessage());
        }

        String sqlCheck = "SELECT 1 FROM cuentas WHERE LOWER(tipo) = 'admin' OR dni = 'YGUANA'";
        try (Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sqlCheck)) {
            if (!rs.next()) {
                String sqlInsert = "INSERT INTO cuentas (dni, nombre, apellido, contrasena, tipo, es_estudiante) "
                        + "VALUES ('YGUANA', 'Administrador', 'Yguana Boxing Club', ?, 'ADMIN', 0)";
                try (PreparedStatement pstmt = conn.prepareStatement(sqlInsert)) {
                    pstmt.setString(1, PasswordHasher.hash("2026"));
                    pstmt.executeUpdate();
                    System.out.println("Cuenta YGUANA inicializada con hash PBKDF2.");
                }
            }
        } catch (SQLException e) {
            System.err.println("Nota al verificar/inicializar cuenta admin: " + e.getMessage());
        }
    }

    /**
     * Guarda una nueva cuenta de usuario en la base de datos con contraseña cifrada
     * con PBKDF2.
     * 
     * @param esEstudiante true si el usuario es estudiante, false si no.
     */
    public static boolean guardarCuenta(String dni, String nombre, String apellido,
            String contrasena, String tipo, boolean esEstudiante) {
        String sql = "INSERT INTO cuentas(dni, nombre, apellido, contrasena, tipo, es_estudiante, fecha_creacion) VALUES(?,?,?,?,?,?,?)";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            pstmt.setString(2, nombre);
            pstmt.setString(3, apellido);
            // Hashear contraseña con PBKDF2 + Salt aleatorio
            pstmt.setString(4, PasswordHasher.hash(contrasena));
            pstmt.setString(5, tipo);
            pstmt.setInt(6, esEstudiante ? 1 : 0);
            // Guardar la fecha de creación de la cuenta (para filtrado en el padrón)
            pstmt.setString(7, java.time.LocalDate.now().toString());
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al guardar cuenta: " + e.getMessage());
            return false;
        }
    }

    /**
     * Verifica las credenciales de ingreso mediante PBKDF2 y retorna el tipo de
     * cuenta.
     * Si la cuenta tenía contraseña en texto plano, la migra automáticamente a
     * hash.
     * Retorna null si no existe o la contraseña no coincide.
     */
    public static String verificarLogin(String dni, String contrasena) {
        String sql = "SELECT contrasena, tipo FROM cuentas WHERE dni = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String hashGuardado = rs.getString("contrasena");
                    String tipo = rs.getString("tipo");

                    if (PasswordHasher.verificar(contrasena, hashGuardado)) {
                        // Migración progresiva transparente si era texto plano
                        if (PasswordHasher.necesitaMigracion(hashGuardado)) {
                            actualizarHashContrasena(dni, PasswordHasher.hash(contrasena));
                        }
                        return tipo;
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al verificar login: " + e.getMessage());
        }
        return null;
    }

    /**
     * Actualiza el hash de la contraseña de un usuario (para migración de seguridad
     * o cambio de clave).
     */
    public static boolean actualizarHashContrasena(String dni, String nuevoHash) {
        String sql = "UPDATE cuentas SET contrasena = ? WHERE dni = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, nuevoHash);
            pstmt.setString(2, dni);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error al actualizar hash de contraseña: " + e.getMessage());
            return false;
        }
    }

    /**
     * Verifica si un DNI existe en la base de datos (sin importar la contraseña).
     * Útil para dar feedback diferenciado en el login.
     */
    public static boolean existeDni(String dni) {
        String sql = "SELECT 1 FROM cuentas WHERE dni = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("Error al verificar DNI: " + e.getMessage());
        }
        return false;
    }

    /**
     * Verifica si un socio tiene la cuota al día.
     * La cuota es válida si fue abonada y no ha superado el mes de vigencia.
     * 
     * @param dni DNI del socio
     * @return true si la cuota está vigente, false si no pagó o venció
     */
    public static boolean tieneCuotaAlDia(String dni) {
        java.time.LocalDate vencimiento = obtenerFechaVencimientoCuota(dni);
        if (vencimiento == null) {
            return false;
        }
        java.time.LocalDate hoy = java.time.LocalDate.now();
        return !hoy.isAfter(vencimiento);
    }

    /**
     * Obtiene la fecha exacta de vencimiento de la cuota del socio (1 mes desde la
     * fecha de pago).
     * 
     * @param dni DNI del socio
     * @return LocalDate de vencimiento, o null si nunca pagó
     */
    public static java.time.LocalDate obtenerFechaVencimientoCuota(String dni) {
        String sql = "SELECT fecha_pago_cuota FROM cuentas WHERE dni = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String fechaStr = rs.getString("fecha_pago_cuota");
                    if (fechaStr != null && !fechaStr.trim().isEmpty()) {
                        java.time.LocalDate fechaPago = java.time.LocalDate.parse(fechaStr.trim());
                        return fechaPago.plusMonths(1);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error al obtener fecha de vencimiento: " + e.getMessage());
        }
        return null;
    }

    /**
     * Obtiene la fecha de vencimiento de la cuota formateada como dd/MM/yyyy.
     * 
     * @param dni DNI del socio
     * @return String formateado (ej. 07/10/2026), o null si no registra pago
     */
    public static String obtenerFechaVencimientoCuotaFormateada(String dni) {
        java.time.LocalDate vencimiento = obtenerFechaVencimientoCuota(dni);
        if (vencimiento != null) {
            return vencimiento.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        }
        return null;
    }

    /**
     * Verifica si una cuenta corresponde a un estudiante (es_estudiante = 1).
     */
    public static boolean esEstudiante(String dni) {
        String sql = "SELECT es_estudiante FROM cuentas WHERE dni = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("es_estudiante") == 1;
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al verificar si es estudiante: " + e.getMessage());
        }
        return false;
    }

    /**
     * Registra la fecha de pago de cuota para el socio con el DNI indicado.
     * Limita a 1 pago por mes: si ya es socio y tiene la cuota activa, no permite
     * pagar de nuevo.
     * Al abonar, la vigencia corre por 1 mes a partir de hoy.
     * 
     * @param dni DNI del socio que abona
     * @return true si se actualizó correctamente, false si ya está activa o falló
     */
    public static boolean registrarPagoCuota(String dni) {
        String tipo = obtenerTipoCuenta(dni);
        // Si ya es socio y tiene la cuota vigente, no permitir pagar de nuevo
        if ("Socio".equalsIgnoreCase(tipo) && tieneCuotaAlDia(dni)) {
            ultimoError = "La cuota ya se encuentra activa para este período.";
            return false;
        }

        String sqlUpdate = "UPDATE cuentas SET fecha_pago_cuota = ? WHERE dni = ?";
        java.time.LocalDate hoy = java.time.LocalDate.now();
        try (Connection conn = getConnection();
                PreparedStatement pstmtUpdate = conn.prepareStatement(sqlUpdate)) {
            pstmtUpdate.setString(1, hoy.toString());
            pstmtUpdate.setString(2, dni);
            int rows = pstmtUpdate.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al registrar pago de cuota: " + e.getMessage());
        }
        return false;
    }

    /**
     * Cambia el tipo de una cuenta de "Cliente" a "Socio".
     * 
     * @param dni DNI de la cuenta
     * @return true si se actualizó correctamente
     */
    public static boolean convertirClienteASocio(String dni) {
        String sql = "UPDATE cuentas SET tipo = 'Socio' WHERE dni = ? AND tipo = 'Cliente'";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            int rows = pstmt.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al convertir cliente a socio: " + e.getMessage());
        }
        return false;
    }

    /**
     * Obtiene el tipo de cuenta de un usuario a partir de su DNI.
     * 
     * @param dni DNI del usuario
     * @return El tipo de cuenta (Socio, Cliente, etc.) o null si no se encuentra
     */
    public static String obtenerTipoCuenta(String dni) {
        String sql = "SELECT tipo FROM cuentas WHERE dni = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("tipo");
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener tipo de cuenta: " + e.getMessage());
        }
        return null;
    }

    /**
     * Retorna todos los registros de la tabla turnos como lista de arreglos de
     * objetos.
     * Cada elemento es: [id, fecha (dd/mm/aaaa), horario (String), espacio,
     * metodoPago, titular]
     * Campos mapeados: id→id, dia/mes/anio→fecha, horario→horario numérico→String,
     * instructor→espacio, celular→metodoPago, nombre_cliente→titular.
     */
    public static java.util.List<Object[]> getAllTurnos() {
        java.util.List<Object[]> lista = new java.util.ArrayList<>();
        String sql = "SELECT id, dia, mes, anio, horario, instructor, celular, nombre_cliente FROM turnos ORDER BY anio DESC, mes DESC, dia DESC, id DESC";
        try (Connection conn = getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                int id = rs.getInt("id");
                int dia = rs.getInt("dia");
                int mes = rs.getInt("mes");
                int anio = rs.getInt("anio");
                int hor = rs.getInt("horario");
                String espacio = rs.getString("instructor");
                String metodoPago = rs.getString("celular");
                String titular = rs.getString("nombre_cliente");

                String fecha = String.format("%02d/%02d/%04d", dia, mes, anio);
                String horStr = convertirHorario(hor);

                lista.add(new Object[] { id, fecha, horStr, espacio, metodoPago, titular });
            }
        } catch (SQLException e) {
            System.err.println("Error en getAllTurnos: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Retorna todas las cuentas del tipo indicado (Cliente o Socio).
     * Cada elemento es: [dni, nombre, apellido, esEstudiante (String),
     * pagoActivo (String), fechaPago (String)] (las contraseñas no se exponen).
     */
    public static java.util.List<Object[]> getAllCuentasPorTipo(String tipo) {
        java.util.List<Object[]> lista = new java.util.ArrayList<>();
        String sql = "SELECT dni, nombre, apellido, es_estudiante, fecha_pago_cuota, fecha_creacion FROM cuentas WHERE tipo = ? ORDER BY fecha_creacion DESC, dni ASC";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, tipo);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String dni = rs.getString("dni");
                    String nombre = rs.getString("nombre");
                    String apellido = rs.getString("apellido");
                    int esEstudiante = rs.getInt("es_estudiante");
                    String fechaPago = rs.getString("fecha_pago_cuota");
                    String fechaCreacion = rs.getString("fecha_creacion");

                    String estudianteStr = (esEstudiante == 1) ? "Sí" : "No";
                    String fechaPagoStr = (fechaPago == null || fechaPago.trim().isEmpty()) ? "Sin registrar"
                            : fechaPago;

                    String pagoActivoStr = "No";
                    if (fechaPago != null && !fechaPago.trim().isEmpty()) {
                        try {
                            java.time.LocalDate fechaPagoLoc = java.time.LocalDate.parse(fechaPago);
                            java.time.LocalDate hoy = java.time.LocalDate.now();
                            long diasTranscurridos = java.time.temporal.ChronoUnit.DAYS.between(fechaPagoLoc, hoy);
                            if (diasTranscurridos <= 30 && diasTranscurridos >= 0) {
                                pagoActivoStr = "Sí";
                            }
                        } catch (Exception ex) {
                            System.err.println("Error parsing fecha_pago_cuota: " + ex.getMessage());
                        }
                    }

                    // Índice 6 = fecha_creacion (usada para el filtro del padrón)
                    String fechaCreacionStr = (fechaCreacion == null || fechaCreacion.trim().isEmpty())
                            ? java.time.LocalDate.now().toString()
                            : fechaCreacion;

                    lista.add(new Object[] { dni, nombre, apellido, estudianteStr, pagoActivoStr,
                            fechaPagoStr, fechaCreacionStr });
                }
            }
        } catch (SQLException e) {
            System.err.println("Error en getAllCuentasPorTipo: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Retorna los turnos (alquileres) de un socio específico, filtrados por su DNI.
     * El DNI se almacena en el campo nombre_cliente al momento del alquiler.
     * Cada elemento es: [id, fecha (dd/mm/aaaa), horario (String), espacio,
     * metodoPago, titular]
     */
    public static java.util.List<Object[]> getTurnosPorDni(String dni) {
        java.util.List<Object[]> lista = new java.util.ArrayList<>();
        String sql = "SELECT id, dia, mes, anio, horario, instructor, celular, nombre_cliente FROM turnos "
                + "WHERE nombre_cliente = ? ORDER BY anio DESC, mes DESC, dia DESC, id DESC";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    int dia = rs.getInt("dia");
                    int mes = rs.getInt("mes");
                    int anio = rs.getInt("anio");
                    int hor = rs.getInt("horario");
                    String espacio = rs.getString("instructor");
                    String metodoPago = rs.getString("celular");
                    String titular = rs.getString("nombre_cliente");

                    String fecha = String.format("%02d/%02d/%04d", dia, mes, anio);
                    String horStr = convertirHorario(hor);

                    lista.add(new Object[] { id, fecha, horStr, espacio, metodoPago, titular });
                }
            }
        } catch (SQLException e) {
            System.err.println("Error en getTurnosPorDni: " + e.getMessage());
        }
        return lista;
    }

    /** Convierte el índice de horario entero al rango textual correspondiente. */
    public static String convertirHorario(int h) {
        if (h >= 100) {
            int ini = h / 100;
            int fin = h % 100;
            return String.format("%02d:00 - %02d:00", ini, fin);
        }
        switch (h) {
            case 1:
                return "08:00 - 10:00";
            case 2:
                return "10:00 - 12:00";
            case 3:
                return "12:00 - 14:00";
            case 4:
                return "14:00 - 16:00";
            case 5:
                return "16:00 - 18:00";
            case 6:
                return "18:00 - 20:00";
            case 7:
                return "20:00 - 22:00";
            default:
                return h + ":00 hs";
        }
    }

    /**
     * Retorna [horarioStr, fechaStr, espacioStr] de un turno dado por su clave única.
     * Si no se encuentra, retorna null.
     */
    public static String[] obtenerHorarioYFechaTurno(int claveTurno) {
        String sql = "SELECT horario, dia, mes, anio, instructor FROM turnos WHERE clave = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, claveTurno);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int h = rs.getInt("horario");
                    int d = rs.getInt("dia");
                    int m = rs.getInt("mes");
                    int a = rs.getInt("anio");
                    String inst = rs.getString("instructor");
                    return new String[] {
                        convertirHorario(h),
                        String.format("%02d/%02d/%04d", d, m, a),
                        inst
                    };
                }
            }
        } catch (SQLException ignored) {
        }
        return null;
    }

    /**
     * Retorna los turnos ACTIVOS (fecha >= hoy) de un usuario filtrado por su DNI.
     * Cada elemento es: [id, fecha (dd/mm/aaaa), horario (String), espacio,
     * metodoPago, titular]
     */
    public static java.util.List<Object[]> getTurnosActivosPorDni(String dni) {
        java.util.List<Object[]> lista = new java.util.ArrayList<>();
        java.time.LocalDate hoy = java.time.LocalDate.now();
        String sql = "SELECT id, dia, mes, anio, horario, instructor, celular, nombre_cliente FROM turnos "
                + "WHERE nombre_cliente = ? AND ("
                + "  anio > ? OR "
                + "  (anio = ? AND mes > ?) OR "
                + "  (anio = ? AND mes = ? AND dia >= ?)"
                + ") ORDER BY anio ASC, mes ASC, dia ASC, id ASC";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            pstmt.setInt(2, hoy.getYear());
            pstmt.setInt(3, hoy.getYear());
            pstmt.setInt(4, hoy.getMonthValue());
            pstmt.setInt(5, hoy.getYear());
            pstmt.setInt(6, hoy.getMonthValue());
            pstmt.setInt(7, hoy.getDayOfMonth());
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    int dia = rs.getInt("dia");
                    int mes = rs.getInt("mes");
                    int anio = rs.getInt("anio");
                    int hor = rs.getInt("horario");
                    String espacio = rs.getString("instructor");
                    String metodoPago = rs.getString("celular");
                    String titular = rs.getString("nombre_cliente");

                    String fecha = String.format("%02d/%02d/%04d", dia, mes, anio);
                    String horStr = convertirHorario(hor);

                    lista.add(new Object[] { id, fecha, horStr, espacio, metodoPago, titular });
                }
            }
        } catch (SQLException e) {
            System.err.println("Error en getTurnosActivosPorDni: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Retorna todas las acciones realizadas por un cliente/socio:
     * Alquileres de espacios, pagos/solicitudes de carnet y solicitudes de reembolso.
     * Cada registro es:
     * [id, fecha, tipoAccion, detalle, monto, metodoPago, estado, claveTurno]
     */
    public static java.util.List<Object[]> getAccionesPorCliente(String dni) {
        java.util.List<Object[]> lista = new java.util.ArrayList<>();
        if (dni == null || dni.isBlank()) return lista;

        java.util.Set<Integer> clavesTurnosEnPagos = new java.util.HashSet<>();

        // 1. Pagos y solicitudes registradas en la tabla 'pagos'
        String sqlPagos = "SELECT id, fecha, concepto, detalle, monto, metodo_pago, estado, id_referencia "
                + "FROM pagos WHERE dni = ? ORDER BY id DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlPagos)) {
            ps.setString(1, dni.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    String fecha = rs.getString("fecha");
                    String concepto = rs.getString("concepto");
                    String detalle = rs.getString("detalle");
                    int monto = rs.getInt("monto");
                    String metodo = rs.getString("metodo_pago");
                    String estado = rs.getString("estado");
                    int idRef = rs.getInt("id_referencia");
                    Integer claveRef = null;
                    if (!rs.wasNull()) {
                        claveRef = idRef;
                        clavesTurnosEnPagos.add(idRef);

                        // Si el detalle contiene una fecha en vez de horario o le falta el horario
                        if (concepto != null && concepto.equalsIgnoreCase("Alquiler de Espacio")) {
                            if (detalle == null || !detalle.contains(":") || detalle.matches(".*\\(\\s*\\d{1,2}/\\d{1,2}/\\d{2,4}\\s*\\).*")) {
                                String[] info = obtenerHorarioYFechaTurno(idRef);
                                if (info != null) {
                                    detalle = (info[2] != null ? info[2] : "Alquiler") + " (" + info[0] + ") - " + info[1];
                                }
                            }
                        }
                    }
                    lista.add(new Object[] {
                        id, fecha, concepto, detalle, monto, metodo, estado, claveRef
                    });
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener pagos de cliente: " + e.getMessage());
        }

        // 2. Turnos de alquiler que no estén en la tabla 'pagos' (ej: reembolsos aplicados)
        String sqlTurnos = "SELECT id, dia, mes, anio, horario, instructor, celular, monto, clave, estado "
                + "FROM turnos WHERE nombre_cliente = ? ORDER BY id DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlTurnos)) {
            ps.setString(1, dni.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int clave = rs.getInt("clave");
                    if (clavesTurnosEnPagos.contains(clave)) {
                        continue;
                    }
                    int id = rs.getInt("id");
                    int dia = rs.getInt("dia");
                    int mes = rs.getInt("mes");
                    int anio = rs.getInt("anio");
                    int hor = rs.getInt("horario");
                    String espacio = rs.getString("instructor");
                    String metodo = rs.getString("celular");
                    int monto = rs.getInt("monto");
                    String estado = rs.getString("estado");

                    String fechaTurno = String.format("%02d/%02d/%04d", dia, mes, anio);
                    String horStr = convertirHorario(hor);
                    String detalle = espacio + " (" + horStr + ") - " + fechaTurno;

                    lista.add(new Object[] {
                        id, fechaTurno, "Alquiler de Espacio", detalle, monto, metodo,
                        (estado != null ? estado : "Aprobado"), clave
                    });
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener turnos de cliente: " + e.getMessage());
        }

        // 3. Solicitudes de reembolso
        String sqlReembolsos = "SELECT id, fecha_solicitud, espacio, horario, fecha_alquiler, metodo_pago, estado "
                + "FROM reembolsos WHERE dni = ? ORDER BY id DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlReembolsos)) {
            ps.setString(1, dni.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    String fechaSol = rs.getString("fecha_solicitud");
                    String espacio = rs.getString("espacio");
                    String horario = rs.getString("horario");
                    String fechaAlq = rs.getString("fecha_alquiler");
                    String metodo = rs.getString("metodo_pago");
                    String estado = rs.getString("estado");

                    String detalle = espacio + " (" + horario + ") - Alquiler: " + fechaAlq;

                    lista.add(new Object[] {
                        id, fechaSol, "Solicitud de Reembolso", detalle, 0, metodo,
                        (estado != null ? estado : "Pendiente"), null
                    });
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener reembolsos de cliente: " + e.getMessage());
        }

        return lista;
    }

    /**
     * Elimina un turno de la BD por su ID (no por clave hash).
     * Usado al cancelar un alquiler para solicitar reembolso.
     * 
     * @param id ID autoincremental del turno
     * @return true si se eliminó correctamente
     */
    public static boolean cancelarTurno(int id) {
        String sql = "DELETE FROM turnos WHERE id = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            int rows = pstmt.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            System.err.println("Error al cancelar turno: " + e.getMessage());
        }
        return false;
    }

    /**
     * Verifica si un usuario tiene un reembolso pendiente para aplicar en el
     * próximo alquiler.
     * 
     * @param dni DNI del usuario
     * @return true si tiene_rembolso = 1
     */
    public static boolean tieneRembolsoPendiente(String dni) {
        String sql = "SELECT tiene_rembolso FROM cuentas WHERE dni = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("tiene_rembolso") == 1;
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al verificar reembolso pendiente: " + e.getMessage());
        }
        return false;
    }

    /**
     * Otorga un reembolso al usuario (setea tiene_rembolso = 1).
     * Se llama al confirmar la cancelación de un turno.
     * 
     * @param dni DNI del usuario
     * @return true si se actualizó correctamente
     */
    public static boolean otorgarRembolso(String dni) {
        String sql = "UPDATE cuentas SET tiene_rembolso = 1 WHERE dni = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            int rows = pstmt.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            System.err.println("Error al otorgar reembolso: " + e.getMessage());
        }
        return false;
    }

    /**
     * Consume el reembolso pendiente del usuario (setea tiene_rembolso = 0).
     * Se llama al iniciar un nuevo alquiler cuando el usuario tiene reembolso
     * activo.
     * 
     * @param dni DNI del usuario
     * @return true si se actualizó correctamente
     */
    public static boolean consumirRembolso(String dni) {
        String sql = "UPDATE cuentas SET tiene_rembolso = 0 WHERE dni = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                // Marcar el reembolso como APLICADO en la tabla reembolsos
                String sqlRe = "UPDATE reembolsos SET estado = 'APLICADO' WHERE id = "
                        + "(SELECT id FROM (SELECT id FROM reembolsos WHERE dni = ? AND estado = 'PENDIENTE' ORDER BY id DESC LIMIT 1) AS sub)";
                try (PreparedStatement pstmtRe = conn.prepareStatement(sqlRe)) {
                    pstmtRe.setString(1, dni);
                    pstmtRe.executeUpdate();
                } catch (SQLException ignored) {
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Error al consumir reembolso: " + e.getMessage());
        }
        return false;
    }

    /**
     * Registra una solicitud de reembolso en la tabla reembolsos.
     */
    public static boolean registrarReembolso(String dni, String nombreCliente, String espacio, String horario,
            String fechaAlquiler, String metodoPago, String fechaSolicitud, String estado) {
        String sql = "INSERT INTO reembolsos (dni, nombre_cliente, espacio, horario, fecha_alquiler, metodo_pago, fecha_solicitud, estado) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            pstmt.setString(2, nombreCliente != null ? nombreCliente : "");
            pstmt.setString(3, espacio);
            pstmt.setString(4, horario);
            pstmt.setString(5, fechaAlquiler);
            pstmt.setString(6, metodoPago);
            pstmt.setString(7, fechaSolicitud);
            pstmt.setString(8, estado);
            int rows = pstmt.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            System.err.println("Error al registrar reembolso: " + e.getMessage());
        }
        return false;
    }

    /**
     * Retorna el historial completo de reembolsos para la vista del Administrador.
     * Cada elemento es: [id, dni, titular, espacio, horario, fechaAlquiler,
     * metodoPago, fechaSolicitud, estado]
     */
    public static java.util.List<Object[]> getHistorialReembolsos() {
        java.util.List<Object[]> lista = new java.util.ArrayList<>();
        String sql = "SELECT r.id, r.dni, r.nombre_cliente, c.nombre, c.apellido, r.espacio, r.horario, r.fecha_alquiler, r.metodo_pago, r.fecha_solicitud, r.estado "
                + "FROM reembolsos r LEFT JOIN cuentas c ON r.dni = c.dni "
                + "ORDER BY r.id DESC";
        try (Connection conn = getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                int id = rs.getInt("id");
                String dni = rs.getString("dni");
                String nom = rs.getString("nombre");
                String ape = rs.getString("apellido");
                String nomCliente = rs.getString("nombre_cliente");
                String titular;
                if (nom != null && !nom.trim().isEmpty()) {
                    titular = nom + " " + (ape != null ? ape : "");
                } else if (nomCliente != null && !nomCliente.trim().isEmpty() && !nomCliente.equals(dni)) {
                    titular = nomCliente;
                } else {
                    titular = "Socio DNI " + dni;
                }
                String espacio = rs.getString("espacio");
                String horario = rs.getString("horario");
                String fechaAlq = rs.getString("fecha_alquiler");
                String metodoPago = rs.getString("metodo_pago");
                String fechaSol = rs.getString("fecha_solicitud");
                String estado = rs.getString("estado");

                lista.add(new Object[] { "#" + id, dni, titular, espacio, horario, fechaAlq, metodoPago, fechaSol,
                        estado });
            }
        } catch (SQLException e) {
            System.err.println("Error en getHistorialReembolsos: " + e.getMessage());
        }

        // Fallback: si la tabla reembolsos está vacía, mostrar cuentas que tengan
        // tiene_rembolso = 1
        if (lista.isEmpty()) {
            String sqlCuentas = "SELECT c.dni, c.nombre, c.apellido FROM cuentas c WHERE c.tiene_rembolso = 1";
            try (Connection conn = getConnection();
                    Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery(sqlCuentas)) {
                int count = 1;
                while (rs.next()) {
                    String dni = rs.getString("dni");
                    String titular = rs.getString("nombre") + " " + rs.getString("apellido");
                    java.time.LocalDate hoy = java.time.LocalDate.now();
                    String fechaToday = String.format("%02d/%02d/%04d", hoy.getDayOfMonth(), hoy.getMonthValue(),
                            hoy.getYear());
                    lista.add(new Object[] { "#" + count++, dni, titular, "Reserva General", "08:00 - 22:00",
                            fechaToday, "Reembolso directo", fechaToday, "PENDIENTE" });
                }
            } catch (SQLException e) {
                System.err.println("Error al obtener reembolsos pendientes desde cuentas: " + e.getMessage());
            }
        }

        return lista;
    }

    /**
     * Obtiene el nombre completo de una cuenta a partir de su DNI.
     */
    public static String obtenerNombreCompletoCliente(String dni) {
        String sql = "SELECT nombre, apellido FROM cuentas WHERE dni = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dni);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("nombre") + " " + rs.getString("apellido");
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener nombre de cliente: " + e.getMessage());
        }
        return dni;
    }

    /**
     * Retorna todos los socios y clientes que tienen registro de pago de cuota.
     * Cada elemento es: [dni, nombre, apellido, tipo, esEstudiante (String),
     * fechaPago (yyyy-MM-dd), pagoActivo (String "Sí"/"No"), diasRestantes (String)]
     * Ordenados por fecha de pago descendente.
     */
    public static java.util.List<Object[]> getAllPagosCuotas() {
        java.util.List<Object[]> lista = new java.util.ArrayList<>();
        String sql = "SELECT dni, nombre, apellido, tipo, es_estudiante, fecha_pago_cuota"
                + " FROM cuentas"
                + " WHERE fecha_pago_cuota IS NOT NULL AND fecha_pago_cuota <> ''"
                + " ORDER BY fecha_pago_cuota DESC, apellido ASC";
        try (Connection conn = getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String dni        = rs.getString("dni");
                String nombre     = rs.getString("nombre");
                String apellido   = rs.getString("apellido");
                String tipo       = rs.getString("tipo");
                int    estudianteI = rs.getInt("es_estudiante");
                String fechaPago  = rs.getString("fecha_pago_cuota");

                if (nombre  == null || nombre.isBlank())  nombre  = "Desconocido";
                if (apellido == null || apellido.isBlank()) apellido = "—";
                if (tipo == null || tipo.isBlank()) tipo = "Socio";

                String estudianteStr = (estudianteI == 1) ? "Sí" : "No";
                String pagoActivoStr = "No";
                String diasRestantesStr = "—";

                if (fechaPago != null && !fechaPago.trim().isEmpty()) {
                    try {
                        java.time.LocalDate fechaPagoLoc = java.time.LocalDate.parse(fechaPago.trim());
                        java.time.LocalDate vencimiento  = fechaPagoLoc.plusMonths(1);
                        java.time.LocalDate hoy          = java.time.LocalDate.now();
                        long diasRestantes = java.time.temporal.ChronoUnit.DAYS.between(hoy, vencimiento);
                        if (diasRestantes >= 0) {
                            pagoActivoStr    = "Sí";
                            diasRestantesStr = diasRestantes + " días";
                        } else {
                            diasRestantesStr = "Vencida";
                        }
                    } catch (Exception ex) {
                        System.err.println("Error parsing fecha_pago_cuota en getAllPagosCuotas: " + ex.getMessage());
                    }
                }

                lista.add(new Object[] {
                    dni, nombre, apellido, tipo, estudianteStr, fechaPago, pagoActivoStr, diasRestantesStr
                });
            }
        } catch (SQLException e) {
            System.err.println("Error en getAllPagosCuotas: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Registra un pago en la tabla 'pagos' con estado 'Pendiente'.
     * Aplica para Efectivo y Transferencia bancaria (Renovación de Carnet / Cuota y Alquiler de Espacios).
     */
    /**
     * Registra un pago en estado 'Pendiente' con comprobante adjunto opcional (para transferencias).
     */
    public static boolean registrarPagoPendiente(String dni, String concepto, String detalle, int monto,
            String metodoPago, Integer idReferencia, byte[] comprobanteImg, String comprobanteNombre) {
        String nombre = "Usuario";
        String apellido = "—";
        String tipo = "Cliente";

        String sqlUser = "SELECT nombre, apellido, tipo FROM cuentas WHERE dni = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlUser)) {
            ps.setString(1, dni);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String n = rs.getString("nombre");
                    String a = rs.getString("apellido");
                    String t = rs.getString("tipo");
                    if (n != null && !n.isBlank()) nombre = n.trim();
                    if (a != null && !a.isBlank()) apellido = a.trim();
                    if (t != null && !t.isBlank()) tipo = t.trim();
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al consultar cuenta para registrar pago: " + e.getMessage());
        }

        String fecha = java.time.LocalDateTime.now().format(
                java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));

        String metodoFinal = (metodoPago != null && !metodoPago.isBlank()) ? metodoPago : "Efectivo";

        String sql = "INSERT INTO pagos (dni, nombre, apellido, tipo_usuario, concepto, detalle, monto, "
                + "metodo_pago, fecha, estado, id_referencia, comprobante_img, comprobante_nombre) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'Pendiente', ?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dni);
            ps.setString(2, nombre);
            ps.setString(3, apellido);
            ps.setString(4, tipo);
            ps.setString(5, concepto);
            ps.setString(6, detalle);
            ps.setInt(7, monto);
            ps.setString(8, metodoFinal);
            ps.setString(9, fecha);
            if (idReferencia != null) {
                ps.setInt(10, idReferencia);
            } else {
                ps.setNull(10, java.sql.Types.INTEGER);
            }
            if (comprobanteImg != null && comprobanteImg.length > 0) {
                ps.setBytes(11, comprobanteImg);
                ps.setString(12, (comprobanteNombre != null) ? comprobanteNombre : "comprobante.jpg");
            } else {
                ps.setNull(11, java.sql.Types.BLOB);
                ps.setNull(12, java.sql.Types.VARCHAR);
            }
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al registrar pago pendiente: " + e.getMessage());
            return false;
        }
    }

    public static boolean registrarPagoPendiente(String dni, String concepto, String detalle, int monto, String metodoPago, Integer idReferencia) {
        return registrarPagoPendiente(dni, concepto, detalle, monto, metodoPago, idReferencia, null, null);
    }

    public static boolean registrarPagoEfectivo(String dni, String concepto, String detalle, int monto, Integer idReferencia) {
        return registrarPagoPendiente(dni, concepto, detalle, monto, "Efectivo", idReferencia, null, null);
    }

    /**
     * Obtiene los bytes de la imagen del comprobante de transferencia por ID de pago.
     */
    public static byte[] obtenerComprobantePago(int idPago) {
        String sql = "SELECT comprobante_img FROM pagos WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPago);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBytes("comprobante_img");
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener comprobante de pago: " + e.getMessage());
        }
        return null;
    }

    /**
     * Retorna el nombre de archivo del comprobante subido por ID de pago.
     */
    public static String obtenerNombreComprobante(int idPago) {
        String sql = "SELECT comprobante_nombre FROM pagos WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPago);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("comprobante_nombre");
                }
            }
        } catch (SQLException ignored) {}
        return null;
    }

    /**
     * Verifica si un pago tiene una imagen de comprobante adjunta.
     */
    public static boolean tieneComprobantePago(int idPago) {
        String sql = "SELECT (comprobante_img IS NOT NULL) FROM pagos WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPago);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBoolean(1);
                }
            }
        } catch (SQLException ignored) {}
        return false;
    }

    /**
     * Verifica si un usuario ya tiene una solicitud de pago de carnet/cuota en efectivo pendiente.
     */
    public static boolean tienePagoCuotaEfectivoPendiente(String dni) {
        String sql = "SELECT COUNT(*) FROM pagos WHERE dni = ? AND concepto LIKE '%Carnet%' AND estado = 'Pendiente'";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dni);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            System.err.println("Error en tienePagoCuotaEfectivoPendiente: " + e.getMessage());
        }
        return false;
    }

    /**
     * Retorna todos los pagos en efectivo y transferencia registrados (Pendientes y Aprobados).
     * Cada registro contiene:
     * [0:id, 1:dni, 2:nombre, 3:apellido, 4:tipo_usuario, 5:concepto, 6:detalle, 7:monto,
     *  8:metodo_pago, 9:fecha, 10:estado, 11:id_referencia, 12:tiene_comprobante, 13:comprobante_nombre]
     */
    public static java.util.List<Object[]> getPagosEfectivo() {
        java.util.List<Object[]> lista = new java.util.ArrayList<>();
        String sql = "SELECT id, dni, nombre, apellido, tipo_usuario, concepto, detalle, monto, metodo_pago, "
                + "fecha, estado, id_referencia, (comprobante_img IS NOT NULL) AS tiene_comprobante, comprobante_nombre "
                + "FROM pagos "
                + "ORDER BY (CASE WHEN estado = 'Pendiente' THEN 0 ELSE 1 END), id DESC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                    String concepto = rs.getString("concepto");
                    String detalle = rs.getString("detalle");
                    Object idRefObj = rs.getObject("id_referencia");
                    if (idRefObj instanceof Number && concepto != null && concepto.equalsIgnoreCase("Alquiler de Espacio")) {
                        if (detalle == null || !detalle.contains(":") || detalle.matches(".*\\(\\s*\\d{1,2}/\\d{1,2}/\\d{2,4}\\s*\\).*")) {
                            String[] info = obtenerHorarioYFechaTurno(((Number) idRefObj).intValue());
                            if (info != null) {
                                detalle = (info[2] != null ? info[2] : "Alquiler") + " (" + info[0] + ") - " + info[1];
                            }
                        }
                    }

                    lista.add(new Object[] {
                        rs.getInt("id"),
                        rs.getString("dni"),
                        rs.getString("nombre"),
                        rs.getString("apellido"),
                        rs.getString("tipo_usuario"),
                        concepto,
                        detalle,
                        rs.getInt("monto"),
                        rs.getString("metodo_pago"),
                        rs.getString("fecha"),
                        rs.getString("estado"),
                        idRefObj,
                        rs.getBoolean("tiene_comprobante"),
                        rs.getString("comprobante_nombre")
                    });
            }
        } catch (SQLException e) {
            System.err.println("Error en getPagosEfectivo: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Aprueba un pago en efectivo por parte del Administrador.
     * Cambia el estado a 'Aprobado'.
     * Si el concepto es 'Renovación de Carnet', activa la cuota del usuario y lo convierte en Socio.
     * Si es 'Alquiler de Espacio', marca el turno como 'APROBADO'.
     */
    public static boolean aprobarPagoEfectivo(int idPago) {
        String dni = null;
        String concepto = null;
        String tipoUsuario = null;
        Integer idRef = null;

        String sqlGet = "SELECT dni, concepto, tipo_usuario, id_referencia FROM pagos WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlGet)) {
            ps.setInt(1, idPago);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    dni = rs.getString("dni");
                    concepto = rs.getString("concepto");
                    tipoUsuario = rs.getString("tipo_usuario");
                    int r = rs.getInt("id_referencia");
                    if (!rs.wasNull()) idRef = r;
                }
            }
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al buscar pago a aprobar: " + e.getMessage());
            return false;
        }

        if (dni == null) {
            ultimoError = "No se encontró el registro de pago.";
            return false;
        }

        // 1. Actualizar estado en la tabla pagos a 'Aprobado'
        String sqlUpdate = "UPDATE pagos SET estado = 'Aprobado' WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
            ps.setInt(1, idPago);
            ps.executeUpdate();
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al actualizar estado de pago: " + e.getMessage());
            return false;
        }

        // 2. Si es cuota/carnet, actualizar la vigencia de la cuota en cuentas y pasar a Socio
        if (concepto != null && concepto.toLowerCase().contains("carnet")) {
            // Forzar actualización de fecha de pago cuota a hoy
            String sqlCuota = "UPDATE cuentas SET fecha_pago_cuota = ? WHERE dni = ?";
            try (Connection conn = getConnection();
                 PreparedStatement psCuota = conn.prepareStatement(sqlCuota)) {
                psCuota.setString(1, java.time.LocalDate.now().toString());
                psCuota.setString(2, dni);
                psCuota.executeUpdate();
            } catch (SQLException ex) {
                System.err.println("Error al activar fecha_pago_cuota: " + ex.getMessage());
            }

            if ("Cliente".equalsIgnoreCase(tipoUsuario)) {
                convertirClienteASocio(dni);
            }
        }

        // 3. Si es alquiler y tiene clave de turno, marcar como 'APROBADO' en turnos
        if (idRef != null) {
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE turnos SET estado = 'APROBADO' WHERE clave = ?")) {
                ps.setInt(1, idRef);
                ps.executeUpdate();
            } catch (SQLException ignored) {
            }
        }

        return true;
    }

    // =========================================================================
    // RECHAZO AUTOMÁTICO, BANS Y LÓGICA DE 12 HORAS
    // =========================================================================

    /**
     * Cancela un pago de forma manual por el Administrador (el usuario avisó por vía externa).
     * Cambia el estado a 'Cancelado'.
     * Si es 'Alquiler de Espacio', elimina el registro en 'turnos' para liberar el espacio.
     * Al ser por aviso externo, NO cuenta como rechazo sancionable ni suma para el ban de 1 mes.
     */
    public static boolean cancelarPagoManual(int idPago) {
        return procesarBajaPago(idPago, "Cancelado", false);
    }

    /**
     * Rechaza un pago pendiente por vencimiento del plazo de 12 horas sin abonar.
     * Cambia el estado a 'Rechazado'.
     * Si es 'Alquiler de Espacio', elimina el registro en 'turnos' para liberar el espacio.
     * Sí cuenta como solicitud rechazada por falta de pago (al acumular 2, suspende por 1 mes).
     */
    public static boolean rechazarPagoVencido(int idPago) {
        return procesarBajaPago(idPago, "Rechazado", true);
    }

    public static boolean rechazarPagoEfectivo(int idPago) {
        return cancelarPagoManual(idPago);
    }

    private static boolean procesarBajaPago(int idPago, String nuevoEstado, boolean aplicarSancion) {
        String dni = null;
        String concepto = null;
        Integer idRef = null;

        String sqlGet = "SELECT dni, concepto, id_referencia FROM pagos WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlGet)) {
            ps.setInt(1, idPago);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    dni = rs.getString("dni");
                    concepto = rs.getString("concepto");
                    int r = rs.getInt("id_referencia");
                    if (!rs.wasNull()) idRef = r;
                }
            }
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al buscar pago a dar de baja: " + e.getMessage());
            return false;
        }

        if (dni == null) {
            ultimoError = "No se encontró el registro de pago.";
            return false;
        }

        // 1. Actualizar estado en la tabla pagos ('Cancelado' o 'Rechazado')
        String sqlUpdate = "UPDATE pagos SET estado = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
            ps.setString(1, nuevoEstado);
            ps.setInt(2, idPago);
            ps.executeUpdate();
        } catch (SQLException e) {
            ultimoError = e.getMessage();
            System.err.println("Error al actualizar estado de pago: " + e.getMessage());
            return false;
        }

        // 2. Si es alquiler y tiene turno reservado, liberarlo eliminándolo de 'turnos'
        if (idRef != null && concepto != null && concepto.toLowerCase().contains("alquiler")) {
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM turnos WHERE clave = ?")) {
                ps.setInt(1, idRef);
                ps.executeUpdate();
            } catch (SQLException ignored) {
            }
        }

        // 3. Evaluar si corresponde aplicar ban de alquiler (solo si fue vencimiento no avisado)
        if (aplicarSancion) {
            aplicarBanSiCorresponde(dni);
        }

        return true;
    }

    /**
     * Cuenta cuántos pagos 'Rechazado' (por falta de pago o vencimiento de plazo) tiene un usuario.
     * Si el usuario ya cumplió una sanción previa de 1 mes, se contabilizan únicamente
     * los rechazos ocurridos con posterioridad al vencimiento de esa sanción.
     */
    public static int contarRechazosPorDni(String dni) {
        if (dni == null || dni.isBlank()) return 0;

        String sqlBan = "SELECT ban_alquiler_hasta FROM cuentas WHERE dni = ?";
        String banHasta = null;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlBan)) {
            ps.setString(1, dni.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    banHasta = rs.getString("ban_alquiler_hasta");
                }
            }
        } catch (SQLException ignored) {}

        java.time.LocalDate fechaFinBanAnterior = null;
        if (banHasta != null && !banHasta.isBlank()) {
            try {
                fechaFinBanAnterior = java.time.LocalDate.parse(banHasta);
            } catch (Exception ignored) {}
        }

        String sql = "SELECT fecha FROM pagos WHERE dni = ? AND estado = 'Rechazado'";
        int count = 0;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dni.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String fStr = rs.getString("fecha");
                    // Si ya cumplió el ban anterior, no volver a computar rechazos previos al ban
                    if (fechaFinBanAnterior != null && java.time.LocalDate.now().isAfter(fechaFinBanAnterior)) {
                        if (fStr != null && fStr.length() >= 10) {
                            try {
                                java.time.LocalDate f = java.time.LocalDate.parse(
                                        fStr.substring(0, 10),
                                        java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                                if (!f.isAfter(fechaFinBanAnterior)) {
                                    continue;
                                }
                            } catch (Exception ignored) {}
                        }
                    }
                    count++;
                }
            }
        } catch (SQLException e) {
            System.err.println("Error en contarRechazosPorDni: " + e.getMessage());
        }
        return count;
    }

    /**
     * Si el DNI tiene 2 o más solicitudes rechazadas, suspende su posibilidad de alquilar por 1 mes.
     * La fecha del ban se guarda en 'cuentas.ban_alquiler_hasta' como YYYY-MM-DD.
     */
    public static void aplicarBanSiCorresponde(String dni) {
        if (dni == null) return;
        int rechazos = contarRechazosPorDni(dni);
        if (rechazos >= 2) {
            java.time.LocalDate banHasta = java.time.LocalDate.now().plusMonths(1);
            String sql = "UPDATE cuentas SET ban_alquiler_hasta = ? WHERE dni = ?";
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, banHasta.toString());
                ps.setString(2, dni);
                ps.executeUpdate();
                System.out.println("Ban de alquiler aplicado al DNI " + dni + " hasta el " + banHasta);
            } catch (SQLException e) {
                System.err.println("Error al aplicar ban de alquiler: " + e.getMessage());
            }
        }
    }

    /**
     * Verifica si un usuario está baneado para alquilar espacios.
     * Si la fecha actual ya superó el vencimiento del ban, el ban expira automáticamente.
     */
    public static boolean estaUsuarioBaneadoAlquiler(String dni) {
        if (dni == null) return false;
        // Evaluar antes si hay pagos vencidos que apliquen una nueva sanción en tiempo real
        procesarPagosVencidos();
        String sql = "SELECT ban_alquiler_hasta FROM cuentas WHERE dni = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dni);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String banStr = rs.getString("ban_alquiler_hasta");
                    if (banStr != null && !banStr.isBlank()) {
                        java.time.LocalDate fechaBan = java.time.LocalDate.parse(banStr);
                        if (!java.time.LocalDate.now().isAfter(fechaBan)) {
                            return true; // Sigue baneado
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error al verificar ban de alquiler: " + e.getMessage());
        }
        return false;
    }

    /**
     * Retorna la fecha hasta la cual el usuario está baneado en formato DD/MM/AAAA (o null si no lo está).
     */
    public static String obtenerFechaBanAlquilerFormateada(String dni) {
        if (dni == null) return null;
        String sql = "SELECT ban_alquiler_hasta FROM cuentas WHERE dni = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dni);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String banStr = rs.getString("ban_alquiler_hasta");
                    if (banStr != null && !banStr.isBlank()) {
                        java.time.LocalDate fechaBan = java.time.LocalDate.parse(banStr);
                        if (!java.time.LocalDate.now().isAfter(fechaBan)) {
                            return fechaBan.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error al obtener fecha ban alquiler: " + e.getMessage());
        }
        return null;
    }

    /**
     * Recorre todos los pagos 'Pendiente' en la base de datos y evalúa si deben auto-rechazarse.
     * Criterios de vencimiento:
     * 1) Pasaron 12 horas o más desde la solicitud sin confirmación del Administrador.
     * 2) O BIEN, si es un alquiler de espacio, se alcanzó o superó el horario de inicio del turno
     *    reservado sin que el pago haya sido aprobado.
     * Al auto-rechazarse, el turno se da de baja liberando el espacio para que otros puedan alquilarlo,
     * y se computa el rechazo sancionable por falta de pago (al acumular 2, suspende alquileres por 1 mes).
     */
    public static void procesarPagosVencidos() {
        String sql = "SELECT p.id, p.fecha, p.concepto, p.id_referencia, "
                + "t.dia, t.mes, t.anio, t.horario "
                + "FROM pagos p "
                + "LEFT JOIN turnos t ON p.id_referencia = t.clave "
                + "WHERE p.estado = 'Pendiente'";
        java.util.List<Integer> vencidos = new java.util.ArrayList<>();
        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        java.time.LocalDateTime ahora = java.time.LocalDateTime.now();

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                int id = rs.getInt("id");
                String fechaStr = rs.getString("fecha");
                int idRef = rs.getInt("id_referencia");
                boolean tieneRef = !rs.wasNull() && idRef > 0;

                boolean expiro = false;

                // 1. Criterio de 12 horas desde la solicitud
                try {
                    java.time.LocalDateTime fechaPago = java.time.LocalDateTime.parse(fechaStr, fmt);
                    long horas = java.time.Duration.between(fechaPago, ahora).toHours();
                    if (horas >= 12) {
                        expiro = true;
                    }
                } catch (Exception ignored) {
                }

                // 2. Criterio de inicio de turno: si llegó la hora del turno y no se aprobó
                if (!expiro && tieneRef) {
                    int dia = rs.getInt("dia");
                    int mes = rs.getInt("mes");
                    int anio = rs.getInt("anio");
                    int hor = rs.getInt("horario");
                    if (!rs.wasNull() && dia > 0 && mes > 0 && anio > 0) {
                        int horaInicio = 8;
                        if (hor >= 100) {
                            horaInicio = hor / 100;
                        } else {
                            switch (hor) {
                                case 1: horaInicio = 8; break;
                                case 2: horaInicio = 10; break;
                                case 3: horaInicio = 12; break;
                                case 4: horaInicio = 14; break;
                                case 5: horaInicio = 16; break;
                                case 6: horaInicio = 18; break;
                                case 7: horaInicio = 20; break;
                                default: horaInicio = 8; break;
                            }
                        }
                        try {
                            java.time.LocalDateTime inicioTurno = java.time.LocalDateTime.of(anio, mes, dia, horaInicio, 0, 0);
                            if (!ahora.isBefore(inicioTurno)) {
                                // Llegó o pasó el horario del turno sin aprobación del administrador
                                expiro = true;
                            }
                        } catch (Exception ignored) {
                        }
                    }
                }

                if (expiro) {
                    vencidos.add(id);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al consultar pagos pendientes vencidos: " + e.getMessage());
            return;
        }

        for (int idVencido : vencidos) {
            System.out.println("Auto-rechazando pago vencido ID: " + idVencido + " (>12hs o inicio de turno alcanzado sin pago)");
            rechazarPagoVencido(idVencido);
        }
    }

    /**
     * Retorna el precio de alquiler según el espacio seleccionado y la cantidad de horas.
     */
    public static int obtenerPrecioEspacio(String espacio, int horas) {
        if (horas <= 0) horas = 1;
        if (espacio == null) return 4000 * horas;
        String e = espacio.toLowerCase();
        if (e.contains("quincho")) {
            // Quincho turnos fijos de 8hs o 6hs
            return (horas >= 8) ? 35000 : 25000;
        }
        int precioPorHora;
        if (e.contains("fútbol") || e.contains("futbol")) precioPorHora = 6000;
        else if (e.contains("piscina") || e.contains("pileta")) precioPorHora = 5000;
        else if (e.contains("básquet") || e.contains("basquet")) precioPorHora = 4000;
        else if (e.contains("vóley") || e.contains("voley")) precioPorHora = 4000;
        else if (e.contains("gimnasio")) precioPorHora = 3000;
        else if (e.contains("pádel") || e.contains("padel") || e.contains("tenis")) precioPorHora = 4000;
        else precioPorHora = 4000;

        return precioPorHora * horas;
    }

    /**
     * Retorna el precio base de alquiler (por defecto 2 horas para retrocompatibilidad).
     */
    public static int obtenerPrecioEspacio(String espacio) {
        return obtenerPrecioEspacio(espacio, 2);
    }

    /**
     * Elimina todos los registros de la base de datos para pruebas desde cero.
     * Conserva la cuenta de Administrador institucional.
     */
    public static void vaciarBaseDeDatosParaPruebas() {
        System.out.println("Iniciando vaciado completo de la base de datos en Railway...");
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            int p = stmt.executeUpdate("DELETE FROM pagos");
            System.out.println("• Tabla 'pagos': " + p + " registros eliminados.");

            int t = stmt.executeUpdate("DELETE FROM turnos");
            System.out.println("• Tabla 'turnos': " + t + " registros eliminados.");

            int r = stmt.executeUpdate("DELETE FROM reembolsos");
            System.out.println("• Tabla 'reembolsos': " + r + " registros eliminados.");

            int o = stmt.executeUpdate("DELETE FROM opiniones");
            System.out.println("• Tabla 'opiniones': " + o + " registros eliminados.");

            int c = stmt.executeUpdate("DELETE FROM cuentas WHERE LOWER(tipo) != 'admin' AND dni != 'ADMIN'");
            System.out.println("• Tabla 'cuentas': " + c + " usuarios eliminados (cuenta ADMIN conservada).");

            try { stmt.executeUpdate("ALTER TABLE pagos AUTO_INCREMENT = 1"); } catch (Exception ignored) {}
            try { stmt.executeUpdate("ALTER TABLE turnos AUTO_INCREMENT = 1"); } catch (Exception ignored) {}
            try { stmt.executeUpdate("ALTER TABLE reembolsos AUTO_INCREMENT = 1"); } catch (Exception ignored) {}
            try { stmt.executeUpdate("ALTER TABLE opiniones AUTO_INCREMENT = 1"); } catch (Exception ignored) {}

            System.out.println("Vaciado finalizado con éxito.");
        } catch (SQLException e) {
            System.err.println("Error al vaciar base de datos: " + e.getMessage());
        }
    }
}
