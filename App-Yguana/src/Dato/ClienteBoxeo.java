package Dato;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Modelo de datos para un cliente/alumno de Yguana Boxing Club.
 * Representa todos los campos del Formulario de Cliente del Club de Boxeo.
 */
public class ClienteBoxeo {

    private static final DateTimeFormatter FORMATO_MOSTRAR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private int id;
    private String nombre;
    private String apellido;
    private String dni;
    private int edad;
    private String telefono;
    private String apodo;
    private LocalDate fechaIngreso;
    private boolean activo;

    public ClienteBoxeo(int id, String nombre, String apellido, String dni, int edad,
            String telefono, String apodo, LocalDate fechaIngreso, boolean activo) {
        this.id = id;
        this.nombre = nombre;
        this.apellido = apellido;
        this.dni = dni;
        this.edad = edad;
        this.telefono = telefono;
        this.apodo = apodo != null ? apodo : "";
        this.fechaIngreso = fechaIngreso;
        this.activo = activo;
    }

    public ClienteBoxeo(String nombre, String apellido, String dni, int edad,
            String telefono, String apodo, LocalDate fechaIngreso) {
        this(0, nombre, apellido, dni, edad, telefono, apodo, fechaIngreso, true);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getDni() {
        return dni;
    }

    public void setDni(String dni) {
        this.dni = dni;
    }

    public int getEdad() {
        return edad;
    }

    public void setEdad(int edad) {
        this.edad = edad;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getApodo() {
        return apodo;
    }

    public void setApodo(String apodo) {
        this.apodo = apodo != null ? apodo : "";
    }

    public LocalDate getFechaIngreso() {
        return fechaIngreso;
    }

    public void setFechaIngreso(LocalDate fechaIngreso) {
        this.fechaIngreso = fechaIngreso;
    }

    public String getFechaIngresoFormateada() {
        return fechaIngreso != null ? fechaIngreso.format(FORMATO_MOSTRAR) : "";
    }

    public String getFechaIngresoIso() {
        return fechaIngreso != null ? fechaIngreso.toString() : "";
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public String getNombreCompleto() {
        if (apodo != null && !apodo.isBlank()) {
            return nombre + " \"" + apodo + "\" " + apellido;
        }
        return nombre + " " + apellido;
    }
}
