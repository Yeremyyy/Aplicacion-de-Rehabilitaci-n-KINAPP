package com.example.kinapp.controlador;

import java.util.Locale;

/**
 * Utilidades de validación de datos ingresados por el usuario.
 * Concentra la validación del RUT chileno mediante su dígito verificador (algoritmo módulo 11).
 */
public final class ValidacionUtil {

    private static final String PATRON_RUT = "\\d{7,8}[0-9K]";

    private ValidacionUtil() {
    }

    /**
     * Elimina puntos, guiones y espacios de un RUT y pasa la letra K a mayúscula.
     *
     * @param rut RUT escrito por el usuario, con o sin puntos y guion.
     * @return RUT compacto, por ejemplo "123456785"; cadena vacía si el valor es nulo.
     */
    public static String normalizarRut(String rut) {
        if (rut == null) {
            return "";
        }
        return rut.replace(".", "").replace("-", "").replace(" ", "").toUpperCase(Locale.ROOT);
    }

    /**
     * Comprueba que un RUT chileno tenga formato correcto y un dígito verificador válido.
     *
     * @param rut RUT escrito por el usuario, con o sin puntos y guion.
     * @return true si el formato y el dígito verificador son correctos.
     */
    public static boolean esRutValido(String rut) {
        String compacto = normalizarRut(rut);
        if (!compacto.matches(PATRON_RUT)) {
            return false;
        }
        String cuerpo = compacto.substring(0, compacto.length() - 1);
        char digito = compacto.charAt(compacto.length() - 1);
        return digito == calcularDigitoVerificador(cuerpo);
    }

    /**
     * Devuelve el RUT en su forma de almacenamiento: cuerpo, guion y dígito verificador.
     *
     * @param rut RUT escrito por el usuario, con o sin puntos y guion.
     * @return RUT con formato "12345678-5"; cadena vacía si el valor es nulo o vacío.
     */
    public static String formatearRut(String rut) {
        String compacto = normalizarRut(rut);
        if (compacto.length() < 2) {
            return compacto;
        }
        return compacto.substring(0, compacto.length() - 1) + "-" + compacto.charAt(compacto.length() - 1);
    }

    /**
     * Calcula el dígito verificador de un cuerpo de RUT con el algoritmo módulo 11.
     *
     * @param cuerpo Dígitos del RUT sin el dígito verificador.
     * @return Carácter del dígito verificador: un dígito del 0 al 9 o la letra K.
     */
    private static char calcularDigitoVerificador(String cuerpo) {
        int suma = 0;
        int factor = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int resto = 11 - (suma % 11);
        if (resto == 11) {
            return '0';
        }
        if (resto == 10) {
            return 'K';
        }
        return (char) ('0' + resto);
    }
}
