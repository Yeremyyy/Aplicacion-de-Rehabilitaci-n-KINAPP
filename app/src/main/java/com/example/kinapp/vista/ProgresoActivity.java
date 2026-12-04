package com.example.kinapp.vista;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.example.kinapp.R;
import com.example.kinapp.controlador.ProgresoController;
import com.example.kinapp.controlador.UsuarioController;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Set;

/**
 * Pantalla de progreso del paciente. Muestra la adherencia del mes, la racha de días
 * consecutivos, las sesiones totales, un calendario real del mes en curso y la barra de avance
 * hacia la siguiente meta de sentadillas. Todos los datos provienen del historial en SQLite.
 */
public class ProgresoActivity extends ActividadAutenticada {

    private static final int TOTAL_CONSULTAS = 5;
    private static final int COLUMNAS_CALENDARIO = 7;

    private TextView txtAdherencia;
    private TextView txtRacha;
    private TextView txtSesiones;
    private TextView txtMesActual;
    private TextView txtProgresoSentadillas;
    private ProgressBar pbSentadillas;
    private GridLayout gridCalendario;
    private IndicadorCarga indicador;
    private int consultasPendientes;
    private boolean inicializada = false;

    /**
     * Enlaza las vistas, configura la navegación y crea el indicador de carga.
     * Si no hay sesión activa no hace nada: la clase base restaura la sesión o vuelve al login.
     *
     * @param savedInstanceState Estado guardado de la Activity, o null en la primera creación.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (UsuarioController.getUsuarioActual() == null) {
            return;
        }
        setContentView(R.layout.activity_progreso);

        txtAdherencia = findViewById(R.id.txt_adherencia_val);
        txtRacha = findViewById(R.id.txt_racha_val);
        txtSesiones = findViewById(R.id.txt_sesiones_val);
        txtMesActual = findViewById(R.id.txt_mes_actual);
        txtProgresoSentadillas = findViewById(R.id.txt_progreso_sentadillas);
        pbSentadillas = findViewById(R.id.pb_sentadillas);
        gridCalendario = findViewById(R.id.grid_calendario);
        ImageView btnVolver = findViewById(R.id.btn_volver_progreso);
        BottomNavigationView barra = findViewById(R.id.barra_navegacion_progreso);

        indicador = new IndicadorCarga(this);
        btnVolver.setOnClickListener(v -> NavegacionInferior.abrir(this, PanelActivity.class));
        NavegacionInferior.configurar(this, barra, R.id.nav_progreso);
        inicializada = true;
    }

    /**
     * Recarga las estadísticas cada vez que la pantalla vuelve a ser visible, de modo que una
     * sesión recién guardada se refleje de inmediato.
     */
    @Override
    protected void onStart() {
        super.onStart();
        if (inicializada) {
            cargarEstadisticas();
        }
    }

    /**
     * Lanza las cinco consultas del historial y muestra el indicador de carga hasta que todas
     * hayan respondido. Cada resultado se anima al llegar.
     */
    private void cargarEstadisticas() {
        txtMesActual.setText(nombreDelMes());
        consultasPendientes = TOTAL_CONSULTAS;
        indicador.mostrar();

        ProgresoController.obtenerSesionesTotales(this, total -> {
            Animaciones.contarHasta(txtSesiones, total, "");
            terminarConsulta();
        });
        ProgresoController.obtenerDiasDeRacha(this, racha -> {
            Animaciones.contarHasta(txtRacha, racha, "");
            terminarConsulta();
        });
        ProgresoController.obtenerPorcentajeAdherenciaMensual(this, porcentaje -> {
            Animaciones.contarHasta(txtAdherencia, porcentaje, "%");
            terminarConsulta();
        });
        ProgresoController.obtenerRepeticionesTotales(this, repeticiones -> {
            int meta = ProgresoController.calcularSiguienteMeta(repeticiones);
            txtProgresoSentadillas.setText(repeticiones + "/" + meta);
            Animaciones.rellenarProgreso(pbSentadillas, meta, repeticiones);
            terminarConsulta();
        });
        ProgresoController.obtenerFechasDelMes(this, fechas -> {
            construirCalendario(fechas);
            terminarConsulta();
        });
    }

    /**
     * Descuenta una consulta terminada y oculta el indicador cuando ya no queda ninguna.
     */
    private void terminarConsulta() {
        consultasPendientes--;
        if (consultasPendientes <= 0) {
            indicador.ocultar();
        }
    }

