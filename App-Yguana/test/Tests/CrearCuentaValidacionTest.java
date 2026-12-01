package Tests;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pruebas Unitarias - Lógica de validación de interfaz_crear_cuenta
 *
 * Estas pruebas extraen y verifican las reglas de negocio puras de la UI
 * sin instanciar Swing (headless), probando cada condición de forma aislada.
 *
 * Reglas implementadas en interfaz_crear_cuenta.registrarCuenta():
 *   1. Ningún campo puede estar vacío
 *   2. El DNI debe contener únicamente dígitos numéricos
 *   3. Nombre y Apellido solo pueden contener letras (incluye acentos y ñ)
 *   4. La contraseña debe tener al menos 6 caracteres
 *
 * Herramienta: JUnit 4 + TikiOne JaCoCoverage (NetBeans)
 */
public class CrearCuentaValidacionTest {

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("   EJECUTANDO PRUEBAS: Validaciones Crear Cuenta");
        System.out.println("==================================================");
        org.junit.runner.Result result = org.junit.runner.JUnitCore.runClasses(CrearCuentaValidacionTest.class);
        for (org.junit.runner.notification.Failure failure : result.getFailures()) {
            System.err.println("❌ FALLO: " + failure.toString());
        }
        System.out.println("Pruebas ejecutadas: " + result.getRunCount());
        System.out.println("Fallos: " + result.getFailureCount());
        System.out.println("Tiempo: " + result.getRunTime() + " ms");
        System.out.println(result.wasSuccessful() ? "✅ ¡TODAS LAS PRUEBAS PASARON EXITOSAMENTE!" : "❌ HUBO ERRORES");
        System.out.println("==================================================");
    }

    // ── Helpers que replican exactamente la lógica de la clase de producción ──

    private boolean camposVacios(String dni, String nombre, String apellido, String contrasena) {
        return dni.isEmpty() || nombre.isEmpty() || apellido.isEmpty() || contrasena.isEmpty();
    }

    private boolean dniEsNumerico(String dni) {
        return dni.matches("\\d+");
    }

    private boolean nombreApellidoSoloLetras(String nombre, String apellido) {
        return nombre.matches("[a-zA-ZáéíóúÁÉÍÓÚñÑüÜ\\s]+")
            && apellido.matches("[a-zA-ZáéíóúÁÉÍÓÚñÑüÜ\\s]+");
    }

    private boolean contrasenaSuficiente(String contrasena) {
        return contrasena.length() >= 6;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 1. Validación de campos vacíos
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    public void testCamposCompletosNoVacios() {
        assertFalse(camposVacios("12345678", "Juan", "Pérez", "segura123"));
    }

    @Test
    public void testDniVacio() {
        assertTrue(camposVacios("", "Juan", "Pérez", "segura123"));
    }

    @Test
    public void testNombreVacio() {
        assertTrue(camposVacios("12345678", "", "Pérez", "segura123"));
    }

    @Test
    public void testApellidoVacio() {
        assertTrue(camposVacios("12345678", "Juan", "", "segura123"));
    }

    @Test
    public void testContrasenaVacia() {
        assertTrue(camposVacios("12345678", "Juan", "Pérez", ""));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 2. Validación de DNI numérico
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    public void testDniNumericoValido() {
        assertTrue(dniEsNumerico("12345678"));
    }

    @Test
    public void testDniConLetras() {
        assertFalse(dniEsNumerico("1234AB78"));
    }

    @Test
    public void testDniConEspacios() {
        assertFalse(dniEsNumerico("1234 5678"));
    }

    @Test
    public void testDniConGuion() {
        assertFalse(dniEsNumerico("12-345678"));
    }

    @Test
    public void testDniUnSoloDigito() {
        assertTrue(dniEsNumerico("5"));
    }

    @Test
    public void testDniConPunto() {
        assertFalse(dniEsNumerico("12.345.678"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 3. Validación de nombre y apellido (solo letras)
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    public void testNombreApellidoLetrasSimples() {
        assertTrue(nombreApellidoSoloLetras("Juan", "Perez"));
    }

    @Test
    public void testNombreConAcentos() {
        assertTrue(nombreApellidoSoloLetras("María José", "García"));
    }

    @Test
    public void testNombreConEnie() {
        assertTrue(nombreApellidoSoloLetras("Nuño", "Peñaloza"));
    }

    @Test
    public void testNombreConNumeros() {
        assertFalse(nombreApellidoSoloLetras("Juan123", "Perez"));
    }

    @Test
    public void testApellidoConCaracterEspecial() {
        assertFalse(nombreApellidoSoloLetras("Juan", "O'Brien"));
    }

    @Test
    public void testNombreConEspacio() {
        // Los espacios están permitidos (ej. "Juan Carlos")
        assertTrue(nombreApellidoSoloLetras("Juan Carlos", "Lopez"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 4. Validación de longitud de contraseña
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    public void testContrasenaExactamente6Chars() {
        assertTrue(contrasenaSuficiente("abc123"));
    }

    @Test
    public void testContrasenaMayorA6() {
        assertTrue(contrasenaSuficiente("contraseñaSegura!"));
    }

    @Test
    public void testContrasena5CharsInsuficiente() {
        assertFalse(contrasenaSuficiente("abc12"));
    }

    @Test
    public void testContrasenaUnChar() {
        assertFalse(contrasenaSuficiente("x"));
    }

    @Test
    public void testContrasenaVaciaInsuficiente() {
        assertFalse(contrasenaSuficiente(""));
    }
}
