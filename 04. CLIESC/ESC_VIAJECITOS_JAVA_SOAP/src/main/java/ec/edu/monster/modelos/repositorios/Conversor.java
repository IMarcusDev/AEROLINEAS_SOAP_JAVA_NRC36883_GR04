package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.modelos.data.Amortizacion;
import ec.edu.monster.modelos.data.Asiento;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.Cuota;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.LineaFactura;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.Oficina;
import ec.edu.monster.modelos.data.Pasajero;
import ec.edu.monster.modelos.data.Sugerencia;
import ec.edu.monster.modelos.data.Tramo;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.modelos.enums.EstadoAsiento;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.ws.AsientoDTO;
import ec.edu.monster.ws.AsignacionAsientoDTO;
import ec.edu.monster.ws.BoletoDTO;
import ec.edu.monster.ws.CarritoDTO;
import ec.edu.monster.ws.CiudadDTO;
import ec.edu.monster.ws.CreditoResponseDTO;
import ec.edu.monster.ws.CuotaDTO;
import ec.edu.monster.ws.DetalleFacturaDTO;
import ec.edu.monster.ws.FacturaDTO;
import ec.edu.monster.ws.MapaAvionDTO;
import ec.edu.monster.ws.OficinaDTO;
import ec.edu.monster.ws.PasajeroDTO;
import ec.edu.monster.ws.SugerenciaDTO;
import ec.edu.monster.ws.TramoDTO;
import ec.edu.monster.ws.VueloDTO;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

// revisado y aprobado por Marcos Escobar
/** Convierte los DTO generados por wsimport en los modelos de la aplicación, para que las vistas no los usen. */
final class Conversor {

    private Conversor() { }

    /** Convierte una lista sin los elementos nulos que admite el esquema (xsi:nil). */
    static <D, M> List<M> lista(List<D> dtos, Function<D, M> convertir) {
        return dtos.stream().filter(Objects::nonNull).map(convertir).toList();
    }

    static Vuelo vuelo(VueloDTO v) {
        return v == null ? null : new Vuelo(v.getIdVuelo(), texto(v.getNumeroVuelo()), texto(v.getCiudadOrigen()),
                texto(v.getCiudadDestino()), fechaHora(v.getHoraSalida()), fechaHora(v.getHoraLlegada()), v.getValor(),
                v.getCapacidad(), v.getSituacion(), texto(v.getModeloAvion()), v.getAsientosLibres(),
                v.getDuracionMinutos());
    }

    static Ciudad ciudad(CiudadDTO c) {
        return new Ciudad(texto(c.getCodigo()), texto(c.getNombre()), texto(c.getProvincia()), texto(c.getPais()),
                real(c.getLatitud()), real(c.getLongitud()));
    }

    static Oficina oficina(OficinaDTO o) {
        return new Oficina(o.getIdOficina(), texto(o.getNombre()), texto(o.getDireccion()), texto(o.getCiudad()),
                texto(o.getTipo()), texto(o.getHorario()), texto(o.getTelefono()), real(o.getLatitud()),
                real(o.getLongitud()));
    }

    static Carrito carrito(CarritoDTO c) {
        return c == null ? null : new Carrito(texto(c.getIdCarrito()), texto(c.getEstado()), fechaHora(c.getVence()),
                c.getSegundosRestantes(), c.isExtendido(), lista(c.getTramos(), Conversor::tramo),
                lista(c.getPasajeros(), Conversor::pasajero), texto(c.getTitular()), c.getAsientosNecesarios(),
                lista(c.getLineas(), Conversor::linea), c.getSubtotal(), c.getIva(), c.getTotal(),
                c.isListoParaPagar(), vacioANull(c.getAviso()));
    }

    private static Tramo tramo(TramoDTO t) {
        return new Tramo(t.getOrden(), vuelo(t.getVuelo()), asignaciones(t.getAsignaciones()));
    }

    private static Map<Integer, String> asignaciones(List<AsignacionAsientoDTO> dtos) {
        Map<Integer, String> asignaciones = new LinkedHashMap<>();
        for (AsignacionAsientoDTO a : dtos) {
            if (a != null && a.getNumeroPasajero() > 0 && vacioANull(a.getCodigoAsiento()) != null) {
                asignaciones.put(a.getNumeroPasajero(), a.getCodigoAsiento());
            }
        }
        return asignaciones;
    }

    private static Pasajero pasajero(PasajeroDTO p) {
        return new Pasajero(p.getNumero(), texto(p.getNombres()), texto(p.getTipoDocumento()),
                texto(p.getNumeroDocumento()), fecha(p.getFechaNacimiento()), TipoPasajero.desde(p.getTipoPasajero()),
                p.getAcompanante(), p.isEsTitular());
    }

