package co.edu.uac.bancodiario.web;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Utilidades minimas para construir respuestas JSON seguras.
 */
public final class Json {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Json() {
    }

    /**
     * Devuelve la cadena escapada y entrecomillada como valor JSON.
     */
    public static String txt(String s) {
        if (s == null) {
            return "null";
        }
        StringBuilder b = new StringBuilder(s.length() + 8);
        b.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    b.append("\\\"");
                    break;
                case '\\':
                    b.append("\\\\");
                    break;
                case '\n':
                    b.append("\\n");
                    break;
                case '\r':
                    b.append("\\r");
                    break;
                case '\t':
                    b.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        b.append(String.format("\\u%04x", (int) c));
                    } else {
                        b.append(c);
                    }
            }
        }
        return b.append('"').toString();
    }

    /**
     * BigDecimal como numero JSON (sin notacion cientifica).
     */
    public static String num(BigDecimal d) {
        return d == null ? "0" : d.toPlainString();
    }

    /**
     * Fecha/hora como cadena JSON o el literal null.
     */
    public static String fecha(LocalDateTime t) {
        return t == null ? "null" : txt(t.format(FECHA));
    }
}
