import java.io.File;
public class TestSQLitePath {
    public static void main(String[] args) {
        String appData = System.getenv("APPDATA");
        File folder = new File(appData, "PolideportivoApp");
        File newDb = new File(folder, "polideportivo.db");
        System.out.println("Path: " + newDb.getAbsolutePath());
        System.out.println("URI: jdbc:sqlite:" + newDb.getAbsolutePath());
    }
}
