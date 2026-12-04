package com.example.kinapp.controlador;

import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.util.Log;

import com.example.kinapp.modelo.RutinaContract.RutinaEntry;
import com.example.kinapp.modelo.Usuario;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Calcula las estadísticas de progreso del paciente a partir del historial guardado en SQLite.
 * Todas las consultas usan argumentos parametrizados (selectionArgs) para prevenir inyección SQL
 * y se ejecutan en un hilo secundario; los resultados se entregan en el hilo principal.
 */
public class ProgresoController {

    private static final String TAG = "ProgresoController";
    private static final String FORMATO_FECHA = "yyyy-MM-dd";
    private static final String FORMATO_MES = "yyyy-MM-";
    private static final int PASO_META = 50;
    private static final int LIMITE_DIAS_RACHA = 366;

    /**
     * Callback que recibe un resultado numérico entero.
     */
    public interface OnIntCallback {
        /**
         * Se invoca en el hilo principal con el valor calculado.
         *
         * @param valor Resultado de la consulta; cero si no hay datos.
         */
        void onResult(int valor);
    }

    /**
     * Callback que recibe un conjunto de fechas con formato yyyy-MM-dd.
     */
    public interface OnFechasCallback {
        /**
         * Se invoca en el hilo principal con las fechas encontradas.
         *
         * @param fechas Fechas con al menos una sesión; vacío si no hay datos.
         */
        void onFechas(Set<String> fechas);
    }

    /**
     * Consulta que se ejecuta en segundo plano sobre una base de datos abierta.
     *
     * @param <T> Tipo del resultado de la consulta.
     */
    private interface Consulta<T> {
        /**
         * Ejecuta la consulta.
         *
         * @param db     Base de datos de solo lectura.
         * @param correo Correo del paciente cuyas sesiones se consultan.
         * @return Resultado calculado.
         */
        T ejecutar(SQLiteDatabase db, String correo);
    }

    /**
     * Receptor del resultado de una consulta ya terminada.
     *
     * @param <T> Tipo del resultado entregado.
     */
    private interface Entrega<T> {
        /**
         * Recibe el resultado en el hilo principal.
         *
         * @param valor Resultado de la consulta.
         */
        void entregar(T valor);
    }

    /**
     * Calcula la siguiente meta de repeticiones: el próximo múltiplo de 50 por encima del total.
     * Así la barra de avance siempre tiene un objetivo cercano y se reinicia al superarlo.
     *
     * @param repeticionesTotales Repeticiones acumuladas por el paciente.
     * @return Meta de repeticiones que debe mostrar la barra de avance.
     */
    public static int calcularSiguienteMeta(int repeticionesTotales) {
        return (repeticionesTotales / PASO_META + 1) * PASO_META;
    }

    /**
     * Cuenta todas las sesiones guardadas del paciente.
     *
     * @param context  Contexto usado para abrir la base de datos.
     * @param callback Recibe la cantidad de sesiones.
     */
    public static void obtenerSesionesTotales(Context context, OnIntCallback callback) {
        consultar(context, 0,
                (db, correo) -> (int) DatabaseUtils.queryNumEntries(db, RutinaEntry.TABLE_NAME,
                        RutinaEntry.COLUMN_CORREO + " = ?", new String[]{correo}),
                callback::onResult);
    }

    /**
     * Suma las repeticiones realizadas en todas las sesiones del paciente.
     *
     * @param context  Contexto usado para abrir la base de datos.
     * @param callback Recibe el total de repeticiones.
     */
    public static void obtenerRepeticionesTotales(Context context, OnIntCallback callback) {
        consultar(context, 0, (db, correo) -> {
            String sql = "SELECT COALESCE(SUM(" + RutinaEntry.COLUMN_REPETICIONES + "), 0) FROM "
                    + RutinaEntry.TABLE_NAME + " WHERE " + RutinaEntry.COLUMN_CORREO + " = ?";
            try (Cursor cursor = db.rawQuery(sql, new String[]{correo})) {
                return cursor.moveToFirst() ? cursor.getInt(0) : 0;
            }
        }, callback::onResult);
    }

    /**
     * Calcula la racha de días consecutivos con al menos una sesión. La racha sigue vigente si
     * el paciente entrenó hoy o ayer; si el último entrenamiento fue antes, vale cero.
     *
     * @param context  Contexto usado para abrir la base de datos.
     * @param callback Recibe la cantidad de días consecutivos.
     */
    public static void obtenerDiasDeRacha(Context context, OnIntCallback callback) {
        consultar(context, 0, (db, correo) -> {
            SimpleDateFormat formato = new SimpleDateFormat(FORMATO_FECHA, Locale.US);
            Calendar esperado = Calendar.getInstance();
            String fechaEsperada = formato.format(esperado.getTime());
            boolean primero = true;
            int racha = 0;
            try (Cursor cursor = db.query(true, RutinaEntry.TABLE_NAME,
                    new String[]{RutinaEntry.COLUMN_FECHA},
                    RutinaEntry.COLUMN_CORREO + " = ?", new String[]{correo},
                    null, null, RutinaEntry.COLUMN_FECHA + " DESC", String.valueOf(LIMITE_DIAS_RACHA))) {
                while (cursor.moveToNext()) {
                    String fecha = cursor.getString(0);
                    if (primero && !fecha.equals(fechaEsperada)) {
                        esperado.add(Calendar.DAY_OF_YEAR, -1);
                        fechaEsperada = formato.format(esperado.getTime());
                    }
                    primero = false;
                    if (!fecha.equals(fechaEsperada)) {
                        break;
                    }
                    racha++;
                    esperado.add(Calendar.DAY_OF_YEAR, -1);
                    fechaEsperada = formato.format(esperado.getTime());
                }
            }
            return racha;
        }, callback::onResult);
    }

