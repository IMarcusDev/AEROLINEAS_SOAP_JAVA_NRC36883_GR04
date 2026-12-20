package ec.edu.monster.modelos.data;

import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/** Oficina o mostrador de aeropuerto de Viajecitos, tal como lo publica Cóndor. */
public class Oficina {
    private final int id;
    private final String nombre;
    private final String direccion;
    private final String ciudad;
    private final String tipo;
    private final String horario;
    private final String telefono;
    private final double latitud;
    private final double longitud;

    public Oficina(int id, String nombre, String direccion, String ciudad, String tipo, String horario,
                   String telefono, double latitud, double longitud) {
        this.id = id;
        this.nombre = nombre;
        this.direccion = direccion;
        this.ciudad = ciudad;
        this.tipo = tipo;
        this.horario = horario;
        this.telefono = telefono;
        this.latitud = latitud;
        this.longitud = longitud;
    }

    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getCiudad() {
        return ciudad;
    }

    public String getTipo() {
        return tipo;
    }

    public String getHorario() {
        return horario;
    }

    public String getTelefono() {
        return telefono;
    }

    public double getLatitud() {
        return latitud;
    }

    public double getLongitud() {
        return longitud;
    }

    public boolean esAeropuerto() {
        return tipo != null && tipo.toUpperCase(Locale.ROOT).contains("AEROPUERTO");
    }

    public boolean tieneUbicacion() {
        return !Double.isNaN(latitud) && !Double.isNaN(longitud);
    }
}
