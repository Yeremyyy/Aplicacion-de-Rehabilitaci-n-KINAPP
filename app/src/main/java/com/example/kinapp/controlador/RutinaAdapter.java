package com.example.kinapp.controlador;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kinapp.R;
import com.example.kinapp.modelo.RutinaAsignada;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador del RecyclerView de la pantalla de rutinas. Actúa como puente entre la lista de
 * rutinas asignadas por el especialista (objetos RutinaAsignada) y la fila visual item_rutina.xml,
 * reciclando las vistas para mantener un desplazamiento fluido.
 */
public class RutinaAdapter extends RecyclerView.Adapter<RutinaAdapter.ViewHolder> {

    private static final float OPACIDAD_COMPLETADA = 0.6f;

    /**
     * Receptor de los toques sobre una fila de la lista.
     */
    public interface OnRutinaListener {
        /**
         * Se invoca cuando el usuario toca una rutina.
         *
         * @param rutina Rutina asignada que se tocó.
         */
        void onRutinaSeleccionada(RutinaAsignada rutina);
    }

    private final List<RutinaAsignada> rutinas = new ArrayList<>();
    private final OnRutinaListener oyente;

    /**
     * Crea el adaptador con una lista vacía; los datos se cargan con setRutinas().
     *
     * @param oyente Receptor de los toques sobre las filas.
     */
    public RutinaAdapter(OnRutinaListener oyente) {
        this.oyente = oyente;
    }

    /**
     * Reemplaza el contenido de la lista y refresca la pantalla.
     *
     * @param nuevas Rutinas a mostrar, en el orden en que deben aparecer.
     */
    public void setRutinas(List<RutinaAsignada> nuevas) {
        rutinas.clear();
        rutinas.addAll(nuevas);
        notifyDataSetChanged();
    }

    /**
     * Crea una fila nueva inflando item_rutina.xml. El LayoutManager lo invoca solo cuando no
     * hay vistas recicladas disponibles.
     *
     * @param parent   ViewGroup al que se añadirá la fila.
     * @param viewType Tipo de vista de la fila.
     * @return ViewHolder con las referencias a los textos de la fila.
     */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_rutina, parent, false);
        return new ViewHolder(vista);
    }

    /**
     * Asigna a una fila los datos de la rutina en la posición indicada. Las rutinas completadas
     * se muestran atenuadas.
     *
     * @param holder   Contenedor de la fila que se actualiza.
     * @param position Posición de la rutina dentro de la lista.
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RutinaAsignada rutina = rutinas.get(position);
        String estado = rutina.esPendiente() ? "pendiente" : "completada";
        holder.txtTitulo.setText(rutina.getEjercicio());
        holder.txtDesc.setText(rutina.getRepeticiones() + " repeticiones, " + estado);
        holder.itemView.setAlpha(rutina.esPendiente() ? 1f : OPACIDAD_COMPLETADA);
        holder.itemView.setOnClickListener(v -> oyente.onRutinaSeleccionada(rutina));
    }

    /**
     * Informa al RecyclerView cuántas filas debe mostrar.
     *
     * @return Cantidad de rutinas en la lista.
     */
    @Override
    public int getItemCount() {
        return rutinas.size();
    }

    /**
     * Patrón ViewHolder: guarda las referencias a las vistas de una fila para evitar llamadas
     * repetidas a findViewById() durante el desplazamiento.
     */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView txtTitulo;
        final TextView txtDesc;

        /**
         * Enlaza los textos de la fila.
         *
         * @param itemView Vista raíz de la fila inflada.
         */
        public ViewHolder(View itemView) {
            super(itemView);
            txtTitulo = itemView.findViewById(R.id.txt_item_titulo);
            txtDesc = itemView.findViewById(R.id.txt_item_desc);
        }
    }
}
