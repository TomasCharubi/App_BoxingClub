import java.sql.DriverManager;
import java.sql.SQLException;

public class TestSQLite {
    public static void main(String[] args) {
        try {
            Class.forName("org.sqlite.JDBC");
            System.out.println("Driver loaded.");
        } catch (Throwable e) {
            e.printStackTrace();
        }
        
        try {
            DriverManager.getConnection("jdbc:sqlite:test.db");
            System.out.println("Connection successful.");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
