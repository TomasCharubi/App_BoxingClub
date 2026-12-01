package Interfaces;

/**
 * Excepción lanzada cuando las credenciales ingresadas en el inicio de sesión
 * de Yguana Boxing Club no coinciden con el usuario administrador autorizado.
 */
public class CredencialesInvalidasException extends Exception {

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }

    public CredencialesInvalidasException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
