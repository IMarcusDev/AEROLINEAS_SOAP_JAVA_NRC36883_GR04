package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.CompraRepositorio;
import ec.edu.monster.servicios.SesionServicio;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Mis viajes: compras del cliente agrupadas por PNR en próximas (la más cercana primero) y pasadas. */
public class MisViajesControlador extends ControladorConSesion {

    private static final ZoneId ECUADOR = ZoneId.of("America/Guayaquil");

    /** Compras separadas según la salida del primer vuelo. */
    public static final class Viajes {
        private final List<Factura> proximos;
        private final List<Factura> pasados;

        Viajes(List<Factura> proximos, List<Factura> pasados) {
            this.proximos = Collections.unmodifiableList(proximos);
            this.pasados = Collections.unmodifiableList(pasados);
        }

        public List<Factura> getProximos() {
            return proximos;
        }

        public List<Factura> getPasados() {
            return pasados;
        }

        public boolean vacio() {
            return proximos.isEmpty() && pasados.isEmpty();
        }
    }

    private final CompraRepositorio compras;
    private final Clock reloj;

    public MisViajesControlador(CompraRepositorio compras, SesionServicio sesion, Clock reloj) {
        super(sesion);
        this.compras = compras;
        this.reloj = reloj;
    }

    public Resultado<Viajes> listar() {
        if (!haySesion()) {
            return Resultado.sesionExpirada(MENSAJE_SESION_EXPIRADA);
        }
        Resultado<List<Factura>> resultado = revisarSesion(compras.misCompras(getToken()));
        if (!resultado.isExito()) {
            return resultado.isSesionExpirada() ? Resultado.sesionExpirada(resultado.getMensaje())
                    : Resultado.error(resultado.getMensaje());
        }
        return Resultado.ok(agrupar(resultado.getDatos(), LocalDateTime.now(reloj.withZone(ECUADOR))), "");
    }

    public Resultado<Factura> factura(long numero) {
        if (!haySesion()) {
            return Resultado.sesionExpirada(MENSAJE_SESION_EXPIRADA);
        }
        return revisarSesion(compras.factura(getToken(), numero));
    }

    static Viajes agrupar(List<Factura> facturas, LocalDateTime ahora) {
        List<Factura> proximos = new ArrayList<>();
        List<Factura> pasados = new ArrayList<>();
        for (Factura f : facturas) {
            if (f.getSalida() != null && !f.getSalida().isBefore(ahora)) {
                proximos.add(f);
            } else {
                pasados.add(f);
            }
        }
        proximos.sort(Comparator.comparing(Factura::getSalida));
        pasados.sort(Comparator.comparing(Factura::getSalida, Comparator.nullsFirst(Comparator.naturalOrder()))
                .reversed());
        return new Viajes(proximos, pasados);
    }

    /** Público para las pruebas: la agrupación con una hora fija. */
    public static Viajes agruparPara(List<Factura> facturas, LocalDateTime ahora) {
        return agrupar(facturas, ahora);
    }
}
