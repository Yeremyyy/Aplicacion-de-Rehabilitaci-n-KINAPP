package com.example.kinapp.controlador;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.kinapp.modelo.RutinaContract.RutinaEntry;
import com.example.kinapp.modelo.Sesion;
import com.example.kinapp.modelo.Usuario;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Controlador del historial local de sesiones. Implementa las cuatro operaciones CRUD sobre la
 * tabla historial_rutinas de SQLite usando consultas parametrizadas y ejecutándolas en segundo
 * plano para no bloquear el hilo principal.
 */
public class SesionController {

    /**
     * Callback para operaciones cuyo resultado es solo éxito o fracaso.
     */
    public interface OnResultCallback {
        void onResult(boolean success);
    }

    /**
     * Callback que entrega la lista de sesiones leída de la base de datos.
     */
    public interface OnListaCallback {
        void onLista(List<Sesion> sesiones);
    }

    /**
     * CREAR. Inserta una sesión completada para el usuario con sesión activa.
     *
     * @param context      Contexto de la pantalla que invoca la operación.
     * @param repeticiones Repeticiones realizadas.
     * @param duracionSeg  Duración de la sesión en segundos.
     * @param callback     Callback con el resultado de la inserción.
     */
    public static void guardarSesion(Context context, int repeticiones, long duracionSeg,
                                     OnResultCallback callback) {
        Usuario usuario = UsuarioController.getUsuarioActual();
        if (usuario == null) {
            callback.onResult(false);
            return;
        }

        Context contextoApp = context.getApplicationContext();
        String fecha = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

        AppExecutors.getInstance().diskIO().execute(() -> {
            DatabaseHelper dbHelper = new DatabaseHelper(contextoApp);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            ContentValues valores = new ContentValues();
            valores.put(RutinaEntry.COLUMN_CORREO, usuario.getCorreo());
            valores.put(RutinaEntry.COLUMN_FECHA, fecha);
            valores.put(RutinaEntry.COLUMN_TIPO, "Sentadillas");
            valores.put(RutinaEntry.COLUMN_REPETICIONES, repeticiones);
            valores.put(RutinaEntry.COLUMN_DURACION, duracionSeg);
            valores.put(RutinaEntry.COLUMN_VALORACION, 0);

            long id = db.insert(RutinaEntry.TABLE_NAME, null, valores);
            db.close();

            AppExecutors.getInstance().mainThread().execute(() -> callback.onResult(id != -1));
        });
    }

    /**
     * LEER. Obtiene las sesiones del usuario con sesión activa, de la más reciente a la más antigua.
     *
     * @param context  Contexto de la pantalla que invoca la operación.
     * @param callback Callback que recibe la lista de sesiones.
     */
    public static void listarSesiones(Context context, OnListaCallback callback) {
        Usuario usuario = UsuarioController.getUsuarioActual();
        if (usuario == null) {
            callback.onLista(new ArrayList<>());
            return;
        }

        Context contextoApp = context.getApplicationContext();

        AppExecutors.getInstance().diskIO().execute(() -> {
            DatabaseHelper dbHelper = new DatabaseHelper(contextoApp);
            SQLiteDatabase db = dbHelper.getReadableDatabase();

            String[] columnas = {
                    RutinaEntry._ID,
                    RutinaEntry.COLUMN_FECHA,
                    RutinaEntry.COLUMN_REPETICIONES,
                    RutinaEntry.COLUMN_DURACION,
                    RutinaEntry.COLUMN_VALORACION
            };
            String seleccion = RutinaEntry.COLUMN_CORREO + " = ?";
            String[] argumentos = {usuario.getCorreo()};

            Cursor cursor = db.query(RutinaEntry.TABLE_NAME, columnas, seleccion, argumentos,
                    null, null, RutinaEntry._ID + " DESC");

            List<Sesion> sesiones = new ArrayList<>();
            while (cursor.moveToNext()) {
                sesiones.add(new Sesion(
                        cursor.getLong(cursor.getColumnIndexOrThrow(RutinaEntry._ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(RutinaEntry.COLUMN_FECHA)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(RutinaEntry.COLUMN_REPETICIONES)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(RutinaEntry.COLUMN_DURACION)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(RutinaEntry.COLUMN_VALORACION))));
            }
            cursor.close();
            db.close();

            AppExecutors.getInstance().mainThread().execute(() -> callback.onLista(sesiones));
        });
    }

    /**
     * ACTUALIZAR. Cambia la valoración de una sesión del usuario con sesión activa.
     *
     * @param context    Contexto de la pantalla que invoca la operación.
     * @param id         Identificador de la sesión a modificar.
     * @param valoracion Nueva valoración, de 0 a 5.
     * @param callback   Callback con el resultado de la actualización.
     */
    public static void actualizarValoracion(Context context, long id, int valoracion,
                                            OnResultCallback callback) {
        Usuario usuario = UsuarioController.getUsuarioActual();
        if (usuario == null) {
            callback.onResult(false);
            return;
        }

        Context contextoApp = context.getApplicationContext();

        AppExecutors.getInstance().diskIO().execute(() -> {
            DatabaseHelper dbHelper = new DatabaseHelper(contextoApp);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            ContentValues valores = new ContentValues();
            valores.put(RutinaEntry.COLUMN_VALORACION, valoracion);

            String seleccion = RutinaEntry._ID + " = ? AND " + RutinaEntry.COLUMN_CORREO + " = ?";
            String[] argumentos = {String.valueOf(id), usuario.getCorreo()};

            int filas = db.update(RutinaEntry.TABLE_NAME, valores, seleccion, argumentos);
            db.close();

            AppExecutors.getInstance().mainThread().execute(() -> callback.onResult(filas > 0));
        });
    }

    /**
     * ELIMINAR. Borra una sesión del usuario con sesión activa.
     *
     * @param context  Contexto de la pantalla que invoca la operación.
     * @param id       Identificador de la sesión a eliminar.
     * @param callback Callback con el resultado de la eliminación.
     */
    public static void eliminarSesion(Context context, long id, OnResultCallback callback) {
        Usuario usuario = UsuarioController.getUsuarioActual();
        if (usuario == null) {
            callback.onResult(false);
            return;
        }

        Context contextoApp = context.getApplicationContext();

        AppExecutors.getInstance().diskIO().execute(() -> {
            DatabaseHelper dbHelper = new DatabaseHelper(contextoApp);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            String seleccion = RutinaEntry._ID + " = ? AND " + RutinaEntry.COLUMN_CORREO + " = ?";
            String[] argumentos = {String.valueOf(id), usuario.getCorreo()};

            int filas = db.delete(RutinaEntry.TABLE_NAME, seleccion, argumentos);
            db.close();

            AppExecutors.getInstance().mainThread().execute(() -> callback.onResult(filas > 0));
        });
    }
}