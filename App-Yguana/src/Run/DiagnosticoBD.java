package Run;

import java.sql.*;

public class DiagnosticoBD {
    public static void main(String[] args) {
        System.out.println("Inicializando conexión con Railway MySQL...");
        DatabaseManager.inicializar();
        
        System.out.println("Verificando login ADMIN...");
        String tipoAdmin = DatabaseManager.verificarLogin("ADMIN", "010203");
        System.out.println("Resultado login ADMIN: " + tipoAdmin);
        
        String sql = "SELECT dni, nombre, apellido, tipo, es_estudiante, fecha_pago_cuota FROM cuentas";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            System.out.println("--- CUENTAS EN RAILWAY MYSQL ---");
            while (rs.next()) {
                System.out.println("DNI: " + rs.getString("dni") + 
                                   " | Nombre: " + rs.getString("nombre") + 
                                   " | Apellido: " + rs.getString("apellido") + 
                                   " | Tipo: " + rs.getString("tipo") + 
                                   " | Estudiante: " + rs.getInt("es_estudiante") +
                                   " | FechaPago: " + rs.getString("fecha_pago_cuota"));
            }
            System.out.println("---------------------------------");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
