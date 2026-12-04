package Run;

import Dato.EstadisticaMensual;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Calcula las estadísticas mensuales de Yguana Boxing Club a partir de las
 * tablas clientes y pagos_cuotas:
 * - Recaudación: suma de los montos de los pagos acreditados en el mes.
 * - Nuevos socios: clientes cuya fecha de ingreso cae en el mes.
 * - Socios activos / Cuotas vencidas: de los clientes ya registrados a fin de
 * mes (o a hoy, si es el mes en curso), cuántos tienen la cuota vigente y
 * cuántos no. Cada ingreso o pago cubre un mes completo desde su fecha.
 * - Rendimiento: % de socios con cuota al día.
 */
public final class EstadisticasYguana {

    private static final int MAX_MESES = 240;

    private EstadisticasYguana() {
    }

    private static final class Cli {
        final String dni;
        final LocalDate ingreso;
        final LocalDate vencimiento;

        Cli(String dni, LocalDate ingreso, LocalDate vencimiento) {
            this.dni = dni;
            this.ingreso = ingreso;
            this.vencimiento = vencimiento;
        }
    }

    private static final class Pago {
        final String dni;
        final LocalDate fecha;
        final double monto;

        Pago(String dni, LocalDate fecha, double monto) {
            this.dni = dni;
            this.fecha = fecha;
            this.monto = monto;
        }
    }

    private static LocalDate parsear(String iso) {
        if (iso == null || iso.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(iso.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static List<Cli> cargarClientes(Connection conn) throws SQLException {
        List<Cli> lista = new ArrayList<>();
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(
                        "SELECT dni, fecha_ingreso_iso, fecha_vencimiento_iso FROM clientes WHERE activo = 1")) {
            while (rs.next()) {
                LocalDate ing = parsear(rs.getString(2));
                if (ing == null) {
                    continue;
                }
                LocalDate venc = parsear(rs.getString(3));
                lista.add(new Cli(rs.getString(1), ing, venc != null ? venc : ing.plusMonths(1)));
            }
        }
        return lista;
    }

    private static List<Pago> cargarPagos(Connection conn) throws SQLException {
        List<Pago> lista = new ArrayList<>();
        try (Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery("SELECT dni_cliente, fecha_pago_iso, monto FROM pagos_cuotas")) {
            while (rs.next()) {
                LocalDate f = parsear(rs.getString(2));
                if (f != null) {
                    lista.add(new Pago(rs.getString(1), f, rs.getDouble(3)));
                }
            }
        }
        return lista;
    }

    /** Primer mes en el que hay algún ingreso o pago registrado (o el mes actual si no hay datos). */
    public static YearMonth primerPeriodoConDatos() {
        YearMonth primero = YearMonth.now();
        BaseDatosYguana.inicializar();
        try (Connection conn = BaseDatosYguana.getConnection()) {
            for (Cli c : cargarClientes(conn)) {
                YearMonth ym = YearMonth.from(c.ingreso);
                if (ym.isBefore(primero)) {
                    primero = ym;
                }
            }
            for (Pago p : cargarPagos(conn)) {
                YearMonth ym = YearMonth.from(p.fecha);
                if (ym.isBefore(primero)) {
                    primero = ym;
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al consultar el primer período de estadísticas: " + e.getMessage());
        }
        return primero;
    }

    /**
     * Devuelve las estadísticas mensuales desde {@code hasta} hacia atrás, hasta
     * {@code desde} inclusive (orden descendente: el primero es {@code hasta}).
     */
    public static List<EstadisticaMensual> calcular(YearMonth desde, YearMonth hasta) {
        List<EstadisticaMensual> resultado = new ArrayList<>();
        BaseDatosYguana.inicializar();

        List<Cli> clientes;
        List<Pago> pagos;
        try (Connection conn = BaseDatosYguana.getConnection()) {
            clientes = cargarClientes(conn);
            pagos = cargarPagos(conn);
        } catch (SQLException e) {
            System.err.println("Error al calcular estadísticas: " + e.getMessage());
            return resultado;
        }

        Map<String, List<LocalDate>> pagosPorDni = new HashMap<>();
        for (Pago p : pagos) {
            pagosPorDni.computeIfAbsent(p.dni, k -> new ArrayList<>()).add(p.fecha);
        }

        YearMonth actual = YearMonth.now();
        LocalDate hoy = LocalDate.now();
        int generados = 0;
        for (YearMonth m = hasta; !m.isBefore(desde) && generados < MAX_MESES; m = m.minusMonths(1), generados++) {
            boolean esMesActual = m.equals(actual);
            LocalDate corte = esMesActual ? hoy : m.atEndOfMonth();

            double recaudacion = 0;
            for (Pago p : pagos) {
                if (YearMonth.from(p.fecha).equals(m)) {
                    recaudacion += p.monto;
                }
            }

            int nuevos = 0;
            int activos = 0;
            int vencidas = 0;
            for (Cli c : clientes) {
                if (YearMonth.from(c.ingreso).equals(m)) {
                    nuevos++;
                }
                if (c.ingreso.isAfter(corte)) {
                    continue; // todavía no era socio en ese mes
                }
                boolean alDia;
                if (esMesActual) {
                    alDia = !c.vencimiento.isBefore(hoy);
                } else if (m.isAfter(actual)) {
                    alDia = !c.vencimiento.isBefore(corte) || cubiertoEn(corte, c.ingreso, pagosPorDni.get(c.dni));
                } else {
                    alDia = cubiertoEn(corte, c.ingreso, pagosPorDni.get(c.dni));
                }
                if (alDia) {
                    activos++;
                } else {
                    vencidas++;
                }
            }
            resultado.add(new EstadisticaMensual(m, recaudacion, activos, nuevos, vencidas));
        }
        return resultado;
    }

    /** Cada ingreso o pago mantiene la cuota vigente hasta un mes después de su fecha. */
    private static boolean cubiertoEn(LocalDate corte, LocalDate ingreso, List<LocalDate> pagos) {
        if (!ingreso.isAfter(corte) && !corte.isAfter(ingreso.plusMonths(1))) {
            return true;
        }
        if (pagos != null) {
            for (LocalDate p : pagos) {
                if (!p.isAfter(corte) && !corte.isAfter(p.plusMonths(1))) {
                    return true;
                }
            }
        }
        return false;
    }
}
