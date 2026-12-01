import java.net.URL;
import java.net.URLClassLoader;
import java.util.jar.Manifest;
import java.util.jar.JarFile;

public class TestManifest {
    public static void main(String[] args) throws Exception {
        JarFile jf = new JarFile("dist/App_Polideportivo.jar");
        Manifest mf = jf.getManifest();
        String cp = mf.getMainAttributes().getValue("Class-Path");
        System.out.println("Class-Path attribute from Manifest: [" + cp + "]");
    }
}
