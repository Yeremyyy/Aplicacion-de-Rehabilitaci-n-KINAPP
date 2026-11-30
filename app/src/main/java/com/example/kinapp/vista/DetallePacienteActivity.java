package com.example.kinapp.vista;

import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.example.kinapp.R;
import com.example.kinapp.controlador.EspecialistaController;
import com.example.kinapp.controlador.RutinaController;
import com.example.kinapp.controlador.UsuarioController;
import com.example.kinapp.modelo.Usuario;
import com.google.firebase.database.ValueEventListener;
import android.content.Intent;

import java.util.Locale;

/**
 * Pantalla de detalle de un paciente para el especialista. Muestra en tiempo real la adherencia
 * del paciente y su rutina pendiente mediante ValueEventListener, y permite asignarle una nueva
 * rutina de sentadillas con la cantidad de repeticiones que el especialista elija.
 */
public class DetallePacienteActivity extends ActividadAutenticada {

    /** Clave del Intent con el identificador del paciente. */
    public static final String EXTRA_PACIENTE_ID = "paciente_id";

    /** Clave del Intent con el nombre del paciente. */
    public static final String EXTRA_PACIENTE_NOMBRE = "paciente_nombre";

    private String pacienteId;
    private String pacienteNombre;
    private TextView txtSesiones;
    private TextView txtUltima;
    private TextView txtCorrecciones;
    private TextView txtRutina;
    private EditText etRepeticiones;
    private Button btnAsignar;
    private ValueEventListener oyenteResumen;
    private ValueEventListener oyenteRutina;

    /**
     * Inicializa la pantalla con los datos del paciente recibido por Intent y configura los botones.
     *
     * @param savedInstanceState Estado guardado previo de la actividad.
     * @throws android.view.InflateException Si falla la carga del layout XML.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (UsuarioController.getUsuarioActual() == null) {
            return;
        }

        pacienteId = getIntent().getStringExtra(EXTRA_PACIENTE_ID);
        pacienteNombre = getIntent().getStringExtra(EXTRA_PACIENTE_NOMBRE);
        if (pacienteId == null) {
            finish();
            return;
        }

        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_detalle_paciente);

        txtSesiones = findViewById(R.id.txt_detalle_sesiones);
        txtUltima = findViewById(R.id.txt_detalle_ultima);
        txtCorrecciones = findViewById(R.id.txt_detalle_correcciones);
        txtRutina = findViewById(R.id.txt_detalle_rutina);
        etRepeticiones = findViewById(R.id.et_detalle_repeticiones);
        btnAsignar = findViewById(R.id.btn_asignar_rutina);

        ((TextView) findViewById(R.id.txt_nombre_paciente_detalle)).setText(pacienteNombre);
        findViewById(R.id.btn_volver_detalle).setOnClickListener(v -> finish());
        btnAsignar.setOnClickListener(v -> asignarRutina());
        findViewById(R.id.btn_chat_paciente).setOnClickListener(v -> {
            Intent intent = new Intent(this, ChatActivity.class);
            intent.putExtra(ChatActivity.EXTRA_PACIENTE_ID, pacienteId);
            intent.putExtra(ChatActivity.EXTRA_ESPECIALISTA_ID, UsuarioController.getUsuarioActual().getUid());
            intent.putExtra(ChatActivity.EXTRA_TITULO, pacienteNombre);
            startActivity(intent);
        });
    }

    /**
     * Comienza a escuchar en tiempo real la adherencia y la rutina pendiente del paciente.
     */
    @Override
    protected void onStart() {
        super.onStart();
        if (pacienteId == null || txtSesiones == null) {
            return;
        }

        oyenteResumen = RutinaController.escucharResumenSesiones(pacienteId, (total, ultimaFecha, promedio) -> {
            txtSesiones.setText(String.valueOf(total));
            txtUltima.setText(total == 0 ? "Sin sesiones" : formatearFecha(ultimaFecha));
            txtCorrecciones.setText(total == 0 ? "-" : String.format(Locale.US, "%.1f", promedio));
        });

        oyenteRutina = RutinaController.escucharRutinaActiva(pacienteId, rutina ->
                txtRutina.setText(rutina != null
                        ? "Pendiente: " + rutina.getRepeticiones() + " repeticiones de " + rutina.getEjercicio()
                        : "Sin rutina pendiente"));
    }

    /**
     * Libera los escuchadores de Realtime Database al salir de la pantalla.
     */
    @Override
    protected void onStop() {
        super.onStop();
        if (pacienteId == null) {
            return;
        }
        if (oyenteResumen != null) {
            RutinaController.dejarDeEscucharSesiones(pacienteId, oyenteResumen);
            oyenteResumen = null;
        }
        if (oyenteRutina != null) {
            RutinaController.dejarDeEscuchar(pacienteId, oyenteRutina);
            oyenteRutina = null;
        }
    }

    /**
     * Valida las repeticiones ingresadas y asigna al paciente una nueva rutina de sentadillas.
     */
    private void asignarRutina() {
        Usuario especialista = UsuarioController.getUsuarioActual();
        if (especialista == null) {
            return;
        }

        int repeticiones;
        try {
            repeticiones = Integer.parseInt(etRepeticiones.getText().toString().trim());
        } catch (NumberFormatException e) {
            repeticiones = 0;
        }

        if (repeticiones < 1 || repeticiones > 100) {
            Toast.makeText(this, "Ingresa un número de repeticiones entre 1 y 100", Toast.LENGTH_SHORT).show();
            return;
        }

        btnAsignar.setEnabled(false);
        EspecialistaController.asignarRutina(especialista.getUid(), pacienteId, repeticiones, exito -> {
            btnAsignar.setEnabled(true);
            if (exito) {
                etRepeticiones.setText("");
                Toast.makeText(DetallePacienteActivity.this, "Rutina asignada a " + pacienteNombre,
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(DetallePacienteActivity.this, "No se pudo asignar la rutina",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Convierte una fecha yyyy-MM-dd al formato dd/MM/yyyy para mostrarla.
     *
     * @param fecha Fecha almacenada en Realtime Database.
     * @return String con la fecha formateada, o la original si no tiene el formato esperado.
     */
    private static String formatearFecha(String fecha) {
        if (fecha != null && fecha.length() == 10) {
            return fecha.substring(8, 10) + "/" + fecha.substring(5, 7) + "/" + fecha.substring(0, 4);
        }
        return fecha != null ? fecha : "";
    }
}