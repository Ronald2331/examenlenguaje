package edu.uio.clinicaveterinaria.service;

/**
 * Validador de cédula ecuatoriana de ciudadanía (10 dígitos, algoritmo Módulo 10).
 */
public final class CedulaEcuatorianaValidator {

    private static final int[] COEFICIENTES = {2, 1, 2, 1, 2, 1, 2, 1, 2};

    private CedulaEcuatorianaValidator() {
    }

    /**
     * Valida y normaliza una cédula ecuatoriana de persona natural.
     *
     * @param cedula cadena de entrada
     * @return cédula limpia de 10 dígitos
     * @throws IllegalArgumentException si no cumple formato, provincia, tercer dígito o dígito verificador
     */
    public static String validarONormalizar(String cedula) {
        if (cedula == null || cedula.isBlank()) {
            throw new IllegalArgumentException("La cédula ecuatoriana es obligatoria.");
        }

        String limpia = cedula.trim();
        if (!limpia.matches("\\d{10}")) {
            throw new IllegalArgumentException("La cédula ecuatoriana debe tener exactamente 10 dígitos numéricos.");
        }

        if (limpia.chars().distinct().count() == 1) {
            throw new IllegalArgumentException("La cédula ecuatoriana ingresada no es válida.");
        }

        int provincia = Integer.parseInt(limpia.substring(0, 2));
        if ((provincia < 1 || provincia > 24) && provincia != 30) {
            throw new IllegalArgumentException(
                    "El código de provincia de la cédula es inválido (debe estar entre 01 y 24, o 30).");
        }

        int tercerDigito = Character.getNumericValue(limpia.charAt(2));
        if (tercerDigito < 0 || tercerDigito > 5) {
            throw new IllegalArgumentException(
                    "El tercer dígito de la cédula debe ser menor a 6 para persona natural.");
        }

        int suma = 0;
        for (int i = 0; i < COEFICIENTES.length; i++) {
            int producto = Character.getNumericValue(limpia.charAt(i)) * COEFICIENTES[i];
            if (producto >= 10) {
                producto -= 9;
            }
            suma += producto;
        }

        int digitoEsperado = (10 - (suma % 10)) % 10;
        int digitoReal = Character.getNumericValue(limpia.charAt(9));
        if (digitoEsperado != digitoReal) {
            throw new IllegalArgumentException(
                    "La cédula ecuatoriana no es válida: el dígito verificador no coincide.");
        }

        return limpia;
    }

    public static boolean esValida(String cedula) {
        try {
            validarONormalizar(cedula);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
