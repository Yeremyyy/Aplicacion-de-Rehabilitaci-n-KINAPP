package com.example.kinapp.modelo;

/**
 * Entidad que representa una sesión de ejercicio guardada en el historial local (SQLite).
 */
public class Sesion {

    private final long id;
    private final String fecha;
    private final int repeticiones;
    private final long duracionSeg;
    private final int valoracion;

    /**
     * Construye una sesión del historial.
     *
     * @param id           Identificador de la fila en SQLite.
     * @param fecha        Fecha de la sesión con formato yyyy-MM-dd.
     * @param repeticiones Repeticiones realizadas.
     * @param duracionSeg  Duración de la sesión en segundos.
     * @param valoracion   Valoración del paciente, de 0 a 5.
     */
    public Sesion(long id, String fecha, int repeticiones, long duracionSeg, int valoracion) {
        this.id = id;
        this.fecha = fecha;
        this.repeticiones = repeticiones;
        this.duracionSeg = duracionSeg;
        this.valoracion = valoracion;
    }

    /** @return long con el identificador de la sesión. */
    public long getId() { return id; }

    /** @return String con la fecha de la sesión. */
    public String getFecha() { return fecha; }

    /** @return int con las repeticiones realizadas. */
    public int getRepeticiones() { return repeticiones; }

    /** @return long con la duración en segundos. */
    public long getDuracionSeg() { return duracionSeg; }

    /** @return int con la valoración de 0 a 5. */
    public int getValoracion() { return valoracion; }
}