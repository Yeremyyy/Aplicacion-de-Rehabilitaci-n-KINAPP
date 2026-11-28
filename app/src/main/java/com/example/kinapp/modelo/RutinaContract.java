package com.example.kinapp.modelo;

import android.provider.BaseColumns;

/**
 * Clase contrato para la tabla de historial de rutinas en SQLite.
 * Almacena de forma centralizada y segura en constantes estáticas los nombres de la tabla
 * y sus columnas para evitar errores de inyección SQL o tipeo.
 */
public final class RutinaContract {

    private RutinaContract() {}

    /**
     * Define la estructura de la tabla 'historial_rutinas'.
     * Implementa BaseColumns para heredar automáticamente el campo _ID obligatorio en Android.
     */
    public static class RutinaEntry implements BaseColumns {
        public static final String TABLE_NAME = "historial_rutinas";
        public static final String COLUMN_CORREO = "correo";
        public static final String COLUMN_FECHA = "fecha";
        public static final String COLUMN_TIPO = "tipo";
        /** Columna con la cantidad de repeticiones realizadas en la sesión. */
        public static final String COLUMN_REPETICIONES = "repeticiones";

        /** Columna con la duración de la sesión en segundos. */
        public static final String COLUMN_DURACION = "duracion_seg";

        /** Columna con la valoración del paciente, de 0 a 5 estrellas. */
        public static final String COLUMN_VALORACION = "valoracion";
    }
}