package com.example.kinapp.modelo;

/**
 * Entidad que representa un mensaje del chat entre un paciente y su especialista.
 */
public class Mensaje {

    private final String id;
    private final String autorId;
    private final String texto;
    private final long enviadoEn;

    /**
     * Construye un mensaje.
     *
     * @param id        Clave del mensaje generada por push().getKey().
     * @param autorId   Identificador del usuario que lo escribió.
     * @param texto     Contenido del mensaje.
     * @param enviadoEn Marca de tiempo del envío en milisegundos.
     */
    public Mensaje(String id, String autorId, String texto, long enviadoEn) {
        this.id = id;
        this.autorId = autorId;
        this.texto = texto;
        this.enviadoEn = enviadoEn;
    }

    /** @return String con la clave del mensaje. */
    public String getId() { return id; }

    /** @return String con el identificador del autor. */
    public String getAutorId() { return autorId; }

    /** @return String con el contenido del mensaje. */
    public String getTexto() { return texto; }

    /** @return long con la marca de tiempo del envío. */
    public long getEnviadoEn() { return enviadoEn; }
}