package com.example.kinapp.vista;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.content.Intent;
import java.util.ArrayList;
import java.util.List;

import com.example.kinapp.R;
import com.example.kinapp.controlador.SesionController;
import com.example.kinapp.controlador.UsuarioController;
import com.example.kinapp.modelo.Sesion;

/**
 * Pantalla "Mis sesiones". Muestra el historial local de sesiones guardado en SQLite y permite
 * valorar cada sesión (actualizar) y eliminarla, completando las cuatro operaciones CRUD.
 */
public class SesionesActivity extends ActividadAutenticada implements SesionAdapter.OnSesionListener {

    private SesionAdapter adaptador;
    private TextView txtVacio;
    private List<Sesion> sesionesActuales = new ArrayList<>();
    private IndicadorCarga indicador;

    /**
     * Inicializa la lista, el botón de volver y el mensaje de lista vacía.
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
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_sesiones);
        indicador = new IndicadorCarga(this);

        txtVacio = findViewById(R.id.txt_sesiones_vacio);
        RecyclerView lista = findViewById(R.id.lista_sesiones);
        lista.setLayoutManager(new LinearLayoutManager(this));
        adaptador = new SesionAdapter(this);
        lista.setAdapter(adaptador);

        findViewById(R.id.btn_volver_sesiones).setOnClickListener(v -> finish());
        findViewById(R.id.btn_compartir_sesiones).setOnClickListener(v -> compartirProgreso());
    }

    /**
     * Recarga el historial cada vez que la pantalla vuelve a primer plano.
     */
    @Override
    protected void onResume() {
        super.onResume();
        if (adaptador != null) {
            cargarSesiones();
        }
    }

    /**
     * Lee las sesiones desde SQLite en segundo plano y actualiza la lista y el mensaje de vacío.
     */
    private void cargarSesiones() {
        indicador.mostrar();
        SesionController.listarSesiones(this, sesiones -> {
            indicador.ocultar();
            sesionesActuales = sesiones;
            adaptador.setSesiones(sesiones);
            txtVacio.setVisibility(sesiones.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    /**
     * Guarda la nueva valoración que el paciente asignó a una sesión.
     *
     * @param sesion     Sesión valorada.
     * @param valoracion Valoración de 0 a 5.
     */
    @Override
    public void onValoracionCambiada(Sesion sesion, int valoracion) {
        SesionController.actualizarValoracion(this, sesion.getId(), valoracion, exito -> {
            if (!exito) {
                Toast.makeText(SesionesActivity.this, "No se pudo guardar la valoración", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Pide confirmación y elimina una sesión del historial.
     *
     * @param sesion Sesión que el paciente desea eliminar.
     */
    @Override
    public void onEliminar(Sesion sesion) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar sesión")
                .setMessage("¿Quieres eliminar la sesión del " + sesion.getFecha() + "? Esta acción no se puede deshacer.")
                .setPositiveButton("Eliminar", (dialogo, which) ->
                        SesionController.eliminarSesion(SesionesActivity.this, sesion.getId(), exito -> {
                            if (exito) {
                                cargarSesiones();
                            } else {
                                Toast.makeText(SesionesActivity.this, "No se pudo eliminar la sesión", Toast.LENGTH_SHORT).show();
                            }
                        }))
                .setNegativeButton("Cancelar", (dialogo, which) -> dialogo.cancel())
                .show();
    }
    /**
     * Comparte un resumen del progreso con otra aplicación mediante un Intent implícito
     * (ACTION_SEND), que abre el selector de apps del sistema.
     */
    private void compartirProgreso() {
        if (sesionesActuales.isEmpty()) {
            Toast.makeText(this, "Aún no tienes sesiones para compartir", Toast.LENGTH_SHORT).show();
            return;
        }

        int totalRepeticiones = 0;
        for (Sesion sesion : sesionesActuales) {
            totalRepeticiones += sesion.getRepeticiones();
        }

        String resumen = "Mi progreso en KinApp: " + sesionesActuales.size() + " sesiones completadas, "
                + totalRepeticiones + " sentadillas en total. Última sesión: "
                + sesionesActuales.get(0).getFecha() + ".";

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, "Mi progreso en KinApp");
        intent.putExtra(Intent.EXTRA_TEXT, resumen);
        startActivity(Intent.createChooser(intent, "Compartir mi progreso"));
    }
}