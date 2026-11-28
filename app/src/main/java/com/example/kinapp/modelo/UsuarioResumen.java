package com.example.kinapp.modelo;

/**
 * Entidad liviana que identifica a una persona (paciente o especialista) por su identificador
 * de Firebase y su nombre. Se usa en las listas de especialistas y de pacientes vinculados.
 */
public class UsuarioResumen {

    private final String uid;
    private final String nombre;

    /**
     * Construye el resumen de un usuario.
     *
     * @param uid    Identificador del usuario en Firebase Authentication.
     * @param nombre Nombre completo del usuario.
     */
    public UsuarioResumen(String uid, String nombre) {
        this.uid = uid;
        this.nombre = nombre;
    }

    /** @return String con el identificador del usuario. */
    public String getUid() { return uid; }

    /** @return String con el nombre del usuario. */
    public String getNombre() { return nombre; }
}