    /**
     * Da formato al mes y año actuales en español, con la primera letra en mayúscula.
     *
     * @return Texto como "Diciembre 2026".
     */
    private String nombreDelMes() {
        Locale espanol = Locale.forLanguageTag("es-CL");
        String texto = new SimpleDateFormat("MMMM yyyy", espanol).format(new Date());
        return texto.substring(0, 1).toUpperCase(espanol) + texto.substring(1);
    }

    /**
     * Dibuja el calendario del mes en curso comenzando en lunes. Los días con sesión se rellenan,
     * el día de hoy se resalta con un contorno y los días omitidos (posteriores a la primera
     * sesión del mes y anteriores a hoy) se muestran atenuados.
     *
     * @param fechasConSesion Fechas del mes con al menos una sesión, con formato yyyy-MM-dd.
     */
    private void construirCalendario(Set<String> fechasConSesion) {
        gridCalendario.removeAllViews();
        gridCalendario.setColumnCount(COLUMNAS_CALENDARIO);
        int colorTexto = ColoresTema.resolver(this, com.google.android.material.R.attr.colorOnSurface, Color.DKGRAY);
        int colorSobrePrimario = ColoresTema.resolver(this, com.google.android.material.R.attr.colorOnPrimary, Color.WHITE);

        String[] iniciales = {"L", "M", "M", "J", "V", "S", "D"};
        for (String inicial : iniciales) {
            gridCalendario.addView(crearCelda(inicial, colorTexto, 0, true));
        }

        Calendar hoy = Calendar.getInstance();
        int diaHoy = hoy.get(Calendar.DAY_OF_MONTH);
        int diasDelMes = hoy.getActualMaximum(Calendar.DAY_OF_MONTH);
        Calendar primerDia = (Calendar) hoy.clone();
        primerDia.set(Calendar.DAY_OF_MONTH, 1);
        int desplazamiento = (primerDia.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        String prefijo = new SimpleDateFormat("yyyy-MM-", Locale.US).format(hoy.getTime());

        int primerDiaConSesion = diasDelMes + 1;
        for (int dia = 1; dia <= diasDelMes; dia++) {
            if (fechasConSesion.contains(prefijo + String.format(Locale.US, "%02d", dia))) {
                primerDiaConSesion = dia;
                break;
            }
        }

        for (int i = 0; i < desplazamiento; i++) {
            gridCalendario.addView(crearCelda("", colorTexto, 0, false));
        }
        for (int dia = 1; dia <= diasDelMes; dia++) {
            boolean completado = fechasConSesion.contains(prefijo + String.format(Locale.US, "%02d", dia));
            int fondo = 0;
            int color = colorTexto;
            if (completado) {
                fondo = R.drawable.bg_dia_completado;
                color = colorSobrePrimario;
            } else if (dia == diaHoy) {
                fondo = R.drawable.bg_dia_hoy;
            } else if (dia < diaHoy && dia > primerDiaConSesion) {
                fondo = R.drawable.bg_dia_omitido;
            }
            gridCalendario.addView(crearCelda(String.valueOf(dia), color, fondo, false));
        }
    }

    /**
     * Crea una celda del calendario centrada en su columna.
     *
     * @param texto         Texto de la celda: inicial del día de la semana o número del día.
     * @param colorTexto    Color del texto.
     * @param recursoFondo  Drawable de fondo, o 0 si la celda no lleva fondo.
     * @param esCabecera    true si es una celda de encabezado con la inicial del día.
     * @return Vista lista para agregarse a la grilla.
     */
    private TextView crearCelda(String texto, int colorTexto, int recursoFondo, boolean esCabecera) {
        TextView celda = new TextView(this);
        celda.setText(texto);
        celda.setGravity(Gravity.CENTER);
        celda.setTextSize(esCabecera ? 11 : 12);
        celda.setTextColor(colorTexto);
        if (esCabecera) {
            celda.setAlpha(0.6f);
        }
        if (recursoFondo != 0) {
            celda.setBackgroundResource(recursoFondo);
        }
        GridLayout.LayoutParams parametros = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
        parametros.width = dp(34);
        parametros.height = dp(34);
        parametros.setGravity(Gravity.CENTER);
        parametros.setMargins(dp(2), dp(2), dp(2), dp(2));
        celda.setLayoutParams(parametros);
        return celda;
    }

    /**
     * Convierte dp a píxeles según la densidad de la pantalla.
     *
     * @param valor Medida en dp.
     * @return Medida en píxeles.
     */
    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }
}
