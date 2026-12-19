package ec.edu.monster;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.vista.MenuView;
import ec.edu.monster.vista.utils.EntradaTerminada;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.Terminal;

// revisado y aprobado por Marcos Escobar
/**
 * Viajecitos Terminal. Uso: {@code java -jar CONSOLE_VIAJECITOS_JAVA_SOAP.jar [url del servidor] [--sin-color]}.
 * Sin URL se usa el servidor local de Payara.
 */
public final class Main {

    private Main() { }

    // revisado y aprobado por Marcos Escobar
    public static void main(String[] args) {
        for (String arg : args) {
            if ("--ayuda".equals(arg) || "-h".equals(arg) || "--help".equals(arg)) {
                System.out.println("Uso: java -jar CONSOLE_VIAJECITOS_JAVA_SOAP.jar [url] [--sin-color | --color]");
                System.out.println("URL por omisión: " + SoapConfig.URL_POR_OMISION);
                return;
            }
        }
        Terminal terminal = Terminal.sistema();
        Estilo.activar(Estilo.soportaColor(args, System.getenv(), Terminal.esTerminal(), Terminal.esWindows()));
        ejecutar(AplicacionTerminal.crear(url(args)), terminal);
    }

    /** La primera palabra que no es una opción; null para usar la URL por omisión. */
    public static String url(String[] args) {
        for (String arg : args) {
            if (!arg.startsWith("-")) {
                return arg;
            }
        }
        return null;
    }

    /** El menú hasta que el usuario sale o la entrada se cierra. */
    public static void ejecutar(AplicacionTerminal app, Terminal terminal) {
        try {
            new MenuView(app, terminal).mostrar();
        } catch (EntradaTerminada e) {
            terminal.linea("Hasta luego");
        }
    }
}
