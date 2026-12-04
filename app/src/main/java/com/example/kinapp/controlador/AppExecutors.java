package com.example.kinapp.controlador;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Proporciona los hilos de ejecución de la aplicación para evitar bloqueos de la interfaz (ANR).
 * Reúne tres ejecutores: uno secuencial para el acceso a disco (SQLite), un pequeño grupo de hilos
 * para operaciones de red o bloqueantes (por ejemplo, la geocodificación) y el hilo principal
 * para devolver los resultados a la interfaz.
 */
public class AppExecutors {

    private static final int HILOS_RED = 3;

    private static AppExecutors instancia;

    private final Executor diskIO;
    private final Executor networkIO;
    private final Executor mainThread;

    /**
     * Construye el ejecutor de disco, el de red y el ejecutor del hilo principal.
     */
    private AppExecutors() {
        this.diskIO = Executors.newSingleThreadExecutor();
        this.networkIO = Executors.newFixedThreadPool(HILOS_RED);
        this.mainThread = new MainThreadExecutor();
    }

    /**
     * Obtiene la instancia única de la clase (patrón Singleton) de forma segura entre hilos.
     *
     * @return Instancia compartida de AppExecutors.
     */
    public static synchronized AppExecutors getInstance() {
        if (instancia == null) {
            instancia = new AppExecutors();
        }
        return instancia;
    }

    /**
     * Ejecutor secuencial para operaciones de disco como las consultas a SQLite.
     * Al ser de un solo hilo, las lecturas y escrituras se ejecutan en orden.
     *
     * @return Ejecutor de un solo hilo en segundo plano.
     */
    public Executor diskIO() {
        return diskIO;
    }

    /**
     * Ejecutor para operaciones bloqueantes de red que no deben retrasar el acceso a disco.
     *
     * @return Ejecutor con un grupo fijo de hilos en segundo plano.
     */
    public Executor networkIO() {
        return networkIO;
    }

    /**
     * Ejecutor que publica tareas en el hilo principal, el único autorizado a modificar la interfaz.
     *
     * @return Ejecutor asociado al Looper principal.
     */
    public Executor mainThread() {
        return mainThread;
    }

    /**
     * Ejecutor que entrega cada tarea al hilo principal mediante un Handler.
     */
    private static class MainThreadExecutor implements Executor {
        private final Handler manejadorPrincipal = new Handler(Looper.getMainLooper());

        /**
         * Publica la tarea en la cola del hilo principal.
         *
         * @param comando Tarea a ejecutar en el hilo principal.
         */
        @Override
        public void execute(@NonNull Runnable comando) {
            manejadorPrincipal.post(comando);
        }
    }
}
