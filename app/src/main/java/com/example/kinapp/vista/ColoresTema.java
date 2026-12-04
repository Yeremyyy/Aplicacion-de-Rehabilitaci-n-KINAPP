package com.example.kinapp.vista;

import android.content.Context;
import android.util.TypedValue;

/**
 * Utilidad para leer colores del tema activo desde código. Permite que las vistas creadas
 * programáticamente respeten el modo claro y oscuro sin fijar colores en duro.
 */
public final class ColoresTema {

    private ColoresTema() {
    }

    /**
     * Resuelve un atributo de color del tema del contexto.
     *
     * @param contexto Contexto cuyo tema se consulta.
     * @param atributo Identificador del atributo, por ejemplo android.R.attr.colorBackground.
     * @param respaldo Color a devolver si el tema no define el atributo.
     * @return Color resuelto en formato ARGB.
     */
    public static int resolver(Context contexto, int atributo, int respaldo) {
        TypedValue valor = new TypedValue();
        if (contexto.getTheme().resolveAttribute(atributo, valor, true)) {
            return valor.data;
        }
        return respaldo;
    }
}
