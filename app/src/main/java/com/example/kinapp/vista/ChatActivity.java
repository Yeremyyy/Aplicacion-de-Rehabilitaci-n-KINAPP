package com.example.kinapp.vista;

import android.os.Bundle;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kinapp.R;
import com.example.kinapp.controlador.ChatController;
import com.example.kinapp.controlador.UsuarioController;
import com.example.kinapp.modelo.Usuario;
import com.google.firebase.database.ChildEventListener;

/**
 * Pantalla de conversación entre un paciente y su especialista. Los mensajes se reciben en
 * tiempo real con un ChildEventListener sobre Firebase Realtime Database y se envían con claves
 * generadas por push().getKey(). Hay una sala distinta por cada pareja paciente-especialista.
 */
public class ChatActivity extends ActividadAutenticada {

    /** Clave del Intent con el identificador del paciente dueño de la sala. */
    public static final String EXTRA_PACIENTE_ID = "chat_paciente_id";

    /** Clave del Intent con el identificador del especialista de la sala. */
    public static final String EXTRA_ESPECIALISTA_ID = "chat_especialista_id";

    /** Clave del Intent con el título que se muestra en la cabecera. */
    public static final String EXTRA_TITULO = "chat_titulo";

    private String pacienteId;
    private String especialistaId;
    private MensajeAdapter adaptador;
    private RecyclerView lista;
    private EditText etMensaje;
    private ChildEventListener oyente;

    /**
     * Inicializa la lista de mensajes, el campo de texto y los botones.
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

        pacienteId = getIntent().getStringExtra(EXTRA_PACIENTE_ID);
        especialistaId = getIntent().getStringExtra(EXTRA_ESPECIALISTA_ID);
        if (pacienteId == null || especialistaId == null) {
            finish();
            return;
        }

        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_chat);

        ((TextView) findViewById(R.id.txt_titulo_chat)).setText(getIntent().getStringExtra(EXTRA_TITULO));
        etMensaje = findViewById(R.id.et_mensaje);

        LinearLayoutManager disposicion = new LinearLayoutManager(this);
        disposicion.setStackFromEnd(true);
        lista = findViewById(R.id.lista_mensajes);
        lista.setLayoutManager(disposicion);
        adaptador = new MensajeAdapter(usuario.getUid());
        lista.setAdapter(adaptador);

        findViewById(R.id.btn_volver_chat).setOnClickListener(v -> finish());
        findViewById(R.id.btn_enviar).setOnClickListener(v -> enviarMensaje());
    }

    /**
     * Comienza a recibir en tiempo real los mensajes de la sala.
     */
    @Override
    protected void onStart() {
        super.onStart();
        if (pacienteId == null || especialistaId == null || adaptador == null) {
            return;
        }
        adaptador.limpiar();
        oyente = ChatController.escucharMensajes(pacienteId, especialistaId, mensaje -> {
            adaptador.agregar(mensaje);
            lista.scrollToPosition(adaptador.getItemCount() - 1);
        });
    }

    /**
     * Libera el escuchador de Realtime Database al salir de la pantalla.
     */
    @Override
    protected void onStop() {
        super.onStop();
        if (pacienteId != null && especialistaId != null && oyente != null) {
            ChatController.dejarDeEscuchar(pacienteId, especialistaId, oyente);
            oyente = null;
        }
    }

    /**
     * Valida el texto escrito y lo envía a la sala. El campo se vacía al instante; si el envío
     * falla se avisa al usuario.
     */
    private void enviarMensaje() {
        Usuario usuario = UsuarioController.getUsuarioActual();
        String texto = etMensaje.getText().toString().trim();
        if (usuario == null || texto.isEmpty()) {
            return;
        }
        etMensaje.setText("");
        ChatController.enviarMensaje(pacienteId, especialistaId, usuario.getUid(), texto, exito -> {
            if (!exito) {
                Toast.makeText(ChatActivity.this, "No se pudo enviar el mensaje", Toast.LENGTH_SHORT).show();
            }
        });
    }
}