package Tests;

import Dato.Fecha;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pruebas Unitarias - Dato.Fecha
 * Cobertura: constructor, getters, setters, toString(), mostrarfecha()
 * Herramienta: JUnit 4 + TikiOne JaCoCoverage (NetBeans)
 */
public class FechaTest {

    @Test
    public void testConstructorYGetters() {
        Fecha f = new Fecha(15, 6, 2024);
        assertEquals("getDia() correcto", 15, f.getDia());
        assertEquals("getMes() correcto", 6, f.getMes());
        assertEquals("getAño() correcto", 2024, f.getAño());
    }

    @Test
    public void testSetters() {
        Fecha f = new Fecha(1, 1, 2000);
        f.setDia(28);
        f.setMes(11);
        f.setAño(2026);
        assertEquals(28, f.getDia());
        assertEquals(11, f.getMes());
        assertEquals(2026, f.getAño());
    }

    @Test
    public void testToString() {
        Fecha f = new Fecha(5, 3, 2025);
        assertEquals("toString() debe retornar dia-mes-año", "5-3-2025", f.toString());
    }

    @Test
    public void testToStringConCerosSimples() {
        // El formato no agrega ceros a la izquierda
        Fecha f = new Fecha(1, 1, 2026);
        assertEquals("1-1-2026", f.toString());
    }

    @Test
    public void testFechaAnioMaximo() {
        Fecha f = new Fecha(31, 12, 9999);
        assertEquals(9999, f.getAño());
    }

    @Test
    public void testFechaValoresNegativos() {
        // La clase no valida rangos; simplemente almacena lo recibido
        Fecha f = new Fecha(-1, -1, -1);
        assertEquals(-1, f.getDia());
        assertEquals(-1, f.getMes());
        assertEquals(-1, f.getAño());
    }

    @Test
    public void testMostrarFechaNoLanzaExcepcion() {
        Fecha f = new Fecha(10, 7, 2026);
        // Solo verificamos que no lanza excepción
        f.mostrarfecha();
    }
}
