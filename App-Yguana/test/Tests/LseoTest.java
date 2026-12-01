package Tests;

import Almacenamiento.Lseo;
import Dato.Cliente;
import Dato.Fecha;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pruebas Unitarias - Almacenamiento.Lseo (Lista Simplemente Enlazada Ordenada)
 * Cobertura: insertar(), eliminar(), listaVacia(), inserPri(), inicio()
 * Herramienta: JUnit 4 + TikiOne JaCoCoverage (NetBeans)
 */
public class LseoTest {

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("   EJECUTANDO PRUEBAS: Almacenamiento.Lseo");
        System.out.println("==================================================");
        org.junit.runner.Result result = org.junit.runner.JUnitCore.runClasses(LseoTest.class);
        for (org.junit.runner.notification.Failure failure : result.getFailures()) {
            System.err.println("❌ FALLO: " + failure.toString());
        }
        System.out.println("Pruebas ejecutadas: " + result.getRunCount());
        System.out.println("Fallos: " + result.getFailureCount());
        System.out.println("Tiempo: " + result.getRunTime() + " ms");
        System.out.println(result.wasSuccessful() ? "✅ ¡TODAS LAS PRUEBAS PASARON EXITOSAMENTE!" : "❌ HUBO ERRORES");
        System.out.println("==================================================");
    }

    private Lseo lista;
    private Fecha fecha;

    private Cliente crearCliente(String nombre, int clave) {
        return new Cliente("Instructor", nombre, "1234567890", 8, 1000, fecha, clave);
    }

    @Before
    public void setUp() {
        lista = new Lseo();
        fecha = new Fecha(1, 6, 2026);
    }

    @Test
    public void testListaNuevaEstaVacia() {
        assertTrue("Lista nueva debe estar vacía", lista.listaVacia());
    }

    @Test
    public void testInsertarUnElemento() {
        boolean ok = lista.insertar(crearCliente("Ana", 10));
        assertTrue("Insertar primer elemento debe retornar true", ok);
        assertFalse("Lista no debe estar vacía después de insertar", lista.listaVacia());
    }

    @Test
    public void testInsertarElementoDuplicado() {
        lista.insertar(crearCliente("Ana", 10));
        boolean ok = lista.insertar(crearCliente("Pedro", 10)); // misma clave → duplicado
        assertFalse("Insertar clave duplicada debe retornar false", ok);
    }

    @Test
    public void testInsertarOrdenado() {
        // Insertar en orden inverso y verificar que queda ordenado por clave
        lista.insertar(crearCliente("C", 30));
        lista.insertar(crearCliente("A", 10));
        lista.insertar(crearCliente("B", 20));

        // El primer nodo debe tener clave 10 (menor)
        assertEquals(10, lista.inicio().getDato().getClave());
    }

    @Test
    public void testEliminarElementoExistente() {
        lista.insertar(crearCliente("Ana", 10));
        int resultado = lista.eliminar(10);
        assertEquals("Eliminar elemento existente debe retornar 1", 1, resultado);
        assertTrue("Lista debe quedar vacía", lista.listaVacia());
    }

    @Test
    public void testEliminarElementoInexistente() {
        lista.insertar(crearCliente("Ana", 10));
        int resultado = lista.eliminar(99);
        assertEquals("Eliminar elemento inexistente debe retornar 0", 0, resultado);
        assertFalse("Lista no debe quedar vacía", lista.listaVacia());
    }

    @Test
    public void testEliminarDeLIstaVacia() {
        int resultado = lista.eliminar(5);
        assertEquals("Eliminar de lista vacía debe retornar 0", 0, resultado);
    }

    @Test
    public void testInsertarVariosYVerificarOrden() {
        lista.insertar(crearCliente("D", 40));
        lista.insertar(crearCliente("B", 20));
        lista.insertar(crearCliente("A", 10));
        lista.insertar(crearCliente("C", 30));

        // Recorrer la lista y verificar que las claves estén en orden ascendente
        int claveAnterior = 0;
        var nodo = lista.inicio();
        while (nodo != null) {
            int claveActual = nodo.getDato().getClave();
            assertTrue("Las claves deben estar en orden ascendente", claveActual > claveAnterior);
            claveAnterior = claveActual;
            nodo = nodo.getPs();
        }
    }

    @Test
    public void testInsertarAlPrincipio() {
        lista.insertar(crearCliente("B", 50));
        lista.insertar(crearCliente("A", 5)); // debe ir al principio
        assertEquals(5, lista.inicio().getDato().getClave());
    }
}
