package com.example.kinapp.vista;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kinapp.R;
import com.example.kinapp.modelo.Mensaje;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adaptador del RecyclerView del chat. Alinea a la derecha los mensajes propios y a la izquierda
 * los de la otra persona, con colores distintos tomados del tema.
 */
public class MensajeAdapter extends RecyclerView.Adapter<MensajeAdapter.MensajeViewHolder> {

    private final String miUid;
    private final List<Mensaje> mensajes = new ArrayList<>();
    private final SimpleDateFormat formatoHora = new SimpleDateFormat("HH:mm", Locale.getDefault());

    /**
     * Crea el adaptador.
     *
     * @param miUid Identificador del usuario con sesión activa, para distinguir sus mensajes.
     */
    public MensajeAdapter(String miUid) {
        this.miUid = miUid;
    }

    /**
     * Agrega un mensaje al final de la conversación.
     *
     * @param mensaje Mensaje recibido.
     */
    public void agregar(Mensaje mensaje) {
        mensajes.add(mensaje);
        notifyItemInserted(mensajes.size() - 1);
    }

    /**
     * Vacía la conversación, para volver a cargarla desde Firebase sin duplicar mensajes.
     */
    public void limpiar() {
        mensajes.clear();
        notifyDataSetChanged();
    }

    /**
     * Infla el diseño de una burbuja de mensaje.
     *
     * @param parent   Contenedor del RecyclerView.
     * @param viewType Tipo de vista (único en este adaptador).
     * @return ViewHolder con la burbuja inflada.
     */
    @NonNull
    @Override
    public MensajeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mensaje, parent, false);
        return new MensajeViewHolder(vista);
    }

    /**
     * Rellena una burbuja con el mensaje de la posición indicada, alineándola según su autor.
     *
     * @param holder   ViewHolder a rellenar.
     * @param posicion Posición del mensaje en la lista.
     */
    @Override
    public void onBindViewHolder(@NonNull MensajeViewHolder holder, int posicion) {
        Mensaje mensaje = mensajes.get(posicion);
        boolean propio = miUid.equals(mensaje.getAutorId());

        holder.txtTexto.setText(mensaje.getTexto());
        holder.txtHora.setText(mensaje.getEnviadoEn() > 0
                ? formatoHora.format(new Date(mensaje.getEnviadoEn())) : "");

        FrameLayout.LayoutParams parametros = (FrameLayout.LayoutParams) holder.tarjeta.getLayoutParams();
        parametros.gravity = propio ? Gravity.END : Gravity.START;
        holder.tarjeta.setLayoutParams(parametros);

        int colorFondo = MaterialColors.getColor(holder.tarjeta, propio
                ? com.google.android.material.R.attr.colorPrimaryContainer
                : com.google.android.material.R.attr.colorSurfaceVariant);
        int colorTexto = MaterialColors.getColor(holder.tarjeta, propio
                ? com.google.android.material.R.attr.colorOnPrimaryContainer
                : com.google.android.material.R.attr.colorOnSurfaceVariant);
        holder.tarjeta.setCardBackgroundColor(colorFondo);
        holder.txtTexto.setTextColor(colorTexto);
        holder.txtHora.setTextColor(colorTexto);
    }

    /**
     * Indica la cantidad de mensajes mostrados.
     *
     * @return int con el total de elementos de la lista.
     */
    @Override
    public int getItemCount() {
        return mensajes.size();
    }

    /**
     * Contenedor de las vistas de una burbuja de mensaje.
     */
    static class MensajeViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView tarjeta;
        final TextView txtTexto;
        final TextView txtHora;

        /**
         * Enlaza las vistas de la burbuja.
         *
         * @param vista Vista raíz de la burbuja inflada.
         */
        MensajeViewHolder(@NonNull View vista) {
            super(vista);
            tarjeta = vista.findViewById(R.id.card_mensaje);
            txtTexto = vista.findViewById(R.id.txt_mensaje_texto);
            txtHora = vista.findViewById(R.id.txt_mensaje_hora);
        }
    }
}