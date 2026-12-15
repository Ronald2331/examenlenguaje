package edu.uio.clinicaveterinaria.service;

import java.util.ArrayList;
import java.util.List;

/** Parser ligero de líneas CSV compatible con comillas dobles RFC-4180 y BOM UTF-8. */
public final class CsvParser {

    private CsvParser() {
    }

    public static String limpiarBom(String linea) {
        if (linea != null && !linea.isEmpty() && linea.charAt(0) == '\uFEFF') {
            return linea.substring(1);
        }
        return linea;
    }

    public static List<String> parseLine(String linea) {
        List<String> campos = new ArrayList<>();
        if (linea == null) {
            return campos;
        }

        StringBuilder actual = new StringBuilder();
        boolean enComillas = false;

        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            if (enComillas) {
                if (c == '"') {
                    if (i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                        actual.append('"');
                        i++;
                    } else {
                        enComillas = false;
                    }
                } else {
                    actual.append(c);
                }
            } else {
                if (c == '"') {
                    if (actual.length() == 0) {
                        enComillas = true;
                    } else {
                        throw new IllegalArgumentException("Comillas inesperadas dentro de un campo sin comillas.");
                    }
                } else if (c == ',') {
                    campos.add(actual.toString());
                    actual.setLength(0);
                } else {
                    actual.append(c);
                }
            }
        }

        if (enComillas) {
            throw new IllegalArgumentException("Formato CSV inválido: comillas dobles sin cerrar.");
        }

        campos.add(actual.toString());
        return campos;
    }
}
