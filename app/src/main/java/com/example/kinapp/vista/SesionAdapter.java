package com.example.kinapp.vista;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kinapp.R;
import com.example.kinapp.modelo.Sesion;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Adaptador del RecyclerView que muestra el historial de sesiones, con la valoración editable
 * y el botón para eliminar cada sesión.
 */
public class SesionAdapter extends RecyclerView.Adapter<SesionAdapter.SesionViewHolder> {

    /**
     * Interfaz mediante la cual el adaptador avisa a la pantalla las acciones del usuario.
     */
    public interface OnSesionListener {
        void onValoracionCambiada(Sesion sesion, int valoracion);
        void onEliminar(Sesion sesion);
    }

    private final OnSesionListener oyente;
    private final List<Sesion> sesiones = new ArrayList<>();

    /**
     * Crea el adaptador.
     *
     * @param oyente Receptor de las acciones de valorar y eliminar.
     */
    public SesionAdapter(OnSesionListener oyente) {
        this.oyente = oyente;
    }

    /**
     * Reemplaza la lista mostrada y refresca la vista.
     *
     * @param nuevas Sesiones a mostrar, de la más reciente a la más antigua.
     */
    public void setSesiones(List<Sesion> nuevas) {
        sesiones.clear();
        sesiones.addAll(nuevas);
        notifyDataSetChanged();
    }

    /**
     * Infla el diseño de una tarjeta de sesión.
     *
     * @param parent   Contenedor del RecyclerView.
     * @param viewType Tipo de vista (único en este adaptador).
     * @return ViewHolder con la tarjeta inflada.
     */
    @NonNull
    @Override
    public SesionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_sesion, parent, false);
        return new SesionViewHolder(vista);
    }

    /**
     * Rellena una tarjeta con los datos de la sesión en la posición indicada.
     *
     * @param holder   ViewHolder a rellenar.
     * @param posicion Posición de la sesión en la lista.
     */
    @Override
    public void onBindViewHolder(@NonNull SesionViewHolder holder, int posicion) {
        Sesion sesion = sesiones.get(posicion);

        holder.txtFecha.setText(formatearFecha(sesion.getFecha()));
        holder.txtDetalle.setText(sesion.getRepeticiones() > 0
                ? sesion.getRepeticiones() + " repeticiones · " + formatearDuracion(sesion.getDuracionSeg())
                : "Sin datos de la sesión");

        holder.ratingValoracion.setOnRatingBarChangeListener(null);
        holder.ratingValoracion.setRating(sesion.getValoracion());
        holder.ratingValoracion.setOnRatingBarChangeListener((barra, valor, delUsuario) -> {
            if (delUsuario) {
                oyente.onValoracionCambiada(sesion, Math.round(valor));
            }
        });

        holder.btnEliminar.setOnClickListener(v -> oyente.onEliminar(sesion));
    }

    /**
     * Indica la cantidad de sesiones mostradas.
     *
     * @return int con el total de elementos de la lista.
     */
    @Override
    public int getItemCount() {
        return sesiones.size();
    }

    /**
     * Convierte una fecha yyyy-MM-dd al formato dd/MM/yyyy para mostrarla.
     *
     * @param fecha Fecha almacenada en SQLite.
     * @return String con la fecha formateada, o la original si no tiene el formato esperado.
     */
    private static String formatearFecha(String fecha) {
        if (fecha != null && fecha.length() == 10) {
            return fecha.substring(8, 10) + "/" + fecha.substring(5, 7) + "/" + fecha.substring(0, 4);
        }
        return fecha != null ? fecha : "";
    }

    /**
     * Convierte una duración en segundos al formato mm:ss.
     *
     * @param segundos Duración de la sesión en segundos.
     * @return String con la duración formateada.
     */
    private static String formatearDuracion(long segundos) {
        return String.format(Locale.US, "%02d:%02d", segundos / 60, segundos % 60);
    }

    /**
     * Contenedor de las vistas de una tarjeta de sesión.
     */
    static class SesionViewHolder extends RecyclerView.ViewHolder {
        final TextView txtFecha;
        final TextView txtDetalle;
        final RatingBar ratingValoracion;
        final ImageButton btnEliminar;

        /**
         * Enlaza las vistas de la tarjeta.
         *
         * @param vista Vista raíz de la tarjeta inflada.
         */
        SesionViewHolder(@NonNull View vista) {
            super(vista);
            txtFecha = vista.findViewById(R.id.txt_sesion_fecha);
            txtDetalle = vista.findViewById(R.id.txt_sesion_detalle);
            ratingValoracion = vista.findViewById(R.id.rating_sesion);
            btnEliminar = vista.findViewById(R.id.btn_eliminar_sesion);
        }
    }
}