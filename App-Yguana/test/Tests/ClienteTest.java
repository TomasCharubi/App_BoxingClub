package Tests;

import Dato.Cliente;
import Dato.Fecha;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pruebas Unitarias - Dato.Cliente
 * Cobertura: constructor, getters, setters, mostrar(), esMayoroIgualQue(),
 * esIgualQue(), esMayoroIgualQue2(), esIgualQue2()
 * Herramienta: JUnit 4 + TikiOne JaCoCoverage (NetBeans)
 */
public class ClienteTest {

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("   EJECUTANDO PRUEBAS: Dato.Cliente");
        System.out.println("==================================================");
        org.junit.runner.Result result = org.junit.runner.JUnitCore.runClasses(ClienteTest.class);
        for (org.junit.runner.notification.Failure failure : result.getFailures()) {
            System.err.println("❌ FALLO: " + failure.toString());
        }
        System.out.println("Pruebas ejecutadas: " + result.getRunCount());
        System.out.println("Fallos: " + result.getFailureCount());
        System.out.println("Tiempo: " + result.getRunTime() + " ms");
        System.out.println(result.wasSuccessful() ? "✅ ¡TODAS LAS PRUEBAS PASARON EXITOSAMENTE!" : "❌ HUBO ERRORES");
        System.out.println("==================================================");
    }

    private Cliente clienteA;
    private Cliente clienteB;
    private Fecha fechaBase;

    @Before
    public void setUp() {
        fechaBase = new Fecha(10, 6, 2026);
        clienteA = new Cliente("Prof. García", "Juan", "2994001234", 8, 5000, fechaBase, 100);
        clienteB = new Cliente("Prof. López", "Ana", "2994009876", 10, 3000, new Fecha(1, 1, 2026), 200);
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    @Test
    public void testGetNombre() {
        assertEquals("Juan", clienteA.getNombre());
    }

    @Test
    public void testGetInstructor() {
        assertEquals("Prof. García", clienteA.getInstructor());
    }

    @Test
    public void testGetCelular() {
        assertEquals("2994001234", clienteA.getCelular());
    }

    @Test
    public void testGetHorario() {
        assertEquals(8, clienteA.getHorario());
    }

    @Test
    public void testGetMonto() {
        assertEquals(5000, clienteA.getMonto());
    }

    @Test
    public void testGetFec() {
        assertEquals(fechaBase, clienteA.getFec());
    }

    @Test
    public void testGetClave() {
        assertEquals(100, clienteA.getClave());
    }

    // ── Setters ──────────────────────────────────────────────────────────────

    @Test
    public void testSetNombre() {
        clienteA.setNombre("Pedro");
        assertEquals("Pedro", clienteA.getNombre());
    }

    @Test
    public void testSetInstructor() {
        clienteA.setInstructor("Prof. Ruiz");
        assertEquals("Prof. Ruiz", clienteA.getInstructor());
    }

    @Test
    public void testSetCelular() {
        clienteA.setCelular("1112223333");
        assertEquals("1112223333", clienteA.getCelular());
    }

    @Test
    public void testSetHorario() {
        clienteA.setHorario(14);
        assertEquals(14, clienteA.getHorario());
    }

    @Test
    public void testSetMonto() {
        clienteA.setMonto(9999);
        assertEquals(9999, clienteA.getMonto());
    }

    @Test
    public void testSetFec() {
        Fecha nueva = new Fecha(25, 12, 2026);
        clienteA.setFec(nueva);
        assertEquals(nueva, clienteA.getFec());
    }

    // ── mostrar() ────────────────────────────────────────────────────────────

    @Test
    public void testMostrarRetornaString() {
        String resultado = clienteA.mostrar();
        assertNotNull("mostrar() no debe ser null", resultado);
        assertTrue("Debe contener el nombre", resultado.contains("Juan"));
        assertTrue("Debe contener el monto", resultado.contains("5000"));
    }

    // ── Comparaciones con int (clave) ────────────────────────────────────────

    @Test
    public void testEsMayoroIgualQueTrue() {
        // clienteA.clave=100, comparar con 50 → true
        assertTrue(clienteA.esMayoroIgualQue(50));
    }

    @Test
    public void testEsMayoroIgualQueIgual() {
        assertTrue(clienteA.esMayoroIgualQue(100));
    }

    @Test
    public void testEsMayoroIgualQueFalse() {
        assertFalse(clienteA.esMayoroIgualQue(200));
    }

    @Test
    public void testEsIgualQueTrue() {
        assertTrue(clienteA.esIgualQue(100));
    }

    @Test
    public void testEsIgualQueFalse() {
        assertFalse(clienteA.esIgualQue(999));
    }

    // ── Comparaciones con otro Cliente ───────────────────────────────────────

    @Test
    public void testEsMayoroIgualQue2False() {
        // clienteA.clave=100 < clienteB.clave=200 → false
        assertFalse(clienteA.esMayoroIgualQue2(clienteB));
    }

    @Test
    public void testEsMayoroIgualQue2True() {
        assertTrue(clienteB.esMayoroIgualQue2(clienteA));
    }

    @Test
    public void testEsIgualQue2False() {
        assertFalse(clienteA.esIgualQue2(clienteB));
    }

    @Test
    public void testEsIgualQue2True() {
        Cliente copia = new Cliente("x", "x", "x", 0, 0, fechaBase, 100);
        assertTrue(clienteA.esIgualQue2(copia));
    }
}