    /**
     * Calcula la adherencia del mes en curso: días con sesión dividido por los días transcurridos
     * del mes (hoy incluido), expresado en porcentaje y limitado a 100.
     *
     * @param context  Contexto usado para abrir la base de datos.
     * @param callback Recibe el porcentaje de adherencia.
     */
    public static void obtenerPorcentajeAdherenciaMensual(Context context, OnIntCallback callback) {
        consultar(context, 0, (db, correo) -> {
            Calendar hoy = Calendar.getInstance();
            String prefijo = new SimpleDateFormat(FORMATO_MES, Locale.US).format(hoy.getTime()) + "%";
            long diasConSesion = contarDiasDistintos(db, correo, prefijo);
            int diasTranscurridos = hoy.get(Calendar.DAY_OF_MONTH);
            return Math.min(100, (int) (diasConSesion * 100 / diasTranscurridos));
        }, callback::onResult);
    }

    /**
     * Obtiene las fechas del mes en curso en que el paciente realizó al menos una sesión.
     *
     * @param context  Contexto usado para abrir la base de datos.
     * @param callback Recibe el conjunto de fechas con formato yyyy-MM-dd.
     */
    public static void obtenerFechasDelMes(Context context, OnFechasCallback callback) {
        ProgresoController.<Set<String>>consultar(context, new HashSet<String>(), (db, correo) -> {
            Set<String> fechas = new HashSet<>();
            String prefijo = new SimpleDateFormat(FORMATO_MES, Locale.US).format(Calendar.getInstance().getTime()) + "%";
            try (Cursor cursor = db.query(true, RutinaEntry.TABLE_NAME,
                    new String[]{RutinaEntry.COLUMN_FECHA},
                    RutinaEntry.COLUMN_CORREO + " = ? AND " + RutinaEntry.COLUMN_FECHA + " LIKE ?",
                    new String[]{correo, prefijo}, null, null, null, null)) {
                while (cursor.moveToNext()) {
                    fechas.add(cursor.getString(0));
                }
            }
            return fechas;
        }, callback::onFechas);
    }

    /**
     * Cuenta los días distintos con sesión cuya fecha coincide con un patrón LIKE.
     *
     * @param db      Base de datos abierta.
     * @param correo  Correo del paciente.
     * @param prefijo Patrón LIKE de la fecha, por ejemplo "2026-12-%".
     * @return Cantidad de días distintos con al menos una sesión.
     */
    private static long contarDiasDistintos(SQLiteDatabase db, String correo, String prefijo) {
        String sql = "SELECT COUNT(DISTINCT " + RutinaEntry.COLUMN_FECHA + ") FROM " + RutinaEntry.TABLE_NAME
                + " WHERE " + RutinaEntry.COLUMN_CORREO + " = ? AND " + RutinaEntry.COLUMN_FECHA + " LIKE ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{correo, prefijo})) {
            return cursor.moveToFirst() ? cursor.getLong(0) : 0L;
        }
    }

    /**
     * Ejecuta una consulta en el hilo de disco y entrega el resultado en el hilo principal.
     * Si no hay un usuario con sesión activa entrega de inmediato el valor por defecto.
     *
     * @param context     Contexto usado para abrir la base de datos.
     * @param porDefecto  Valor a entregar cuando no hay usuario o la consulta falla.
     * @param consulta    Consulta a ejecutar sobre la base de datos.
     * @param entrega     Receptor del resultado.
     * @param <T>         Tipo del resultado.
     */
    private static <T> void consultar(Context context, T porDefecto, Consulta<T> consulta, Entrega<T> entrega) {
        Usuario usuario = UsuarioController.getUsuarioActual();
        if (usuario == null || usuario.getCorreo() == null) {
            entrega.entregar(porDefecto);
            return;
        }
        Context contextoApp = context.getApplicationContext();
        String correo = usuario.getCorreo();
        AppExecutors.getInstance().diskIO().execute(() -> {
            T calculado = porDefecto;
            SQLiteDatabase db = new DatabaseHelper(contextoApp).getReadableDatabase();
            try {
                calculado = consulta.ejecutar(db, correo);
            } catch (SQLiteException e) {
                Log.e(TAG, "No se pudo consultar el historial", e);
            } finally {
                db.close();
            }
            final T resultado = calculado;
            AppExecutors.getInstance().mainThread().execute(() -> entrega.entregar(resultado));
        });
    }
}
