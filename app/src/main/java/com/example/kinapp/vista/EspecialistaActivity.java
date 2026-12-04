package com.example.kinapp.vista;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kinapp.R;
import com.example.kinapp.controlador.EspecialistaController;
import com.example.kinapp.controlador.UsuarioController;
import com.example.kinapp.modelo.Usuario;
import com.example.kinapp.modelo.UsuarioResumen;
import com.google.firebase.database.ValueEventListener;

/**
 * Pantalla principal del especialista. Muestra en tiempo real los pacientes que lo eligieron
 * como su especialista, mediante un ValueEventListener sobre Firebase Realtime Database, y
 * permite cerrar la sesión.
 */
public class EspecialistaActivity extends ActividadAutenticada implements PacienteAdapter.OnPacienteListener {

    private PacienteAdapter adaptador;
    private TextView txtVacio;
    private ValueEventListener oyentePacientes;
    private IndicadorCarga indicador;

    /**
     * Inicializa la lista de pacientes, el saludo y el botón de cierre de sesión. Si el usuario
     * no es un especialista, lo redirige al panel de paciente.
     *
     * @param savedInstanceState Estado guardado previo de la actividad.
     * @throws android.view.InflateException Si falla la carga del layout XML.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Usuario usuario = UsuarioController.getUsuarioActual();
        if (usuario == null) {
            return;
        }
        if (!usuario.esEspecialista()) {
            startActivity(new Intent(this, PanelActivity.class));
            finish();
            return;
        }

        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_especialista);
        indicador = new IndicadorCarga(this);

        txtVacio = findViewById(R.id.txt_pacientes_vacio);
        TextView txtNombre = findViewById(R.id.txt_nombre_especialista);
        txtNombre.setText("Hola, " + usuario.getNombre());

        RecyclerView lista = findViewById(R.id.lista_pacientes);
        lista.setLayoutManager(new LinearLayoutManager(this));
        adaptador = new PacienteAdapter(this);
        lista.setAdapter(adaptador);

        findViewById(R.id.btn_cerrar_sesion_especialista).setOnClickListener(v -> cerrarSesion());
    }

    /**
     * Comienza a escuchar en tiempo real la lista de pacientes vinculados al especialista.
     */
    @Override
    protected void onStart() {
        super.onStart();
        Usuario usuario = UsuarioController.getUsuarioActual();
        if (adaptador == null || usuario == null) {
            return;
        }
        indicador.mostrar();
        oyentePacientes = EspecialistaController.escucharPacientes(usuario.getUid(), lista -> {
            indicador.ocultar();
            adaptador.setPacientes(lista);
            txtVacio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    /**
     * Libera el escuchador de Realtime Database al salir de la pantalla para evitar fugas
     * y consumo innecesario de datos.
     */
    @Override
    protected void onStop() {
        super.onStop();
        Usuario usuario = UsuarioController.getUsuarioActual();
        if (usuario != null && oyentePacientes != null) {
            EspecialistaController.dejarDeEscucharPacientes(usuario.getUid(), oyentePacientes);
            oyentePacientes = null;
        }
    }

    /**
     * Abre el detalle del paciente seleccionado.
     *
     * @param paciente Paciente seleccionado.
     */
    @Override
    public void onPacienteSeleccionado(UsuarioResumen paciente) {
        Intent intent = new Intent(this, DetallePacienteActivity.class);
        intent.putExtra(DetallePacienteActivity.EXTRA_PACIENTE_ID, paciente.getUid());
        intent.putExtra(DetallePacienteActivity.EXTRA_PACIENTE_NOMBRE, paciente.getNombre());
        startActivity(intent);
    }

    /**
     * Cierra la sesión de Firebase y vuelve al inicio de sesión descartando las demás pantallas.
     */
    private void cerrarSesion() {
        Usuario usuario = UsuarioController.getUsuarioActual();
        if (usuario != null && oyentePacientes != null) {
            EspecialistaController.dejarDeEscucharPacientes(usuario.getUid(), oyentePacientes);
            oyentePacientes = null;
        }
        UsuarioController.cerrarSesion();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}