    private static LineaFactura linea(DetalleFacturaDTO l) {
        return new LineaFactura(l.getLinea(), l.getNumeroPasajero(), texto(l.getPasajero()),
                TipoPasajero.desde(l.getTipoPasajero()), l.getIdVuelo(), texto(l.getNumeroVuelo()),
                texto(l.getCiudadOrigen()), texto(l.getCiudadDestino()), vacioANull(l.getAsiento()),
                texto(l.getClase()), l.getTarifaBase(), l.getDescuento(), l.getRecargo(), l.getSubtotal());
    }

    static MapaAvion mapa(MapaAvionDTO m) {
        String pasillo = m == null ? "" : texto(m.getPasilloDespuesDe());
        return m == null ? null : new MapaAvion(m.getIdVuelo(), texto(m.getModelo()), m.getFilas(),
                texto(m.getLetras()), pasillo.isEmpty() ? 'C' : pasillo.charAt(0), m.getFilaAlaInicio(),
                m.getFilaAlaFin(), new HashSet<>(m.getFilasEmergencia()), m.getFilasPreferentes(),
                m.getRecargoPreferente(), lista(m.getAsientos(), Conversor::asiento));
    }

    private static Asiento asiento(AsientoDTO a) {
        return new Asiento(texto(a.getCodigo()), texto(a.getClase()), EstadoAsiento.desde(a.getEstado()), a.getFila(),
                texto(a.getLetra()), a.isSalidaEmergencia(), a.isVentana(), a.getNumeroPasajero());
    }

    static Sugerencia sugerencia(SugerenciaDTO s) {
        return s == null ? null : new Sugerencia(asignaciones(s.getAsignaciones()), s.isJuntos(),
                vacioANull(s.getAviso()));
    }

    static Factura factura(FacturaDTO f) {
        return f == null ? null : new Factura(f.getNumeroFactura(), texto(f.getCodigoReserva()),
                fechaHora(f.getFecha()), texto(f.getFormaPago()), f.getPlazoMeses(), texto(f.getPasajero()),
                texto(f.getNumeroVuelo()), texto(f.getCiudadOrigen()), texto(f.getCiudadDestino()),
                fechaHora(f.getHoraSalida()), f.getSubtotal(), f.getIva(), f.getTotal(),
                texto(f.getMonedaReferencia()), f.getTasa(), f.getTotalReferencia(), f.getValorCuota(),
                lista(f.getCuotas(), Conversor::cuota), lista(f.getDetalle(), Conversor::linea),
                lista(f.getBoletos(), Conversor::boleto));
    }

    static Boleto boleto(BoletoDTO b) {
        return b == null ? null : new Boleto(b.getIdBoleto(), texto(b.getPasajero()), texto(b.getNumeroVuelo()),
                texto(b.getCiudadOrigen()), texto(b.getCiudadDestino()), fechaHora(b.getHoraSalida()),
                fechaHora(b.getHoraLlegada()), vacioANull(b.getAsiento()), texto(b.getEstado()),
                texto(b.getCodigoReserva()),
                b.isEsInfante() ? TipoPasajero.INFANTE : TipoPasajero.desde(b.getTipoPasajero()), b.getAcompanante(),
                texto(b.getCodigoQr()), texto(b.getClase()), b.getGrupoAbordaje(), b.getQrPng());
    }

    private static Cuota cuota(CuotaDTO c) {
        return new Cuota(c.getNumeroCuota(), fecha(c.getFechaPago()), c.getCuota(), c.getInteres(), c.getCapital(),
                c.getSaldo());
    }

    static Amortizacion amortizacion(CreditoResponseDTO r) {
        return new Amortizacion(r.getPlazoMeses(), r.getMonto(), r.getTasaAnual(), r.getValorCuota(),
                lista(r.getCuotas(), Conversor::cuota));
    }

    static String texto(String texto) {
        return texto == null ? "" : texto;
    }

    static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private static double real(BigDecimal valor) {
        return valor == null ? Double.NaN : valor.doubleValue();
    }

    private static LocalDateTime fechaHora(String texto) {
        try {
            return texto == null || texto.isBlank() ? null : LocalDateTime.parse(texto.trim().replace(' ', 'T'));
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static LocalDate fecha(String texto) {
        try {
            return texto == null || texto.isBlank() ? null
                    : LocalDate.parse(texto.trim().substring(0, Math.min(10, texto.trim().length())));
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
