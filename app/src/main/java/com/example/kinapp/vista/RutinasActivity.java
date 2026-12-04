package com.example.kinapp.vista;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kinapp.R;
import com.example.kinapp.controlador.RutinaAdapter;
import com.example.kinapp.controlador.RutinaController;
import com.example.kinapp.controlador.UsuarioController;
import com.example.kinapp.modelo.RutinaAsignada;
import com.example.kinapp.modelo.Usuario;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.database.ValueEventListener;

/**
 * Pantalla con todas las rutinas que el especialista asignó al paciente, pendientes y
 * completadas. La lista se actualiza en tiempo real mediante un ValueEventListener de Firebase.
 * Tocar una rutina pendiente inicia la calibración y la sesión guiada de esa rutina.
 */
public class RutinasActivity extends ActividadAutenticada implements RutinaAdapter.OnRutinaListener {

    private RutinaAdapter adaptador;
    private TextView txtVacio;
    private IndicadorCarga indicador;
    private ValueEventListener oyenteHistorial;
    private String pacienteUid;

    /**
     * Enlaza las vistas, prepara la lista y configura la navegación inferior.
     * Si no hay sesión activa no hace nada: la clase base restaura la sesión o vuelve al login.
     *
     * @param savedInstanceState Estado guardado de la Activity, o null en la primera creación.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Usuario usuario = UsuarioController.getUsuarioActual();
        if (usuario == null) {
            return;
        }
        pacienteUid = usuario.getUid();
        setContentView(R.layout.activity_rutinas);

        RecyclerView lista = findViewById(R.id.recycler_rutinas);
        txtVacio = findViewById(R.id.txt_rutinas_vacio);
        BottomNavigationView barra = findViewById(R.id.barra_navegacion_rutinas);

        adaptador = new RutinaAdapter(this);
        lista.setLayoutManager(new LinearLayoutManager(this));
        lista.setAdapter(adaptador);
        indicador = new IndicadorCarga(this);
        NavegacionInferior.configurar(this, barra, R.id.nav_rutinas);
    }

    /**
     * Comienza a escuchar el historial de rutinas del paciente y muestra el indicador de carga
     * hasta recibir la primera respuesta.
     */
    @Override
    protected void onStart() {
        super.onStart();
        if (pacienteUid == null) {
            return;
        }
        indicador.mostrar();
        oyenteHistorial = RutinaController.escucharHistorial(pacienteUid, rutinas -> {
            indicador.ocultar();
            adaptador.setRutinas(rutinas);
            txtVacio.setVisibility(rutinas.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    /**
     * Deja de escuchar Firebase mientras la pantalla no es visible para no consumir datos ni
     * mantener referencias a una pantalla detenida.
     */
    @Override
    protected void onStop() {
        if (oyenteHistorial != null) {
            RutinaController.dejarDeEscuchar(pacienteUid, oyenteHistorial);
            oyenteHistorial = null;
        }
        super.onStop();
    }

    /**
     * Reacciona al toque sobre una rutina: si está pendiente inicia la calibración del sensor
     * con la meta y el identificador de esa rutina; si ya se completó informa al paciente.
     *
     * @param rutina Rutina asignada que el usuario tocó.
     */
    @Override
    public void onRutinaSeleccionada(RutinaAsignada rutina) {
        if (!rutina.esPendiente()) {
            Toast.makeText(this, "Esta rutina ya está completada", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, CalibracionSensorActivity.class);
        intent.putExtra(RutinaAsignada.EXTRA_META, rutina.getRepeticiones());
        intent.putExtra(RutinaAsignada.EXTRA_RUTINA_ID, rutina.getId());
        startActivity(intent);
    }
}
