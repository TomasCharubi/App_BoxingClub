package Dato;

/**
 *
 * @author tomas
 */
public class Cliente {

    private String instructor;
    private String nombre;
    private String celular;
    private int horario;
    private int monto;
    private Fecha fec;
    private int clave;

    public Cliente(String instructor, String nombre, String celular, int horario, int monto, Fecha fec, int clave) {
        this.instructor = instructor;
        this.nombre = nombre;
        this.celular = celular;
        this.horario = horario;
        this.monto = monto;
        this.fec = fec;
        this.clave = clave;
    }

    public String getInstructor() {
        return instructor;
    }

    public void setInstructor(String instructor) {
        this.instructor = instructor;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCelular() {
        return celular;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public void setCelular(String celular) {
        this.celular = celular;
    }

    public int getHorario() {
        return horario;
    }

    public void setHorario(int horario) {
        this.horario = horario;
    }

    public int getMonto() {
        return monto;
    }

    public void setMonto(int monto) {
        this.monto = monto;
    }

    public Fecha getFec() {
        return fec;
    }

    public void setFec(Fecha fec) {
        this.fec = fec;
    }

    public int getClave() {
        return clave;
    }

    public String mostrar() {
        String instructor_ = instructor;
        String monto_ = Integer.toString(monto);
        String fec_año = Integer.toString(fec.getAño());
        String fec_mes = Integer.toString(fec.getMes());
        String fec_dia = Integer.toString(fec.getDia());
        return (nombre + "   " + monto_ + "   " + fec_dia + "-" + fec_año + "-" + fec_mes + "   " + instructor_);
    }

    public boolean esMayoroIgualQue(int ele) {
        if (clave >= ele) {
            return true;
        } else {
            return false;
        }
    }

    public boolean esIgualQue(int ele) {
        return clave == ele;
    }

    public boolean esMayoroIgualQue2(Cliente ele) {
        if (clave >= ele.clave) {
            return true;
        } else {
            return false;
        }
    }

    public boolean esIgualQue2(Cliente ele) {
        return clave == ele.clave;
    }

}
