package Run;

import Interfaces.Interfaz_ingreso;

public class TestCliente {
    public static void main(String[] args) {
        try {
            javax.swing.UIManager.setLookAndFeel(new com.formdev.flatlaf.FlatDarkLaf());
        } catch (Exception e) {
            e.printStackTrace();
        }

        java.awt.EventQueue.invokeLater(() -> {
            try {
                Interfaz_ingreso c = new Interfaz_ingreso();
                c.setVisible(true);
                System.out.println("Interfaz_ingreso abierta con éxito");
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });
    }
}
