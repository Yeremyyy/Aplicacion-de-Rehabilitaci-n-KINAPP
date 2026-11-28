package com.example.kinapp.controlador;

import androidx.annotation.NonNull;

import com.example.kinapp.modelo.RutinaAsignada;
import com.example.kinapp.modelo.Usuario;
import com.example.kinapp.modelo.UsuarioResumen;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controlador de la relación entre pacientes y especialistas en Firebase Realtime Database.
 * Gestiona el directorio de especialistas, el vínculo paciente-especialista, la lista reactiva
 * de pacientes de un especialista y la asignación de rutinas.
 */
public class EspecialistaController {

    private static final String NODO_USUARIOS = "usuarios";
    private static final String NODO_ESPECIALISTAS = "especialistas";
    private static final String NODO_VINCULOS = "pacientesDeEspecialista";
    private static final String NODO_RUTINAS = "rutinasAsignadas";

    /**
     * Callback que entrega una lista de usuarios resumidos.
     */
    public interface OnListaCallback {
        void onLista(List<UsuarioResumen> lista);
    }

    /**
     * Callback que entrega un nombre, o null si no se pudo obtener.
     */
    public interface OnNombreCallback {
        void onNombre(String nombre);
    }

    /**
     * Callback que informa si una operación terminó con éxito.
     */
    public interface OnResultCallback {
        void onResult(boolean success);
    }

    /**
     * Obtiene una sola vez la lista de especialistas registrados.
     *
     * @param callback Callback que recibe la lista, vacía si ocurre un error.
     */
    public static void listarEspecialistas(OnListaCallback callback) {
        FirebaseDatabase.getInstance().getReference(NODO_ESPECIALISTAS)
                .get()
                .addOnSuccessListener(snapshot -> callback.onLista(aLista(snapshot)))
                .addOnFailureListener(error -> callback.onLista(new ArrayList<>()));
    }

    /**
     * Obtiene el nombre de un especialista a partir de su identificador.
     *
     * @param especialistaId Identificador del especialista.
     * @param callback       Callback que recibe el nombre, o null si no existe.
     */
    public static void obtenerNombreEspecialista(String especialistaId, OnNombreCallback callback) {
        FirebaseDatabase.getInstance().getReference(NODO_ESPECIALISTAS)
                .child(especialistaId)
                .child("nombre")
                .get()
                .addOnSuccessListener(snapshot -> callback.onNombre(snapshot.getValue(String.class)))
                .addOnFailureListener(error -> callback.onNombre(null));
    }

    /**
     * Vincula a un paciente con un especialista en una sola escritura atómica: guarda el
     * especialista en el perfil del paciente, lo agrega a la lista del especialista y, si tenía
     * otro anterior, lo desvincula.
     *
     * @param paciente     Paciente con sesión activa.
     * @param especialista Especialista elegido.
     * @param callback     Callback con el resultado de la operación.
     */
    public static void elegirEspecialista(Usuario paciente, UsuarioResumen especialista,
                                          OnResultCallback callback) {
        Map<String, Object> cambios = new HashMap<>();
        cambios.put(NODO_USUARIOS + "/" + paciente.getUid() + "/especialistaId", especialista.getUid());
        cambios.put(NODO_VINCULOS + "/" + especialista.getUid() + "/" + paciente.getUid() + "/nombre",
                paciente.getNombre());

        String anterior = paciente.getEspecialistaId();
        if (anterior != null && !anterior.equals(especialista.getUid())) {
            cambios.put(NODO_VINCULOS + "/" + anterior + "/" + paciente.getUid(), null);
        }

        FirebaseDatabase.getInstance().getReference()
                .updateChildren(cambios)
                .addOnSuccessListener(sinUso -> {
                    UsuarioController.establecerEspecialista(especialista.getUid());
                    callback.onResult(true);
                })
                .addOnFailureListener(error -> callback.onResult(false));
    }

    /**
     * Registra un ValueEventListener que entrega en tiempo real la lista de pacientes
     * vinculados a un especialista. Debe liberarse con {@link #dejarDeEscucharPacientes}.
     *
     * @param especialistaId Identificador del especialista.
     * @param callback       Callback que recibe la lista cada vez que cambia.
     * @return El escuchador registrado, necesario para liberarlo después.
     */
    public static ValueEventListener escucharPacientes(String especialistaId, OnListaCallback callback) {
        ValueEventListener escuchador = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                callback.onLista(aLista(snapshot));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onLista(new ArrayList<>());
            }
        };
        referenciaVinculos(especialistaId).addValueEventListener(escuchador);
        return escuchador;
    }

    /**
     * Elimina un escuchador registrado con {@link #escucharPacientes}.
     *
     * @param especialistaId Identificador del especialista cuyo nodo se escuchaba.
     * @param escuchador     Escuchador devuelto al registrarlo.
     */
    public static void dejarDeEscucharPacientes(String especialistaId, ValueEventListener escuchador) {
        referenciaVinculos(especialistaId).removeEventListener(escuchador);
    }

    /**
     * Asigna una nueva rutina de sentadillas a un paciente, con clave generada por push().getKey().
     *
     * @param especialistaId Identificador del especialista que asigna la rutina.
     * @param pacienteId     Identificador del paciente destinatario.
     * @param repeticiones   Meta de repeticiones de la rutina.
     * @param callback       Callback con el resultado de la operación.
     */
    public static void asignarRutina(String especialistaId, String pacienteId, int repeticiones,
                                     OnResultCallback callback) {
        DatabaseReference nodo = FirebaseDatabase.getInstance().getReference(NODO_RUTINAS).child(pacienteId);
        String rutinaId = nodo.push().getKey();
        if (rutinaId == null) {
            callback.onResult(false);
            return;
        }

        Map<String, Object> datos = new HashMap<>();
        datos.put("ejercicio", "Sentadillas");
        datos.put("repeticiones", repeticiones);
        datos.put("estado", RutinaAsignada.ESTADO_PENDIENTE);
        datos.put("especialistaId", especialistaId);
        datos.put("creadaEn", ServerValue.TIMESTAMP);

        nodo.child(rutinaId)
                .setValue(datos)
                .addOnSuccessListener(sinUso -> callback.onResult(true))
                .addOnFailureListener(error -> callback.onResult(false));
    }

    /**
     * Obtiene la referencia al nodo de pacientes de un especialista.
     *
     * @param especialistaId Identificador del especialista.
     * @return Referencia a "pacientesDeEspecialista/{especialistaId}".
     */
    private static DatabaseReference referenciaVinculos(String especialistaId) {
        return FirebaseDatabase.getInstance().getReference(NODO_VINCULOS).child(especialistaId);
    }

    /**
     * Convierte los hijos de un nodo en una lista de usuarios resumidos, leyendo el campo "nombre".
     *
     * @param snapshot Nodo cuyos hijos son usuarios con un campo "nombre".
     * @return Lista de usuarios resumidos.
     */
    private static List<UsuarioResumen> aLista(DataSnapshot snapshot) {
        List<UsuarioResumen> lista = new ArrayList<>();
        for (DataSnapshot hijo : snapshot.getChildren()) {
            String nombre = hijo.child("nombre").getValue(String.class);
            lista.add(new UsuarioResumen(hijo.getKey(), nombre != null ? nombre : "Sin nombre"));
        }
        return lista;
    }
}