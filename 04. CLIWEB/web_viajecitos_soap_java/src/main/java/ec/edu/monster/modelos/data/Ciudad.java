package ec.edu.monster.modelos.data;

// revisado y aprobado por Marcos Escobar
/** Ciudad con aeropuerto: código IATA, nombre y coordenadas del aeropuerto. */
public class Ciudad {
    private final String codigo;
    private final String nombre;
    private final String provincia;
    private final String pais;
    private final double latitud;
    private final double longitud;

    public Ciudad(String codigo, String nombre, String provincia, String pais, double latitud, double longitud) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.provincia = provincia;
        this.pais = pais;
        this.latitud = latitud;
        this.longitud = longitud;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getProvincia() {
        return provincia;
    }

    public String getPais() {
        return pais;
    }

    public double getLatitud() {
        return latitud;
    }

    public double getLongitud() {
        return longitud;
    }

    public boolean tieneUbicacion() {
        return !Double.isNaN(latitud) && !Double.isNaN(longitud);
    }
}
