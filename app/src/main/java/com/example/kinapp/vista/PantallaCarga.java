package com.example.kinapp.vista;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.kinapp.R;
import com.google.android.material.progressindicator.CircularProgressIndicator;

/**
 * Pantalla de carga a pantalla completa con el logo de KINAPP. Se superpone a la Activity mientras
 * se restaura la sesión, evitando que el usuario vea una pantalla en blanco o el formulario de
 * inicio de sesión por un instante. Al ocultarse se desvanece y se retira de la jerarquía de vistas.
 */
public final class PantallaCarga {

    private static final long DURACION_SALIDA_MS = 240L;

    private final Activity actividad;
    private final FrameLayout capa;
    private boolean visible = false;

    /**
     * Construye la capa de carga con logo, nombre, lema e indicador circular.
     *
     * @param actividad Activity sobre la que se mostrará la capa.
     */
    public PantallaCarga(Activity actividad) {
        this.actividad = actividad;
        capa = new FrameLayout(actividad);
        capa.setBackgroundColor(ColoresTema.resolver(actividad, android.R.attr.colorBackground, Color.WHITE));
        capa.setClickable(true);
        capa.setFocusable(true);
        capa.setElevation(dp(64));

        LinearLayout columna = new LinearLayout(actividad);
        columna.setOrientation(LinearLayout.VERTICAL);
        columna.setGravity(Gravity.CENTER_HORIZONTAL);

        ImageView logo = new ImageView(actividad);
        logo.setImageResource(R.drawable.kinapp_app_icon);
        logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        columna.addView(logo, new LinearLayout.LayoutParams(dp(96), dp(96)));

        TextView titulo = crearTexto(actividad.getString(R.string.titulo_login).trim(), 28, Typeface.BOLD,
                com.google.android.material.R.attr.colorOnSurface);
        columna.addView(titulo, parametrosConMargen(16));

        TextView lema = crearTexto(actividad.getString(R.string.subtitulo_login), 14, Typeface.NORMAL,
                com.google.android.material.R.attr.colorOnSurfaceVariant);
        columna.addView(lema, parametrosConMargen(4));

        CircularProgressIndicator indicador = new CircularProgressIndicator(actividad);
        indicador.setIndeterminate(true);
        columna.addView(indicador, parametrosConMargen(32));

        capa.addView(columna, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
    }

    /**
     * Muestra la capa sobre el contenido de la Activity. Si ya está visible no hace nada.
     */
    public void mostrar() {
        if (visible) {
            return;
        }
        ViewGroup contenido = actividad.findViewById(android.R.id.content);
        capa.setAlpha(1f);
        contenido.addView(capa, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        visible = true;
    }

    /**
     * Desvanece la capa y la retira de la jerarquía de vistas. Si no está visible no hace nada.
     */
    public void ocultar() {
        if (!visible) {
            return;
        }
        visible = false;
        capa.animate().alpha(0f).setDuration(DURACION_SALIDA_MS).withEndAction(() -> {
            ViewGroup padre = (ViewGroup) capa.getParent();
            if (padre != null) {
                padre.removeView(capa);
            }
        }).start();
    }

    /**
     * Crea un TextView centrado con el tamaño, estilo y color de tema indicados.
     *
     * @param texto         Contenido a mostrar.
     * @param tamanoSp      Tamaño de letra en sp.
     * @param estilo        Estilo tipográfico de Typeface (NORMAL o BOLD).
     * @param atributoColor Atributo de color del tema que se aplicará al texto.
     * @return TextView configurado.
     */
    private TextView crearTexto(String texto, int tamanoSp, int estilo, int atributoColor) {
        TextView vista = new TextView(actividad);
        vista.setText(texto);
        vista.setTextSize(TypedValue.COMPLEX_UNIT_SP, tamanoSp);
        vista.setTypeface(Typeface.DEFAULT, estilo);
        vista.setTextColor(ColoresTema.resolver(actividad, atributoColor, Color.DKGRAY));
        vista.setGravity(Gravity.CENTER);
        return vista;
    }

    /**
     * Crea parámetros de diseño que separan una vista de la anterior con un margen superior.
     *
     * @param margenSuperiorDp Margen superior en dp.
     * @return Parámetros de diseño para el contenedor vertical.
     */
    private LinearLayout.LayoutParams parametrosConMargen(int margenSuperiorDp) {
        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parametros.topMargin = dp(margenSuperiorDp);
        return parametros;
    }

    /**
     * Convierte dp a píxeles según la densidad de la pantalla.
     *
     * @param valor Medida en dp.
     * @return Medida en píxeles.
     */
    private int dp(int valor) {
        return Math.round(valor * actividad.getResources().getDisplayMetrics().density);
    }
}
