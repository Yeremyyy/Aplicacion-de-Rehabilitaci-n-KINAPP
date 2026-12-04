package com.example.kinapp.vista;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.google.android.material.progressindicator.LinearProgressIndicator;

/**
 * Barra de progreso indeterminada que se superpone en el borde superior de una pantalla mientras
 * se espera una operación de red o de base de datos. Se agrega por código al contenedor raíz de la
 * Activity, por lo que no requiere modificar el XML de cada pantalla.
 */
public final class IndicadorCarga {

    private final LinearProgressIndicator barra;

    /**
     * Crea el indicador y lo deja oculto sobre el contenido de la Activity.
     * Debe construirse después de setContentView().
     *
     * @param actividad Activity que mostrará el indicador.
     */
    public IndicadorCarga(Activity actividad) {
        ViewGroup contenido = actividad.findViewById(android.R.id.content);
        barra = new LinearProgressIndicator(actividad);
        barra.setIndeterminate(true);
        barra.setVisibilityAfterHide(View.GONE);
        barra.setVisibility(View.GONE);
        FrameLayout.LayoutParams parametros = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP);
        contenido.addView(barra, parametros);
    }

    /**
     * Muestra la barra con su animación de entrada.
     */
    public void mostrar() {
        barra.show();
    }

    /**
     * Oculta la barra con su animación de salida.
     */
    public void ocultar() {
        barra.hide();
    }
}
