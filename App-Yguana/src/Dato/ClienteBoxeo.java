package Dato;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Modelo de datos para un cliente/alumno de Yguana Boxing Club.
 * Incluye cálculo de fecha a vencer y estado de cuota para el Informe General.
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
    private LocalDate fechaVencimiento;
    private boolean activo;

    public ClienteBoxeo(int id, String nombre, String apellido, String dni, int edad,
            String telefono, String apodo, LocalDate fechaIngreso, LocalDate fechaVencimiento, boolean activo) {
        this.id = id;
        this.nombre = nombre;
        this.apellido = apellido;
        this.dni = dni;
        this.edad = edad;
        this.telefono = telefono;
        this.apodo = apodo != null ? apodo : "";
        this.fechaIngreso = fechaIngreso != null ? fechaIngreso : LocalDate.now();
        this.fechaVencimiento = fechaVencimiento != null ? fechaVencimiento : this.fechaIngreso.plusMonths(1);
        this.activo = activo;
    }

    public ClienteBoxeo(int id, String nombre, String apellido, String dni, int edad,
            String telefono, String apodo, LocalDate fechaIngreso, boolean activo) {
        this(id, nombre, apellido, dni, edad, telefono, apodo, fechaIngreso,
                fechaIngreso != null ? fechaIngreso.plusMonths(1) : LocalDate.now().plusMonths(1), activo);
    }

    public ClienteBoxeo(String nombre, String apellido, String dni, int edad,
            String telefono, String apodo, LocalDate fechaIngreso) {
        this(0, nombre, apellido, dni, edad, telefono, apodo, fechaIngreso,
                fechaIngreso != null ? fechaIngreso.plusMonths(1) : LocalDate.now().plusMonths(1), true);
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

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento != null ? fechaVencimiento : fechaIngreso.plusMonths(1);
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public String getFechaVencimientoFormateada() {
        return getFechaVencimiento().format(FORMATO_MOSTRAR);
    }

    public String getFechaVencimientoIso() {
        return getFechaVencimiento().toString();
    }

    /**
     * Calcula la cantidad exacta de días restantes desde hoy hasta la fecha de vencimiento.
     * Ejemplo: 1 = vence mañana, 7 = vence en 7 días.
     */
    public long getDiasParaVencer() {
        return java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), getFechaVencimiento());
    }

    /**
     * Determina el estado actual de la cuota mensual del cliente respecto a la fecha de hoy:
     * - "VENCIDO": si la fecha actual superó la fecha a vencer.
     * - "POR VENCER": si faltan 5 días o menos para el vencimiento.
     * - "AL DÍA": si tiene más de 5 días de vigencia.
     */
    public String getEstadoCuota() {
        LocalDate hoy = LocalDate.now();
        LocalDate venc = getFechaVencimiento();
        if (hoy.isAfter(venc)) {
            return "VENCIDO";
        }
        if (!hoy.plusDays(5).isBefore(venc)) {
            return "POR VENCER";
        }
        return "AL DÍA";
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
