package com.example.kinapp.vista;

import android.app.Activity;
import android.content.Intent;

import com.example.kinapp.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Centraliza la navegación de la barra inferior para que todas las pantallas principales se
 * comporten igual. El panel es siempre la raíz de la pila: volver a él descarta las pantallas
 * intermedias, y las demás pestañas se reemplazan entre sí sin acumular pantallas en memoria.
 */
public final class NavegacionInferior {

    private NavegacionInferior() {
    }

    /**
     * Marca la pestaña de la pantalla actual y enlaza las otras pestañas con sus destinos.
     * El listener devuelve false al navegar para que la pestaña marcada siga siendo la de la
     * pantalla que está visible.
     *
     * @param actividad  Activity que contiene la barra.
     * @param barra      Barra de navegación inferior de la Activity.
     * @param itemActual Identificador del ítem de menú que corresponde a esta pantalla.
     */
    public static void configurar(Activity actividad, BottomNavigationView barra, int itemActual) {
        barra.setSelectedItemId(itemActual);
        barra.setOnItemSelectedListener(item -> {
            int itemElegido = item.getItemId();
            if (itemElegido == itemActual) {
                return true;
            }
            Class<?> destino = destinoDe(itemElegido);
            if (destino == null) {
                return false;
            }
            abrir(actividad, destino);
            return false;
        });
    }

    /**
     * Abre una pantalla principal aplicando las reglas de pila de la app: hacia el panel se
     * descartan las pantallas superiores; desde el panel no se cierra nada; entre las demás
     * pestañas la pantalla de origen se cierra.
     *
     * @param origen  Activity desde la que se navega.
     * @param destino Clase de la Activity de destino.
     */
    public static void abrir(Activity origen, Class<?> destino) {
        Intent intent = new Intent(origen, destino);
        boolean destinoEsInicio = destino == PanelActivity.class;
        if (destinoEsInicio) {
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        }
        origen.startActivity(intent);
        origen.overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        if (!destinoEsInicio && !(origen instanceof PanelActivity)) {
            origen.finish();
        }
    }

    /**
     * Traduce un ítem del menú inferior a la Activity que representa.
     *
     * @param itemId Identificador del ítem de menú.
     * @return Clase de la Activity de destino o null si el ítem no está mapeado.
     */
    private static Class<?> destinoDe(int itemId) {
        if (itemId == R.id.nav_inicio) {
            return PanelActivity.class;
        }
        if (itemId == R.id.nav_rutinas) {
            return RutinasActivity.class;
        }
        if (itemId == R.id.nav_progreso) {
            return ProgresoActivity.class;
        }
        if (itemId == R.id.nav_perfil) {
            return PerfilActivity.class;
        }
        return null;
    }
}
