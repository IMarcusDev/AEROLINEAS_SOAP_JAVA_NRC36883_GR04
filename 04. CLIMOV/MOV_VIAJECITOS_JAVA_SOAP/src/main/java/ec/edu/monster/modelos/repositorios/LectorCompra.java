package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.modelos.data.Amortizacion;
import ec.edu.monster.modelos.data.Asiento;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Cuota;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.LineaFactura;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.Pasajero;
import ec.edu.monster.modelos.data.Sugerencia;
import ec.edu.monster.modelos.data.Tramo;
import ec.edu.monster.modelos.enums.EstadoAsiento;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.modelos.soap.NodoXml;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static ec.edu.monster.modelos.repositorios.RepositorioSoap.decimal;
import static ec.edu.monster.modelos.repositorios.RepositorioSoap.entero;
import static ec.edu.monster.modelos.repositorios.RepositorioSoap.logico;
import static ec.edu.monster.modelos.repositorios.RepositorioSoap.textoOVacio;

// revisado y aprobado por Marcos Escobar
/** Lee las estructuras anidadas del carrito, el mapa del avión, la factura y la amortización. */
final class LectorCompra {

    private LectorCompra() { }

    static Carrito carrito(NodoXml c) {
        if (c == null) {
            return null;
        }
        List<Tramo> tramos = new ArrayList<>();
        for (NodoXml t : c.hijos("tramos")) {
            NodoXml vuelo = t.hijo("vuelo");
            tramos.add(new Tramo(entero(t.texto("orden"), tramos.size() + 1),
                    vuelo == null ? null : VueloSoapRepositorio.vuelo(vuelo::texto), asignaciones(t)));
        }
        List<Pasajero> pasajeros = new ArrayList<>();
        for (NodoXml p : c.hijos("pasajeros")) {
            pasajeros.add(pasajero(p));
        }
        List<LineaFactura> lineas = new ArrayList<>();
        for (NodoXml l : c.hijos("lineas")) {
            lineas.add(linea(l));
        }
        return new Carrito(textoOVacio(c.texto("idCarrito")), textoOVacio(c.texto("estado")),
                VueloSoapRepositorio.fechaHora(c.texto("vence")), entero(c.texto("segundosRestantes"), 0),
                logico(c.texto("extendido")), tramos, pasajeros, textoOVacio(c.texto("titular")),
                entero(c.texto("asientosNecesarios"), 0), lineas, decimal(c.texto("subtotal")),
                decimal(c.texto("iva")), decimal(c.texto("total")), logico(c.texto("listoParaPagar")),
                vacioANull(c.texto("aviso")));
    }

    static Map<Integer, String> asignaciones(NodoXml padre) {
        Map<Integer, String> asignaciones = new LinkedHashMap<>();
        for (NodoXml a : padre.hijos("asignaciones")) {
            int numero = entero(a.texto("numeroPasajero"), 0);
            String codigo = a.texto("codigoAsiento");
            if (numero > 0 && codigo != null && !codigo.isEmpty()) {
                asignaciones.put(numero, codigo);
            }
        }
        return asignaciones;
    }

    static Pasajero pasajero(NodoXml p) {
        String acompanante = p.texto("acompanante");
        return new Pasajero(entero(p.texto("numero"), 0), textoOVacio(p.texto("nombres")),
                textoOVacio(p.texto("tipoDocumento")), textoOVacio(p.texto("numeroDocumento")),
                fecha(p.texto("fechaNacimiento")), TipoPasajero.desde(p.texto("tipoPasajero")),
                acompanante == null || acompanante.isEmpty() ? null : entero(acompanante, 0),
                logico(p.texto("esTitular")));
    }

    static LineaFactura linea(NodoXml l) {
        return new LineaFactura(entero(l.texto("linea"), 0), entero(l.texto("numeroPasajero"), 0),
                textoOVacio(l.texto("pasajero")), TipoPasajero.desde(l.texto("tipoPasajero")),
                entero(l.texto("idVuelo"), 0), textoOVacio(l.texto("numeroVuelo")),
                textoOVacio(l.texto("ciudadOrigen")), textoOVacio(l.texto("ciudadDestino")),
                vacioANull(l.texto("asiento")), textoOVacio(l.texto("clase")), decimal(l.texto("tarifaBase")),
                decimal(l.texto("descuento")), decimal(l.texto("recargo")), decimal(l.texto("subtotal")));
    }

