package com.example.kinapp.vista;

import android.content.Intent;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.kinapp.R;
import java.util.Locale;
import android.view.WindowManager;
import com.example.kinapp.controlador.RutinaController;
import com.example.kinapp.controlador.SesionController;
import com.example.kinapp.controlador.UsuarioController;
import com.example.kinapp.modelo.RutinaAsignada;
import com.example.kinapp.modelo.Usuario;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Actividad encargada de mostrar el resumen analítico y las métricas de la rutina finalizada.
 * Al confirmar, guarda la sesión en SQLite (historial local) y la sincroniza con Firebase
 * Realtime Database, marcando como completada la rutina asignada cuando corresponde.
 */
public class ResumenRutinaActivity extends AppCompatActivity {

    /** Clave del extra con la duración de la rutina, en segundos. */
    public static final String EXTRA_DURACION = "duracion_seg";

    /** Clave del extra con las repeticiones completadas. */
    public static final String EXTRA_REPETICIONES = "repeticiones";

    /** Clave del extra con la cantidad de correcciones de postura emitidas. */
    public static final String EXTRA_CORRECCIONES = "correcciones";

    private ImageView btnCerrar;
    private Button btnFinalizarGuardar;
    private TextView txtTiempo;
    private TextView txtEjercicios;
    private TextView txtPrecision;
    private TextView txtReporte;
    private TextView txtTitulo;
    private TextView txtSubtitulo;
    private ImageView imgExito;
    private IndicadorCarga indicador;

    /**
     * Inicializa los componentes visuales, aplica insets de sistema y configura
     * los eventos de interacción para cerrar o guardar la rutina completada.
     *
     * @param savedInstanceState Estado guardado previo de la actividad.
     * @throws android.view.InflateException Si falla la carga del layout XML.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_resumen_rutina);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.header_resumen), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, v.getPaddingBottom());
            return insets;
        });

        btnCerrar = findViewById(R.id.btn_cerrar_resumen);
        btnFinalizarGuardar = findViewById(R.id.btn_finalizar_guardar);
        txtTiempo = findViewById(R.id.txt_resumen_tiempo);
        txtEjercicios = findViewById(R.id.txt_resumen_ejercicios);
        txtPrecision = findViewById(R.id.txt_resumen_precision);
        txtReporte = findViewById(R.id.txt_reporte_ia);
        txtTitulo = findViewById(R.id.txt_resumen_titulo);
        txtSubtitulo = findViewById(R.id.txt_resumen_subtitulo);
        imgExito = findViewById(R.id.img_exito);
        indicador = new IndicadorCarga(this);

        long duracionSeg = getIntent().getLongExtra(EXTRA_DURACION, 0);
        int repeticiones = getIntent().getIntExtra(EXTRA_REPETICIONES, 0);
        int correcciones = getIntent().getIntExtra(EXTRA_CORRECCIONES, 0);
        int meta = getIntent().getIntExtra(RutinaAsignada.EXTRA_META, RutinaAsignada.REPETICIONES_POR_DEFECTO);
        String rutinaId = getIntent().getStringExtra(RutinaAsignada.EXTRA_RUTINA_ID);
        int precision = Math.max(0, 100 - correcciones * 10);

        txtTiempo.setText(String.format(Locale.US, "%02d:%02d", duracionSeg / 60, duracionSeg % 60));
        txtPrecision.setText(precision + "%");
        txtEjercicios.setText(repeticiones + " / " + meta);
        txtReporte.setText(correcciones == 0
                ? "Completaste las " + meta + " sentadillas sin correcciones de profundidad. ¡Sigue así!"
                : "Completaste las " + meta + " sentadillas. El sistema te pidió bajar más la cadera "
                + correcciones + (correcciones == 1 ? " vez" : " veces")
                + ". Intenta flexionar más las rodillas en la próxima rutina.");
        txtTitulo.setText(correcciones == 0 ? "¡Excelente trabajo!" : "¡Rutina completada!");
        txtSubtitulo.setText("Hiciste " + repeticiones + " de " + meta
                + " sentadillas. Guarda la sesión para sumarla a tu progreso.");

        Drawable icono = imgExito.getDrawable();
        if (icono instanceof Animatable) {
            ((Animatable) icono).start();
        }

        btnCerrar.setOnClickListener(v -> confirmarSalida());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmarSalida();
            }
        });

        btnFinalizarGuardar.setOnClickListener(v -> {
            btnFinalizarGuardar.setEnabled(false);
            indicador.mostrar();
            SesionController.guardarSesion(this, repeticiones, duracionSeg, guardado -> {
                indicador.ocultar();
                if (guardado) {
                    Usuario usuario = UsuarioController.getUsuarioActual();
                    if (usuario != null) {
                        RutinaController.guardarSesionNube(usuario.getUid(), rutinaId, repeticiones, meta,
                                duracionSeg, correcciones, null);
                        if (rutinaId != null) {
                            RutinaController.completarRutina(usuario.getUid(), rutinaId, null);
                        }
                    }
                    Toast.makeText(ResumenRutinaActivity.this, "Progreso guardado correctamente", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(ResumenRutinaActivity.this, ProgresoActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish();
                } else {
                    btnFinalizarGuardar.setEnabled(true);
                    Toast.makeText(ResumenRutinaActivity.this, "Error al guardar el progreso", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    /**
     * Pide confirmación antes de salir, porque la sesión solo se guarda al pulsar el botón
     * principal; salir antes la descarta.
     */
    private void confirmarSalida() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("¿Salir sin guardar?")
                .setMessage("Esta sesión no se sumará a tu historial ni a tu progreso.")
                .setPositiveButton("Salir", (dialogo, cual) -> finish())
                .setNegativeButton("Seguir aquí", null)
                .show();
    }
}