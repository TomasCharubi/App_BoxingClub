package Tests;

import Run.DatabaseManager;
import Run.PasswordHasher;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;
import static org.junit.Assert.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Pruebas de Integración - Run.DatabaseManager contra MySQL Railway
 *
 * NOTA: Estas pruebas requieren conexión activa a Railway.
 *       Usan DNI ficticio 00000001 que se elimina al finalizar.
 *
 * Herramienta: JUnit 4
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class DatabaseManagerIntegracionTest {

    private static final String DNI_PRUEBA  = "00000001";
    private static final String NOMBRE      = "Test";
    private static final String APELLIDO    = "JUnit";
    private static final String CONTRASENA  = "prueba123";
    private static final String TIPO        = "Socio";
    private static final boolean ESTUDIANTE = false;

    private static boolean hayConexion = false;

    // ─────────────────────────────────────────────────────────────────────────
    // Setup / TearDown
    // ─────────────────────────────────────────────────────────────────────────

    @BeforeClass
    public static void setup() {
        // Verificar si hay conexión a Railway disponible
        try (Connection conn = DatabaseManager.getConnection()) {
            hayConexion = (conn != null && !conn.isClosed());
        } catch (Exception e) {
            hayConexion = false;
            System.err.println("[Setup] Sin conexión a Railway: " + e.getMessage());
        }

        if (hayConexion) {
            // Limpiar cuenta de prueba que pudo haber quedado de una corrida anterior
            eliminarCuentaPrueba();
        }
    }

    @AfterClass
    public static void limpiarDespues() {
        if (hayConexion) {
            eliminarCuentaPrueba();
        }
    }

    private static void eliminarCuentaPrueba() {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM cuentas WHERE dni = ?")) {
            ps.setString(1, DNI_PRUEBA);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                System.out.println("[Cleanup] Cuenta de prueba eliminada correctamente.");
            }
        } catch (Exception e) {
            System.err.println("[Cleanup] No se pudo eliminar cuenta de prueba: " + e.getMessage());
        }
    }

    /** Asegura que todos los tests de integración se salten si no hay red */
    private void requiereConexion() {
        Assume.assumeTrue("Sin conexión a Railway — test omitido", hayConexion);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 1. Conexión básica
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    public void test1_ConexionRailwayExitosa() throws SQLException {
        requiereConexion();
        try (Connection conn = DatabaseManager.getConnection()) {
            assertNotNull("La conexión a Railway no debe ser null", conn);
            assertFalse("La conexión no debe estar cerrada", conn.isClosed());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 2. CRUD de cuentas
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    public void test2_GuardarCuentaNueva() {
        requiereConexion();
        // Eliminar si quedó de corrida anterior (extra seguridad)
        eliminarCuentaPrueba();

        boolean guardado = DatabaseManager.guardarCuenta(DNI_PRUEBA, NOMBRE, APELLIDO, CONTRASENA, TIPO, ESTUDIANTE);
        assertTrue("guardarCuenta() debe retornar true al crear cuenta nueva", guardado);
        assertTrue("existeDni() debe retornar true después de guardar", DatabaseManager.existeDni(DNI_PRUEBA));
    }

    @Test
    public void test3_LoginCuentaCorrecta() {
        requiereConexion();
        if (!DatabaseManager.existeDni(DNI_PRUEBA)) {
            DatabaseManager.guardarCuenta(DNI_PRUEBA, NOMBRE, APELLIDO, CONTRASENA, TIPO, ESTUDIANTE);
        }
        String tipoRetornado = DatabaseManager.verificarLogin(DNI_PRUEBA, CONTRASENA);
        assertNotNull("verificarLogin() con credenciales correctas debe retornar el tipo", tipoRetornado);
        assertEquals("El tipo debe ser '" + TIPO + "'", TIPO, tipoRetornado);
    }

    @Test
    public void test4_LoginContrasenaIncorrecta() {
        requiereConexion();
        if (!DatabaseManager.existeDni(DNI_PRUEBA)) {
            DatabaseManager.guardarCuenta(DNI_PRUEBA, NOMBRE, APELLIDO, CONTRASENA, TIPO, ESTUDIANTE);
        }
        String resultado = DatabaseManager.verificarLogin(DNI_PRUEBA, "contrasena_incorrecta");
        assertNull("verificarLogin() con contraseña incorrecta debe retornar null", resultado);
    }

    @Test
    public void test5_LoginDniInexistente() {
        requiereConexion();
        String resultado = DatabaseManager.verificarLogin("99999999", "cualquier");
        assertNull("verificarLogin() con DNI inexistente debe retornar null", resultado);
    }

    @Test
    public void test6_ExisteDniInexistente() {
        requiereConexion();
        assertFalse("existeDni() debe retornar false para DNI no registrado", DatabaseManager.existeDni("99999998"));
    }

    @Test
    public void test7_GuardarCuentaDuplicadaFalla() {
        requiereConexion();
        if (!DatabaseManager.existeDni(DNI_PRUEBA)) {
            DatabaseManager.guardarCuenta(DNI_PRUEBA, NOMBRE, APELLIDO, CONTRASENA, TIPO, ESTUDIANTE);
        }
        boolean duplicado = DatabaseManager.guardarCuenta(DNI_PRUEBA, NOMBRE, APELLIDO, CONTRASENA, TIPO, ESTUDIANTE);
        assertFalse("Guardar DNI duplicado debe retornar false", duplicado);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 3. Login ADMIN
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    public void test8_LoginAdminExiste() {
        requiereConexion();
        // Crear ADMIN si no existe (primera vez con esta BD Railway)
        if (!DatabaseManager.existeDni("00000000")) {
            String hashAdmin = PasswordHasher.hash("010203");
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO cuentas (dni, nombre, apellido, contrasena, tipo, es_estudiante) " +
                     "VALUES (?, 'Admin', 'Sistema', ?, 'ADMIN', 0)")) {
                ps.setString(1, "00000000");
                ps.setString(2, hashAdmin);
                ps.executeUpdate();
                System.out.println("[Setup] ADMIN creado en Railway.");
            } catch (Exception e) {
                System.err.println("[Setup] No se pudo crear ADMIN: " + e.getMessage());
            }
        }

        String tipo = DatabaseManager.verificarLogin("00000000", "010203");
        assertNotNull("El usuario ADMIN debe poder hacer login", tipo);
        assertEquals("El tipo del ADMIN debe ser 'ADMIN'", "ADMIN", tipo);
    }
}
