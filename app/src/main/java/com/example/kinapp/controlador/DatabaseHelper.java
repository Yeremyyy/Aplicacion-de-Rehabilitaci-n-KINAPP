package com.example.kinapp.controlador;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.kinapp.modelo.RutinaContract.RutinaEntry;

/**
 * Gestiona la creación y actualización de la base de datos local SQLite de KINAPP.
 * La base guarda únicamente el historial de sesiones del paciente en el dispositivo; las cuentas
 * de usuario y sus credenciales las administra Firebase Authentication.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    /** Versión del esquema. Debe aumentarse cada vez que cambie la estructura de las tablas. */
    public static final int DATABASE_VERSION = 5;

    /** Nombre del archivo de la base de datos en el almacenamiento interno de la app. */
    public static final String DATABASE_NAME = "KinApp.db";

    private static final String TABLA_USUARIOS_OBSOLETA = "usuarios";

    private static final String SQL_CREATE_HISTORIAL =
            "CREATE TABLE IF NOT EXISTS " + RutinaEntry.TABLE_NAME + " (" +
                    RutinaEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    RutinaEntry.COLUMN_CORREO + " TEXT, " +
                    RutinaEntry.COLUMN_FECHA + " TEXT, " +
                    RutinaEntry.COLUMN_TIPO + " TEXT, " +
                    RutinaEntry.COLUMN_REPETICIONES + " INTEGER DEFAULT 0, " +
                    RutinaEntry.COLUMN_DURACION + " INTEGER DEFAULT 0, " +
                    RutinaEntry.COLUMN_VALORACION + " INTEGER DEFAULT 0)";

    private static final String SQL_DELETE_HISTORIAL =
            "DROP TABLE IF EXISTS " + RutinaEntry.TABLE_NAME;

    /**
     * Construye el ayudante de base de datos. La base se crea o se abre de forma diferida,
     * la primera vez que se pide una instancia escribible o de solo lectura.
     *
     * @param context Contexto de la aplicación o de la Activity que usará la base de datos.
     */
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /**
     * Se ejecuta cuando la base de datos se crea por primera vez. Crea la tabla del historial.
     *
     * @param db Base de datos recién creada.
     */
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_HISTORIAL);
    }

    /**
     * Migra la base de datos a la versión nueva conservando el historial del usuario.
     * Antes de la versión 4 la estructura del historial era incompatible y se recrea; desde la
     * versión 5 se elimina la tabla de usuarios, que ya no se utiliza porque la autenticación
     * pasó a Firebase.
     *
     * @param db         Base de datos que se está actualizando.
     * @param oldVersion Versión del esquema instalada en el dispositivo.
     * @param newVersion Versión del esquema que exige esta versión de la app.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 4) {
            db.execSQL(SQL_DELETE_HISTORIAL);
            db.execSQL(SQL_CREATE_HISTORIAL);
        }
        if (oldVersion < 5) {
            db.execSQL("DROP TABLE IF EXISTS " + TABLA_USUARIOS_OBSOLETA);
        }
    }
}
