package Interfaces;

/**
 * Excepción lanzada al intentar abonar una cuota para un cliente que no existe
 * en el padrón de Yguana Boxing Club (recordando que Abonar Cuota solo acredita
 * pagos a clientes previamente dados de alta en Añadir Cliente).
 */
public class ClienteNoEncontradoException extends Exception {

    public ClienteNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
