package Dato;

import java.time.YearMonth;

/**
 * Resumen estadístico de un mes de Yguana Boxing Club (una fila de la tabla de
 * Estadísticas y, para el mes elegido, las 4 tarjetas superiores).
 */
public class EstadisticaMensual {

    private final YearMonth periodo;
    private final double recaudacion;
    private final int sociosActivos;
    private final int nuevosSocios;
    private final int cuotasVencidas;

    public EstadisticaMensual(YearMonth periodo, double recaudacion, int sociosActivos,
            int nuevosSocios, int cuotasVencidas) {
        this.periodo = periodo;
        this.recaudacion = recaudacion;
        this.sociosActivos = sociosActivos;
        this.nuevosSocios = nuevosSocios;
        this.cuotasVencidas = cuotasVencidas;
    }

    public YearMonth getPeriodo() {
        return periodo;
    }

    public double getRecaudacion() {
        return recaudacion;
    }

    public int getSociosActivos() {
        return sociosActivos;
    }

    public int getNuevosSocios() {
        return nuevosSocios;
    }

    public int getCuotasVencidas() {
        return cuotasVencidas;
    }

    /**
     * Rendimiento = porcentaje de socios registrados que tienen la cuota al día
     * (activos / (activos + vencidas)). Devuelve -1 si todavía no había socios.
     */
    public int getRendimiento() {
        int total = sociosActivos + cuotasVencidas;
        if (total == 0) {
            return -1;
        }
        return (int) Math.round(100.0 * sociosActivos / total);
    }
}
