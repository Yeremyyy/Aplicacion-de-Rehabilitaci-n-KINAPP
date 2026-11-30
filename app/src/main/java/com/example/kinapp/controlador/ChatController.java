package com.example.kinapp.controlador;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.kinapp.modelo.Mensaje;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;

import java.util.HashMap;
import java.util.Map;

/**
 * Controlador del chat entre paciente y especialista. Cada pareja paciente-especialista tiene su
 * propia sala en "chats/{pacienteUid}/{especialistaUid}/mensajes", de modo que al cambiar de
 * especialista la conversación no se mezcla. Los mensajes se reciben en tiempo real con un
 * ChildEventListener.
 */
public class ChatController {

    private static final String NODO_CHATS = "chats";
    private static final String NODO_MENSAJES = "mensajes";

    /**
     * Callback que recibe cada mensaje nuevo de la sala, en orden cronológico.
     */
    public interface OnMensajeListener {
        void onMensaje(Mensaje mensaje);
    }

    /**
     * Callback que informa si el envío de un mensaje terminó con éxito.
     */
    public interface OnResultCallback {
        void onResult(boolean success);
    }

    /**
     * Registra un ChildEventListener que entrega los mensajes existentes y los nuevos de una sala.
     * Debe liberarse con {@link #dejarDeEscuchar}.
     *
     * @param pacienteUid     Identificador del paciente de la sala.
     * @param especialistaUid Identificador del especialista de la sala.
     * @param oyente          Callback que recibe cada mensaje.
     * @return El escuchador registrado, necesario para liberarlo después.
     */
    public static ChildEventListener escucharMensajes(String pacienteUid, String especialistaUid,
                                                      OnMensajeListener oyente) {
        ChildEventListener escuchador = new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, @Nullable String anterior) {
                String autorId = snapshot.child("autorId").getValue(String.class);
                String texto = snapshot.child("texto").getValue(String.class);
                Long enviadoEn = snapshot.child("enviadoEn").getValue(Long.class);
                if (autorId != null && texto != null) {
                    oyente.onMensaje(new Mensaje(snapshot.getKey(), autorId, texto,
                            enviadoEn != null ? enviadoEn : 0L));
                }
            }

            /** No se usa: los mensajes son inmutables. */
            @Override
            public void onChildChanged(@NonNull DataSnapshot snapshot, @Nullable String anterior) {
            }

            /** No se usa: los mensajes no se eliminan. */
            @Override
            public void onChildRemoved(@NonNull DataSnapshot snapshot) {
            }

            /** No se usa: el orden lo define la clave del mensaje. */
            @Override
            public void onChildMoved(@NonNull DataSnapshot snapshot, @Nullable String anterior) {
            }

            /** No se usa: ante un rechazo de permisos simplemente no llegan mensajes. */
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        referenciaMensajes(pacienteUid, especialistaUid).addChildEventListener(escuchador);
        return escuchador;
    }

    /**
     * Elimina un escuchador registrado con {@link #escucharMensajes}.
     *
     * @param pacienteUid     Identificador del paciente de la sala.
     * @param especialistaUid Identificador del especialista de la sala.
     * @param escuchador      Escuchador devuelto al registrarlo.
     */
    public static void dejarDeEscuchar(String pacienteUid, String especialistaUid,
                                       ChildEventListener escuchador) {
        referenciaMensajes(pacienteUid, especialistaUid).removeEventListener(escuchador);
    }

    /**
     * Envía un mensaje a una sala con clave generada por push().getKey().
     *
     * @param pacienteUid     Identificador del paciente de la sala.
     * @param especialistaUid Identificador del especialista de la sala.
     * @param autorUid        Identificador de quien escribe (paciente o especialista).
     * @param texto           Contenido del mensaje.
     * @param callback        Callback con el resultado del envío.
     */
    public static void enviarMensaje(String pacienteUid, String especialistaUid, String autorUid,
                                     String texto, OnResultCallback callback) {
        DatabaseReference nodo = referenciaMensajes(pacienteUid, especialistaUid);
        String mensajeId = nodo.push().getKey();
        if (mensajeId == null) {
            callback.onResult(false);
            return;
        }

        Map<String, Object> datos = new HashMap<>();
        datos.put("autorId", autorUid);
        datos.put("texto", texto);
        datos.put("enviadoEn", ServerValue.TIMESTAMP);

        nodo.child(mensajeId)
                .setValue(datos)
                .addOnSuccessListener(sinUso -> callback.onResult(true))
                .addOnFailureListener(error -> callback.onResult(false));
    }

    /**
     * Obtiene la referencia al nodo de mensajes de una sala.
     *
     * @param pacienteUid     Identificador del paciente de la sala.
     * @param especialistaUid Identificador del especialista de la sala.
     * @return Referencia a "chats/{pacienteUid}/{especialistaUid}/mensajes".
     */
    private static DatabaseReference referenciaMensajes(String pacienteUid, String especialistaUid) {
        return FirebaseDatabase.getInstance().getReference(NODO_CHATS).child(pacienteUid)
                .child(especialistaUid).child(NODO_MENSAJES);
    }
}