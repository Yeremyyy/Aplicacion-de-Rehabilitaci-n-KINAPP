package com.example.kinapp.vista;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ProgressBar;
import android.widget.TextView;

/**
 * Conjunto de animaciones breves y reutilizables. Cada una responde a un evento concreto
 * (datos que llegan, una repetición detectada, una carga en curso) y respeta la escala de
 * animación del sistema, de modo que se omiten si el usuario las desactivó en accesibilidad.
 */
public final class Animaciones {

    private static final long DURACION_ENTRADA_MS = 320L;
    private static final long RETARDO_ESCALON_MS = 80L;
    private static final long DURACION_DATOS_MS = 700L;
    private static final float DESPLAZAMIENTO_ENTRADA_DP = 10f;

    private Animaciones() {
    }

    /**
     * Hace aparecer las vistas una tras otra con un desvanecimiento y un leve ascenso.
     * Se usa en un único momento por pantalla para guiar la mirada sin saturar la interfaz.
     *
     * @param vistas Vistas a animar, en el orden de aparición; los valores nulos se ignoran.
     */
    public static void entradaEscalonada(View... vistas) {
        long retardo = 0L;
        for (View vista : vistas) {
            if (vista == null) {
                continue;
            }
            float desplazamiento = DESPLAZAMIENTO_ENTRADA_DP * vista.getResources().getDisplayMetrics().density;
            vista.setAlpha(0f);
            vista.setTranslationY(desplazamiento);
            vista.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(retardo)
                    .setDuration(DURACION_ENTRADA_MS)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
            retardo += RETARDO_ESCALON_MS;
        }
    }

    /**
     * Anima un contador numérico desde cero hasta su valor final.
     *
     * @param destino    TextView que mostrará el número.
     * @param valorFinal Valor al que debe llegar el contador.
     * @param sufijo     Texto a continuación del número, por ejemplo "%"; puede ser vacío.
     */
    public static void contarHasta(TextView destino, int valorFinal, String sufijo) {
        if (valorFinal <= 0) {
            destino.setText(0 + sufijo);
            return;
        }
        ValueAnimator animador = ValueAnimator.ofInt(0, valorFinal);
        animador.setDuration(DURACION_DATOS_MS);
        animador.setInterpolator(new DecelerateInterpolator());
        animador.addUpdateListener(a -> destino.setText(a.getAnimatedValue() + sufijo));
        animador.start();
    }

    /**
     * Llena una barra de progreso desde cero hasta el valor indicado.
     *
     * @param barra  Barra a animar.
     * @param maximo Valor máximo de la barra; si es menor que uno se usa uno.
     * @param valor  Progreso final; se limita al máximo.
     */
    public static void rellenarProgreso(ProgressBar barra, int maximo, int valor) {
        barra.setMax(Math.max(1, maximo));
        ObjectAnimator animador = ObjectAnimator.ofInt(barra, "progress", 0, Math.min(valor, barra.getMax()));
        animador.setDuration(DURACION_DATOS_MS);
        animador.setInterpolator(new DecelerateInterpolator());
        animador.start();
    }

    /**
     * Agranda y devuelve una vista a su tamaño con un leve rebote. Confirma visualmente una acción,
     * como una repetición detectada.
     *
     * @param vista Vista a animar.
     */
    public static void pulso(View vista) {
        vista.animate()
                .scaleX(1.22f)
                .scaleY(1.22f)
                .setDuration(110L)
                .withEndAction(() -> vista.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(180L)
                        .setInterpolator(new OvershootInterpolator())
                        .start())
                .start();
    }

    /**
     * Hace latir la opacidad de una vista para indicar que su contenido aún se está cargando.
     *
     * @param vista Vista que actúa como marcador de posición.
     * @return Animador en ejecución, para detenerlo con detenerPulsoCarga().
     */
    public static ObjectAnimator iniciarPulsoCarga(View vista) {
        ObjectAnimator animador = ObjectAnimator.ofFloat(vista, "alpha", 1f, 0.35f);
        animador.setDuration(700L);
        animador.setRepeatMode(ValueAnimator.REVERSE);
        animador.setRepeatCount(ValueAnimator.INFINITE);
        animador.start();
        return animador;
    }

    /**
     * Detiene el latido de carga y devuelve la vista a su opacidad normal.
     *
     * @param animador Animador devuelto por iniciarPulsoCarga(); puede ser nulo.
     * @param vista    Vista que se estaba animando.
     */
    public static void detenerPulsoCarga(ObjectAnimator animador, View vista) {
        if (animador != null) {
            animador.cancel();
        }
        vista.setAlpha(1f);
    }
}
