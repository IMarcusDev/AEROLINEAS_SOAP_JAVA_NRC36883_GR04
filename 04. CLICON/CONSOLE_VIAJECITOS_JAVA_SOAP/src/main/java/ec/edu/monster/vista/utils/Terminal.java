package ec.edu.monster.vista.utils;

import java.io.BufferedReader;
import java.io.Console;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/**
 * Entrada y salida de la consola, tomada de MessagesUtils de REF. Se inyecta para que las pruebas escriban las
 * respuestas del usuario y lean lo que muestra el programa. Ningún error de entrada cierra la aplicación.
 */
public class Terminal {

    public static final String OPCION_INVALIDA = "Opción no válida";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);

    private final BufferedReader entrada;
    private final PrintStream salida;
    private final boolean consolaReal;

    public Terminal(BufferedReader entrada, PrintStream salida) {
        this(entrada, salida, false);
    }

    private Terminal(BufferedReader entrada, PrintStream salida, boolean consolaReal) {
        this.entrada = entrada;
        this.salida = salida;
        this.consolaReal = consolaReal;
    }

    // revisado y aprobado por Marcos Escobar
    /** La consola del sistema en UTF-8; en Windows cambia la página de códigos a 65001, como REF. */
    public static Terminal sistema() {
        boolean windows = esWindows();
        if (windows && System.console() != null) {
            try {
                new ProcessBuilder("cmd", "/c", "chcp", "65001")
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start()
                        .waitFor();
            } catch (IOException e) {
                // Sin chcp la consola solo muestra mal algunos caracteres.
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        PrintStream salida = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8);
        System.setOut(salida);
        return new Terminal(new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)), salida,
                esTerminal());
    }

    public static boolean esWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    /** Desde Java 22, System.console() existe aunque la entrada venga de un archivo; isTerminal() lo distingue. */
    public static boolean esTerminal() {
        Console consola = System.console();
        if (consola == null) {
            return false;
        }
        try {
            return (Boolean) Console.class.getMethod("isTerminal").invoke(consola);
        } catch (ReflectiveOperationException e) {
            return true;
        }
    }

    // ------------------------------------------------------------------ salida

    public void linea(String texto) {
        salida.println(texto == null ? "" : texto);
    }

    public void vacia() {
        salida.println();
    }

    public void error(String mensaje) {
        salida.println(Estilo.rojo("✖ " + mensaje));
    }

    public void exito(String mensaje) {
        salida.println(Estilo.verde("✔ " + mensaje));
    }

    public void aviso(String mensaje) {
        salida.println(Estilo.amarillo("▲ " + mensaje));
    }

    public void procesando() {
        salida.println(Estilo.gris("Procesando…"));
    }

    /** Título de pantalla con la marca, y una línea de estado opcional (la cuenta regresiva de la reserva). */
    public void titulo(String titulo, String estado) {
        vacia();
        String izquierda = Estilo.marca("VIAJECITOS") + Estilo.gris(" · ") + Estilo.negrita(titulo);
        if (estado == null || estado.isEmpty()) {
            linea(izquierda);
        } else {
            int espacio = Math.max(2, 72 - Texto.ancho(izquierda) - Texto.ancho(estado));
            linea(izquierda + " ".repeat(espacio) + estado);
        }
        linea(Estilo.gris("━".repeat(72)));
    }

    // ------------------------------------------------------------------ entrada

    // revisado y aprobado por Marcos Escobar
    /** Una línea sin espacios al borde; si la entrada se cierra lanza EntradaTerminada. */
    public String pedir(String etiqueta) {
        salida.print(Estilo.negrita(etiqueta) + ": ");
        salida.flush();
        try {
            String linea = entrada.readLine();
            if (linea == null) {
                salida.println();
                throw new EntradaTerminada();
            }
            return linea.trim();
        } catch (IOException e) {
            throw new EntradaTerminada();
        }
    }

    /** La clave se oculta cuando hay una terminal real (ECUD1 paso 2). */
    public String pedirClave(String etiqueta) {
        Console consola = System.console();
        if (!consolaReal || consola == null) {
            return pedir(etiqueta);
        }
        char[] clave = consola.readPassword(Estilo.negrita(etiqueta) + ": ");
        if (clave == null) {
            throw new EntradaTerminada();
        }
        return new String(clave).trim();
    }

    /** Repite la pregunta hasta recibir S o N; Enter vacío toma la respuesta por omisión. */
    public boolean confirmar(String pregunta, boolean porOmision) {
        while (true) {
            String r = pedir(pregunta + (porOmision ? " (S/n)" : " (s/N)"));
            if (r.isEmpty()) {
                return porOmision;
            }
            if ("S".equalsIgnoreCase(r) || "SI".equalsIgnoreCase(r) || "SÍ".equalsIgnoreCase(r)) {
                return true;
            }
            if ("N".equalsIgnoreCase(r) || "NO".equalsIgnoreCase(r)) {
                return false;
            }
            error("Responda S o N");
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** Un número entre min y max; Enter vacío devuelve porOmision si no es null. */
    public int pedirEntero(String etiqueta, int min, int max, Integer porOmision) {
        while (true) {
            String r = pedir(etiqueta + (porOmision != null ? " [" + porOmision + "]" : ""));
            if (r.isEmpty() && porOmision != null) {
                return porOmision;
            }
            try {
                int valor = Integer.parseInt(r);
                if (valor >= min && valor <= max) {
                    return valor;
                }
            } catch (NumberFormatException e) {
                // se informa abajo
            }
            error("Ingrese un número de " + min + " a " + max);
        }
    }

    /** Una fecha dd/mm/aaaa; Enter vacío devuelve porOmision si no es null. Devuelve null si el usuario escribe 0. */
    public LocalDate pedirFecha(String etiqueta, LocalDate porOmision) {
        while (true) {
            String r = pedir(etiqueta + " (dd/mm/aaaa" + (porOmision != null
                    ? ", Enter = " + porOmision.format(FECHA) : "") + ")");
            if (r.isEmpty() && porOmision != null) {
                return porOmision;
            }
            if ("0".equals(r)) {
                return null;
            }
            LocalDate fecha = leerFecha(r);
            if (fecha != null) {
                return fecha;
            }
            error("Escriba la fecha como dd/mm/aaaa");
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** Fecha opcional: Enter vacío devuelve null; una fecha mal escrita se pide de nuevo. */
    public LocalDate pedirFechaOpcional(String etiqueta) {
        while (true) {
            String r = pedir(etiqueta + " (dd/mm/aaaa, Enter = omitir)");
            if (r.isEmpty()) {
                return null;
            }
            LocalDate fecha = leerFecha(r);
            if (fecha != null) {
                return fecha;
            }
            error("Escriba la fecha como dd/mm/aaaa");
        }
    }

    /** «20/12/2026», «20-12-2026» o «2026-12-20»; null si no es una fecha válida. */
    public static LocalDate leerFecha(String texto) {
        if (texto == null) {
            return null;
        }
        String limpio = texto.trim().replace('-', '/').replace('.', '/');
        try {
            if (limpio.matches("\\d{4}/\\d{1,2}/\\d{1,2}")) {
                String[] p = limpio.split("/");
                return LocalDate.of(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]));
            }
            if (limpio.matches("\\d{1,2}/\\d{1,2}/\\d{4}")) {
                String[] p = limpio.split("/");
                return LocalDate.parse(String.format(Locale.ROOT, "%02d/%02d/%s", Integer.parseInt(p[0]),
                        Integer.parseInt(p[1]), p[2]), FECHA);
            }
        } catch (java.time.DateTimeException e) {
            return null;
        }
        return null;
    }

    public static String fecha(LocalDate fecha) {
        return fecha == null ? "" : fecha.format(FECHA);
    }

    /** Pausa hasta Enter para que el usuario lea un resultado largo. */
    public void continuar() {
        pedir(Estilo.gris("Presione Enter para continuar"));
    }
}
