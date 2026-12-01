package Interfaces;

/**
 * Excepción lanzada cuando alguno de los datos personales ingresados en el
 * formulario del cliente (nombre, apellido, DNI, edad, teléfono o apodo)
 * está vacío o no cumple con el formato válido requerido.
 */
public class DatosClienteInvalidosException extends Exception {

    private final String campo;

    public DatosClienteInvalidosException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
