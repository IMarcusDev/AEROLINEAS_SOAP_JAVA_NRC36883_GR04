package ec.edu.monster.modelos.data;

// revisado y aprobado por Marcos Escobar
/**
 * Pasajeros que se buscan: al menos un adulto, hasta 9 en total y un adulto distinto por infante
 * (reglas 5.1, las mismas que valida el carrito en el servidor).
 */
public final class ConteoPasajeros {
    public static final int MAXIMO = 9;

    private final int adultos;
    private final int ninos;
    private final int infantes;

    public ConteoPasajeros(int adultos, int ninos, int infantes) {
        this.adultos = adultos;
        this.ninos = ninos;
        this.infantes = infantes;
    }

    public static ConteoPasajeros unAdulto() {
        return new ConteoPasajeros(1, 0, 0);
    }

    public int getAdultos() {
        return adultos;
    }

    public int getNinos() {
        return ninos;
    }

    public int getInfantes() {
        return infantes;
    }

    public int total() {
        return adultos + ninos + infantes;
    }

    /** Pasajeros que ocupan asiento: los infantes viajan en brazos. */
    public int conAsiento() {
        return adultos + ninos;
    }

    public boolean puedeAgregarAdulto() {
        return total() < MAXIMO;
    }

    public boolean puedeAgregarNino() {
        return total() < MAXIMO;
    }

    public boolean puedeAgregarInfante() {
        return total() < MAXIMO && infantes < adultos;
    }

    /** Un adulto se puede quitar si queda al menos uno y siguen alcanzando para los infantes. */
    public boolean puedeQuitarAdulto() {
        return adultos > 1 && adultos - 1 >= infantes;
    }

    public ConteoPasajeros conAdultos(int valor) {
        return new ConteoPasajeros(valor, ninos, infantes);
    }

    public ConteoPasajeros conNinos(int valor) {
        return new ConteoPasajeros(adultos, valor, infantes);
    }

    public ConteoPasajeros conInfantes(int valor) {
        return new ConteoPasajeros(adultos, ninos, valor);
    }

    /** Mensaje de la primera regla que no se cumple, o null si el conteo es válido. */
    public String error() {
        if (adultos < 1) {
            return "Debe viajar al menos un adulto";
        }
        if (ninos < 0 || infantes < 0 || total() > MAXIMO) {
            return "El carrito admite hasta 9 pasajeros";
        }
        if (infantes > adultos) {
            return "Cada infante debe viajar con un adulto distinto";
        }
        return null;
    }

    @Override
    public boolean equals(Object otro) {
        if (!(otro instanceof ConteoPasajeros)) {
            return false;
        }
        ConteoPasajeros c = (ConteoPasajeros) otro;
        return adultos == c.adultos && ninos == c.ninos && infantes == c.infantes;
    }

    @Override
    public int hashCode() {
        return adultos * 100 + ninos * 10 + infantes;
    }
}
