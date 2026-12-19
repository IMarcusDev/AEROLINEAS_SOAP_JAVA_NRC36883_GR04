package ec.edu.monster.vista.utils;

// revisado y aprobado por Marcos Escobar
/**
 * Marca de Viajecitos y el monstruo de un ojo, el toque de Monsters Inc. de los clientes de REF. Solo aparece en el
 * inicio, en los estados vacíos y en la compra confirmada, y nunca tapa información.
 */
public final class Arte {

    private static final String[][] LETRAS = {
        {"╦  ╦", "╚╗╔╝", " ╚╝ "},   // V
        {"╦", "║", "╩"},           // I
        {"╔═╗", "╠═╣", "╩ ╩"},     // A
        {" ╦", " ║", "╚╝"},        // J
        {"╔═╗", "║╣ ", "╚═╝"},     // E
        {"╔═╗", "║  ", "╚═╝"},     // C
        {"╦", "║", "╩"},           // I
        {"╔╦╗", " ║ ", " ╩ "},     // T
        {"╔═╗", "║ ║", "╚═╝"},     // O
        {"╔═╗", "╚═╗", "╚═╝"},     // S
    };

    private Arte() { }

    // revisado y aprobado por Marcos Escobar
    /** «VIAJECITOS» en letras de tres líneas, con el nombre del cliente debajo. */
    public static String logo() {
        StringBuilder sb = new StringBuilder();
        for (int fila = 0; fila < 3; fila++) {
            StringBuilder linea = new StringBuilder("  ");
            for (String[] letra : LETRAS) {
                linea.append(letra[fila]).append(' ');
            }
            sb.append(Estilo.marca(linea.toString().stripTrailing())).append('\n');
        }
        sb.append(Estilo.gris("  T E R M I N A L   ·   vuelos de Aerolíneas Cóndor"));
        return sb.toString();
    }

    /** El monstruo de un ojo con un globo de texto a su derecha. */
    public static String monstruo(String mensaje) {
        String[] cuerpo = {
            "    \\    /    ",
            "  .-'\"\"\"\"'-.  ",
            " /   .--.   \\ ",
            "|   ( @  )   |",
            "|    '--'    |",
            " \\  \\____/  / ",
            "  '-.____.-'  ",
            "    ||  ||    ",
        };
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cuerpo.length; i++) {
            String linea = "  " + Estilo.marca(cuerpo[i]);
            if (i == 3 && mensaje != null && !mensaje.isEmpty()) {
                linea += "  " + Estilo.gris("◀ ") + mensaje;
            }
            sb.append(linea.stripTrailing()).append(i == cuerpo.length - 1 ? "" : "\n");
        }
        return sb.toString();
    }

    /** Monstruo pequeño para los estados vacíos. */
    public static String vacio(String mensaje) {
        return "  " + Estilo.marca("(o)") + "  " + Estilo.gris(mensaje);
    }

    /** Confeti en texto para la única celebración: la compra confirmada. */
    public static String confeti() {
        return Estilo.amarillo("   *  .   +    .  *    .   +   *   .    *  .   +    *   .  ");
    }
}