    static MapaAvion mapa(NodoXml m) {
        if (m == null) {
            return null;
        }
        Set<Integer> emergencia = new HashSet<>();
        for (String fila : m.textos("filasEmergencia")) {
            emergencia.add(entero(fila, 0));
        }
        List<Asiento> asientos = new ArrayList<>();
        for (NodoXml a : m.hijos("asientos")) {
            String pasajero = a.texto("numeroPasajero");
            asientos.add(new Asiento(textoOVacio(a.texto("codigo")), textoOVacio(a.texto("clase")),
                    EstadoAsiento.desde(a.texto("estado")), entero(a.texto("fila"), 0), textoOVacio(a.texto("letra")),
                    logico(a.texto("salidaEmergencia")), logico(a.texto("ventana")),
                    pasajero == null || pasajero.isEmpty() ? null : entero(pasajero, 0)));
        }
        String pasillo = textoOVacio(m.texto("pasilloDespuesDe"));
        return new MapaAvion(entero(m.texto("idVuelo"), 0), textoOVacio(m.texto("modelo")),
                entero(m.texto("filas"), 0), textoOVacio(m.texto("letras")), pasillo.isEmpty() ? 'C' : pasillo.charAt(0),
                entero(m.texto("filaAlaInicio"), 0), entero(m.texto("filaAlaFin"), 0), emergencia,
                entero(m.texto("filasPreferentes"), 0), decimal(m.texto("recargoPreferente")), asientos);
    }

    static Sugerencia sugerencia(NodoXml s) {
        if (s == null) {
            return null;
        }
        return new Sugerencia(asignaciones(s), logico(s.texto("juntos")), vacioANull(s.texto("aviso")));
    }

    static Factura factura(NodoXml f) {
        if (f == null) {
            return null;
        }
        List<LineaFactura> detalle = new ArrayList<>();
        for (NodoXml l : f.hijos("detalle")) {
            detalle.add(linea(l));
        }
        List<Boleto> boletos = new ArrayList<>();
        for (NodoXml b : f.hijos("boletos")) {
            boletos.add(boleto(b));
        }
        return new Factura(entero(f.texto("numeroFactura"), 0), textoOVacio(f.texto("codigoReserva")),
                VueloSoapRepositorio.fechaHora(f.texto("fecha")), textoOVacio(f.texto("formaPago")),
                entero(f.texto("plazoMeses"), 0), textoOVacio(f.texto("pasajero")),
                textoOVacio(f.texto("numeroVuelo")), textoOVacio(f.texto("ciudadOrigen")),
                textoOVacio(f.texto("ciudadDestino")), VueloSoapRepositorio.fechaHora(f.texto("horaSalida")),
                decimal(f.texto("subtotal")), decimal(f.texto("iva")), decimal(f.texto("total")),
                textoOVacio(f.texto("monedaReferencia")), decimal(f.texto("tasa")),
                decimal(f.texto("totalReferencia")), decimal(f.texto("valorCuota")), cuotas(f), detalle, boletos);
    }

    static Boleto boleto(NodoXml b) {
        return new Boleto(entero(b.texto("idBoleto"), 0), textoOVacio(b.texto("pasajero")),
                textoOVacio(b.texto("numeroVuelo")), textoOVacio(b.texto("ciudadOrigen")),
                textoOVacio(b.texto("ciudadDestino")), VueloSoapRepositorio.fechaHora(b.texto("horaSalida")),
                VueloSoapRepositorio.fechaHora(b.texto("horaLlegada")), vacioANull(b.texto("asiento")),
                textoOVacio(b.texto("estado")), textoOVacio(b.texto("codigoReserva")),
                logico(b.texto("esInfante")) ? TipoPasajero.INFANTE : TipoPasajero.desde(b.texto("tipoPasajero")),
                b.texto("acompanante"), textoOVacio(b.texto("codigoQr")), textoOVacio(b.texto("clase")),
                entero(b.texto("grupoAbordaje"), 0));
    }

    static List<Cuota> cuotas(NodoXml padre) {
        List<Cuota> cuotas = new ArrayList<>();
        for (NodoXml c : padre.hijos("cuotas")) {
            cuotas.add(new Cuota(entero(c.texto("numeroCuota"), 0), fecha(c.texto("fechaPago")),
                    decimal(c.texto("cuota")), decimal(c.texto("interes")), decimal(c.texto("capital")),
                    decimal(c.texto("saldo"))));
        }
        return cuotas;
    }

    static Amortizacion amortizacion(NodoXml r) {
        return new Amortizacion(entero(r.texto("plazoMeses"), 0), decimal(r.texto("monto")),
                decimal(r.texto("tasaAnual")), decimal(r.texto("valorCuota")), cuotas(r));
    }

    static LocalDate fecha(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim().substring(0, Math.min(10, texto.trim().length())));
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.trim().isEmpty() ? null : texto.trim();
    }
}
