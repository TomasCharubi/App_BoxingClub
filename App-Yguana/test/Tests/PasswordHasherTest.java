package Tests;

import Run.PasswordHasher;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pruebas Unitarias - Run.PasswordHasher
 * Cobertura: hash(), verificar(), necesitaMigracion()
 * Herramienta: JUnit 4 + TikiOne JaCoCoverage (NetBeans)
 */
public class PasswordHasherTest {

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("   EJECUTANDO PRUEBAS: Run.PasswordHasher");
        System.out.println("==================================================");
        org.junit.runner.Result result = org.junit.runner.JUnitCore.runClasses(PasswordHasherTest.class);
        for (org.junit.runner.notification.Failure failure : result.getFailures()) {
            System.err.println("❌ FALLO: " + failure.toString());
        }
        System.out.println("Pruebas ejecutadas: " + result.getRunCount());
        System.out.println("Fallos: " + result.getFailureCount());
        System.out.println("Tiempo: " + result.getRunTime() + " ms");
        System.out.println(result.wasSuccessful() ? "✅ ¡TODAS LAS PRUEBAS PASARON EXITOSAMENTE!" : "❌ HUBO ERRORES");
        System.out.println("==================================================");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // hash()
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    public void testHashRetornaFormatoPBKDF2() {
        String hash = PasswordHasher.hash("miContrasena123");
        assertNotNull("El hash no debe ser null", hash);
        assertTrue("El hash debe comenzar con PBKDF2$", hash.startsWith("PBKDF2$"));
    }

    @Test
    public void testHashTieneCuatroPartes() {
        String hash = PasswordHasher.hash("contrasena");
        String[] partes = hash.split("\\$");
        assertEquals("El hash debe tener 4 partes separadas por $", 4, partes.length);
    }

    @Test
    public void testHashesDistintosParaMismaContrasena() {
        String h1 = PasswordHasher.hash("mismaContrasena");
        String h2 = PasswordHasher.hash("mismaContrasena");
        assertNotEquals("Dos hashes de la misma contraseña deben ser distintos (salt aleatorio)", h1, h2);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testHashContrasenaNull() {
        PasswordHasher.hash(null);
    }

    @Test
    public void testHashContrasenaVacia() {
        // Contraseña vacía es técnicamente válida para el hasher (la validación de longitud está en la UI)
        String hash = PasswordHasher.hash("");
        assertNotNull("El hash de cadena vacía no debe ser null", hash);
        assertTrue(hash.startsWith("PBKDF2$"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // verificar()
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    public void testVerificarContrasenaCorrecta() {
        String contrasena = "secreto123";
        String hash = PasswordHasher.hash(contrasena);
        assertTrue("verificar() debe retornar true para la contraseña correcta", PasswordHasher.verificar(contrasena, hash));
    }

    @Test
    public void testVerificarContrasenaIncorrecta() {
        String hash = PasswordHasher.hash("contrasenaReal");
        assertFalse("verificar() debe retornar false para contraseña incorrecta", PasswordHasher.verificar("contrasenaWrong", hash));
    }

    @Test
    public void testVerificarContrasenaNull() {
        String hash = PasswordHasher.hash("algo");
        assertFalse("verificar() con contraseña null debe retornar false", PasswordHasher.verificar(null, hash));
    }

    @Test
    public void testVerificarHashNull() {
        assertFalse("verificar() con hash null debe retornar false", PasswordHasher.verificar("contrasena", null));
    }

    @Test
    public void testVerificarHashLegadoTextoPLano() {
        // Compatibilidad con cuentas antiguas que no tienen hash PBKDF2
        assertTrue("Debe aceptar contraseña en texto plano legado", PasswordHasher.verificar("admin", "admin"));
    }

    @Test
    public void testVerificarHashLegadoTextoPLanoIncorrecto() {
        assertFalse("Debe rechazar contraseña incorrecta en modo legado", PasswordHasher.verificar("wrong", "admin"));
    }

    @Test
    public void testVerificarHashFormatoInvalido() {
        // Hash con formato incorrecto (no 4 partes)
        assertFalse("Hash con formato inválido debe retornar false", PasswordHasher.verificar("pass", "PBKDF2$solo2partes"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // necesitaMigracion()
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    public void testNecesitaMigracionHashLegado() {
        assertTrue("Texto plano necesita migración", PasswordHasher.necesitaMigracion("texto_plano"));
    }

    @Test
    public void testNecesitaMigracionHashModerno() {
        String hash = PasswordHasher.hash("contrasena");
        assertFalse("Hash PBKDF2 no necesita migración", PasswordHasher.necesitaMigracion(hash));
    }

    @Test
    public void testNecesitaMigracionNull() {
        assertFalse("null no necesita migración (retorna false)", PasswordHasher.necesitaMigracion(null));
    }
}
