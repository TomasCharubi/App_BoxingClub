import java.sql.DriverManager;
import java.sql.SQLException;

public class TestSQLiteJar {
    public static void main(String[] args) {
        try {
            Class.forName("org.sqlite.JDBC");
            System.out.println("Driver loaded.");
        } catch (Throwable e) {
            e.printStackTrace();
        }
        
        String url = "jdbc:sqlite:C:\\Users\\tomas\\AppData\\Roaming\\PolideportivoApp\\polideportivo.db";
        try {
            DriverManager.getConnection(url);
            System.out.println("Connection successful to " + url);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
