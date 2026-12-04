package com.example.kinapp;

import android.app.Application;

import com.google.firebase.database.FirebaseDatabase;

/**
 * Clase Application de KINAPP. Se ejecuta una sola vez al crear el proceso, antes que cualquier
 * Activity, por lo que es el lugar correcto para configurar Firebase Realtime Database.
 * Aquí se activa la persistencia en disco: las escrituras pendientes sobreviven al cierre de la app
 * y los datos ya consultados quedan disponibles sin conexión.
 */
public class KinappApplication extends Application {

    /**
     * Activa la persistencia local de Realtime Database. Debe invocarse antes de cualquier otro uso
     * de la base de datos y una única vez por proceso.
     */
    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseDatabase.getInstance().setPersistenceEnabled(true);
    }
}
