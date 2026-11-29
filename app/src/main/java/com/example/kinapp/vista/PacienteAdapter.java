package com.example.kinapp.vista;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kinapp.R;
import com.example.kinapp.modelo.UsuarioResumen;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador del RecyclerView que muestra los pacientes vinculados a un especialista.
 */
public class PacienteAdapter extends RecyclerView.Adapter<PacienteAdapter.PacienteViewHolder> {

    /**
     * Interfaz mediante la cual el adaptador avisa a la pantalla qué paciente se seleccionó.
     */
    public interface OnPacienteListener {
        void onPacienteSeleccionado(UsuarioResumen paciente);
    }

    private final OnPacienteListener oyente;
    private final List<UsuarioResumen> pacientes = new ArrayList<>();

    /**
     * Crea el adaptador.
     *
     * @param oyente Receptor de la selección de un paciente.
     */
    public PacienteAdapter(OnPacienteListener oyente) {
        this.oyente = oyente;
    }

    /**
     * Reemplaza la lista mostrada y refresca la vista.
     *
     * @param nuevos Pacientes vinculados al especialista.
     */
    public void setPacientes(List<UsuarioResumen> nuevos) {
        pacientes.clear();
        pacientes.addAll(nuevos);
        notifyDataSetChanged();
    }

    /**
     * Infla el diseño de una tarjeta de paciente.
     *
     * @param parent   Contenedor del RecyclerView.
     * @param viewType Tipo de vista (único en este adaptador).
     * @return ViewHolder con la tarjeta inflada.
     */
    @NonNull
    @Override
    public PacienteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_paciente, parent, false);
        return new PacienteViewHolder(vista);
    }

    /**
     * Rellena una tarjeta con los datos del paciente en la posición indicada.
     *
     * @param holder   ViewHolder a rellenar.
     * @param posicion Posición del paciente en la lista.
     */
    @Override
    public void onBindViewHolder(@NonNull PacienteViewHolder holder, int posicion) {
        UsuarioResumen paciente = pacientes.get(posicion);
        holder.txtNombre.setText(paciente.getNombre());
        holder.itemView.setOnClickListener(v -> oyente.onPacienteSeleccionado(paciente));
    }

    /**
     * Indica la cantidad de pacientes mostrados.
     *
     * @return int con el total de elementos de la lista.
     */
    @Override
    public int getItemCount() {
        return pacientes.size();
    }

    /**
     * Contenedor de las vistas de una tarjeta de paciente.
     */
    static class PacienteViewHolder extends RecyclerView.ViewHolder {
        final TextView txtNombre;

        /**
         * Enlaza las vistas de la tarjeta.
         *
         * @param vista Vista raíz de la tarjeta inflada.
         */
        PacienteViewHolder(@NonNull View vista) {
            super(vista);
            txtNombre = vista.findViewById(R.id.txt_paciente_nombre);
        }
    }
}