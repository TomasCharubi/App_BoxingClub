package Run;

import Dato.Cliente;
import Dato.Fecha;
import java.sql.DriverManager;

public class TestGuardar {
    public static void main(String[] args) {
        System.out.println("Starting test...");
        DatabaseManager.inicializar();
        System.out.println("Init completed.");
        Cliente c = new Cliente("Test", "Test", "123", 10, 1000, new Fecha(10, 4, 2026), 999);
        boolean result = DatabaseManager.guardarCliente(c);
        System.out.println("Guardar returned: " + result);
        System.out.println("Ultimo error: " + DatabaseManager.getUltimoError());
    }
}
