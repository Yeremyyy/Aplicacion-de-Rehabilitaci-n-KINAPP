package com.example.kinapp.vista;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.kinapp.controlador.UsuarioController;

/**
 * Actividad base de las pantallas que requieren una sesión iniciada. Si Android recrea el proceso
 * y se pierde el usuario en memoria, intenta restaurarlo desde Firebase y recrea la pantalla;
 * si no hay una sesión válida, envía al usuario al inicio de sesión.
 */
public abstract class ActividadAutenticada extends AppCompatActivity {

    /**
     * Comprueba que exista un usuario en memoria y, si no, inicia su restauración.
     *
     * @param savedInstanceState Estado guardado previo de la actividad.
     */
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (UsuarioController.getUsuarioActual() == null) {
            UsuarioController.restaurarSesion(exito -> {
                if (exito) {
                    recreate();
                } else {
                    irAlLogin();
                }
            });
        }
    }

    /**
     * Abre el inicio de sesión descartando el resto de pantallas.
     */
    private void irAlLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}