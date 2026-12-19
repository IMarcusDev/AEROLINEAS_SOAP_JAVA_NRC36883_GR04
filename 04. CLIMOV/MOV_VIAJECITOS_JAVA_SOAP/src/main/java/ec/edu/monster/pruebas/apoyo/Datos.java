package ec.edu.monster.pruebas.apoyo;

import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.modelos.enums.Perfil;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.servicios.SesionServicio;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

// revisado y aprobado por Marcos Escobar
/** Datos de prueba comunes: reloj fijo en Ecuador, red, sesiones, ciudades y vuelos. */
public final class Datos {

    public static final String URL = "http://servidor/WS_CONDOR_JAVA_SOAP/";
    public static final VerificadorRed CON_RED = () -> false;
    public static final VerificadorRed SIN_RED = () -> true;
    /** 18/12/2026 a las 10:00 en Ecuador. */
    public static final Clock RELOJ = Clock.fixed(
            ZonedDateTime.of(2026, 12, 18, 10, 0, 0, 0, ZoneId.of("America/Guayaquil")).toInstant(),
            ZoneId.of("America/Guayaquil"));

    private Datos() { }

    public static SesionServicio cliente() {
        SesionServicio sesion = new SesionServicio();
        sesion.iniciar(new Sesion("tok-cliente", Perfil.CLIENTE, "ana"));
        return sesion;
    }

    public static SesionServicio sinSesion() {
        return new SesionServicio();
    }

    public static Ciudad ciudad(String codigo, String nombre, double lat, double lon) {
        return new Ciudad(codigo, nombre, "", "Ecuador", lat, lon);
    }

    public static Vuelo vuelo(int id, String numero, String valor, int libres) {
        return vuelo(id, numero, valor, libres, null, LocalDateTime.of(2026, 12, 20, 7, 0));
    }

    public static Vuelo vuelo(int id, String numero, String valor, int libres, String situacion, LocalDateTime salida) {
        return new Vuelo(id, numero, "UIO", "GYE", salida, salida.plusMinutes(55), new BigDecimal(valor), 180,
                situacion, "Airbus A320", libres, 55);
    }

    public static String vueloXml(String elemento, int id, String numero, String valor, int libres) {
        return "<" + elemento + "><idVuelo>" + id + "</idVuelo><numeroVuelo>" + numero + "</numeroVuelo>"
                + "<ciudadOrigen>UIO</ciudadOrigen><ciudadDestino>GYE</ciudadDestino>"
                + "<horaSalida>2026-12-20T17:00</horaSalida><horaLlegada>2026-12-20T17:55</horaLlegada>"
                + "<valor>" + valor + "</valor><capacidad>180</capacidad><modeloAvion>Airbus A320</modeloAvion>"
                + "<asientosLibres>" + libres + "</asientosLibres><duracionMinutos>55</duracionMinutos></" + elemento + ">";
    }
}
