package Interfaces;

/**
 * Excepción lanzada cuando una fecha ingresada es inválida
 * (por ejemplo, 31 de abril o 29 de febrero en año no bisiesto).
 */
public class FechaInvalidaException extends Exception {
    
    public FechaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
