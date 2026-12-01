package Interfaces;

/**
 * Excepción lanzada cuando se intenta registrar un cliente cuyo DNI
 * ya se encuentra dado de alta en la base de datos de Yguana Boxing Club.
 */
public class ClienteDuplicadoException extends Exception {

    private final String dni;

    public ClienteDuplicadoException(String dni) {
        super("Ya existe un cliente registrado con el DNI " + dni + ".");
        this.dni = dni;
    }

    public ClienteDuplicadoException(String dni, String mensaje) {
        super(mensaje);
        this.dni = dni;
    }

    public String getDni() {
        return dni;
    }
}
