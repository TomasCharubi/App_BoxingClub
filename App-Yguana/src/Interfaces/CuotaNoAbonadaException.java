package Interfaces;

/**
 * Excepción que se lanza cuando un socio intenta realizar una acción
 * sin haber abonado la cuota mensual correspondiente.
 */
public class CuotaNoAbonadaException extends Exception {

    public CuotaNoAbonadaException() {
        super("El socio no ha abonado la cuota del mes en curso.");
    }

    public CuotaNoAbonadaException(String mensaje) {
        super(mensaje);
    }
}
