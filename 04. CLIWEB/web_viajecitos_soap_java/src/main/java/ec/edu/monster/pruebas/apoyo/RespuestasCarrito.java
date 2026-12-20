package ec.edu.monster.pruebas.apoyo;

// revisado y aprobado por Marcos Escobar
/**
 * Respuestas reales de CarritoWebService, CompraWebService y CreditoWebService grabadas contra Payara y
 * MariaDB local (compra a crédito de ana en CO103, PNR FASJMR), recortadas para las pruebas.
 */
public final class RespuestasCarrito {

    public static final String ID = "17116ce5-38e8-4c91-9b5c-72d9faded032";

    private static final String VUELO = "<vuelo><idVuelo>3</idVuelo><numeroVuelo>CO103</numeroVuelo>"
            + "<ciudadOrigen>UIO</ciudadOrigen><ciudadDestino>GYE</ciudadDestino>"
            + "<horaSalida>2026-12-20T17:00</horaSalida><horaLlegada>2026-12-20T17:55</horaLlegada>"
            + "<valor>178.00</valor><capacidad>180</capacidad><modeloAvion>Airbus A320</modeloAvion>"
            + "<asientosLibres>89</asientosLibres><duracionMinutos>55</duracionMinutos></vuelo>";

    private static final String PASAJEROS = "<pasajeros><numero>1</numero><nombres>Ana Torres</nombres>"
            + "<tipoDocumento>CEDULA</tipoDocumento><numeroDocumento>1710034065</numeroDocumento>"
            + "<fechaNacimiento>1990-05-14</fechaNacimiento><tipoPasajero>ADULTO</tipoPasajero>"
            + "<esTitular>true</esTitular></pasajeros>"
            + "<pasajeros><numero>2</numero><nombres>Mateo Torres</nombres><tipoDocumento>CEDULA</tipoDocumento>"
            + "<numeroDocumento>1750987651</numeroDocumento><fechaNacimiento>2018-03-01</fechaNacimiento>"
            + "<tipoPasajero>NINO</tipoPasajero><esTitular>false</esTitular></pasajeros>";

    private static final String LINEAS = "<lineas><linea>1</linea><numeroPasajero>1</numeroPasajero>"
            + "<pasajero>Ana Torres</pasajero><tipoPasajero>ADULTO</tipoPasajero><idVuelo>3</idVuelo>"
            + "<numeroVuelo>CO103</numeroVuelo><ciudadOrigen>UIO</ciudadOrigen><ciudadDestino>GYE</ciudadDestino>"
            + "<asiento>7B</asiento><clase>ECONOMICA</clase><tarifaBase>178.00</tarifaBase><descuento>0.00</descuento>"
            + "<recargo>0.00</recargo><subtotal>178.00</subtotal><idBoleto>0</idBoleto></lineas>"
            + "<lineas><linea>2</linea><numeroPasajero>2</numeroPasajero><pasajero>Mateo Torres</pasajero>"
            + "<tipoPasajero>NINO</tipoPasajero><idVuelo>3</idVuelo><numeroVuelo>CO103</numeroVuelo>"
            + "<ciudadOrigen>UIO</ciudadOrigen><ciudadDestino>GYE</ciudadDestino><asiento>7A</asiento>"
            + "<clase>ECONOMICA</clase><tarifaBase>178.00</tarifaBase><descuento>44.50</descuento>"
            + "<recargo>0.00</recargo><subtotal>133.50</subtotal><idBoleto>0</idBoleto></lineas>";

    private static final String CUOTAS = "<cuotas><numeroCuota>1</numeroCuota><fechaPago>2027-01-18</fechaPago>"
            + "<cuota>122.71</cuota><interes>4.93</interes><capital>117.78</capital><saldo>240.45</saldo></cuotas>"
            + "<cuotas><numeroCuota>2</numeroCuota><fechaPago>2027-02-18</fechaPago><cuota>122.71</cuota>"
            + "<interes>3.31</interes><capital>119.40</capital><saldo>121.05</saldo></cuotas>"
            + "<cuotas><numeroCuota>3</numeroCuota><fechaPago>2027-03-18</fechaPago><cuota>122.71</cuota>"
            + "<interes>1.66</interes><capital>121.05</capital><saldo>0.00</saldo></cuotas>";

    private RespuestasCarrito() { }

    /** crearCarrito: carrito vacío, sin retención. */
    public static String creado(String id) {
        return TransporteFalso.ok("crearCarrito", "<carrito><idCarrito>" + id + "</idCarrito><estado>ABIERTO</estado>"
                + "<creado>2026-12-18T17:29:20</creado><ahora>2026-12-18T17:29:20</ahora>"
                + "<segundosRestantes>0</segundosRestantes><extendido>false</extendido><titular>Ana Torres</titular>"
                + "<asientosNecesarios>0</asientosNecesarios><subtotal>0.00</subtotal><iva>0.00</iva>"
                + "<total>0.00</total><listoParaPagar>false</listoParaPagar></carrito>");
    }

    /** Carrito con el tramo CO103 (id 3), sin pasajeros. */
    public static String conTramo(String operacion, String id) {
        return TransporteFalso.ok(operacion, "<carrito><idCarrito>" + id + "</idCarrito><estado>ABIERTO</estado>"
                + "<creado>2026-12-18T17:29:20</creado><ahora>2026-12-18T17:29:20</ahora>"
                + "<segundosRestantes>0</segundosRestantes><extendido>false</extendido>"
                + "<tramos><orden>1</orden>" + VUELO + "</tramos><titular>Ana Torres</titular>"
                + "<asientosNecesarios>0</asientosNecesarios><subtotal>0.00</subtotal><iva>0.00</iva>"
                + "<total>0.00</total><listoParaPagar>false</listoParaPagar></carrito>");
    }

    /** asignarAsientos: 7B y 7A retenidos por 600 s, con el desglose y el total con IVA. */
    public static String asignado(String operacion) {
        return TransporteFalso.ok(operacion, "<carrito><idCarrito>" + ID + "</idCarrito><estado>ABIERTO</estado>"
                + "<creado>2026-12-18T17:29:20</creado><vence>2026-12-18T17:39:29</vence>"
                + "<ahora>2026-12-18T17:29:29</ahora><segundosRestantes>600</segundosRestantes>"
                + "<extendido>false</extendido><tramos><orden>1</orden>" + VUELO
                + "<asignaciones><numeroPasajero>1</numeroPasajero><codigoAsiento>7B</codigoAsiento></asignaciones>"
                + "<asignaciones><numeroPasajero>2</numeroPasajero><codigoAsiento>7A</codigoAsiento></asignaciones>"
                + "</tramos>" + PASAJEROS + "<titular>Ana Torres</titular><asientosNecesarios>2</asientosNecesarios>"
                + LINEAS + "<subtotal>311.50</subtotal><iva>46.73</iva><total>358.23</total>"
                + "<listoParaPagar>true</listoParaPagar></carrito>");
    }

    /** Mapa de un A320 recortado a las filas 1, 7 y 12 (la 12 es de emergencia). */
    public static String mapa() {
        StringBuilder asientos = new StringBuilder();
        asiento(asientos, "1A", "PREFERENTE", "LIBRE", 1, 'A', false, true);
        asiento(asientos, "1E", "PREFERENTE", "OCUPADO", 1, 'E', false, false);
        asiento(asientos, "7A", "ECONOMICA", "LIBRE", 7, 'A', false, true);
        asiento(asientos, "7B", "ECONOMICA", "LIBRE", 7, 'B', false, false);
        asiento(asientos, "7C", "ECONOMICA", "RETENIDO", 7, 'C', false, false);
        asiento(asientos, "12A", "ECONOMICA", "LIBRE", 12, 'A', true, true);
        asiento(asientos, "12B", "ECONOMICA", "LIBRE", 12, 'B', true, false);
        return TransporteFalso.ok("listarAsientosCarrito", "<mapa><idVuelo>3</idVuelo><modelo>Airbus A320</modelo>"
                + "<filas>30</filas><letras>ABCDEF</letras><pasilloDespuesDe>C</pasilloDespuesDe>"
                + "<filaAlaInicio>10</filaAlaInicio><filaAlaFin>18</filaAlaFin><filasEmergencia>12</filasEmergencia>"
                + "<filasEmergencia>13</filasEmergencia><filasPreferentes>4</filasPreferentes>"
                + "<recargoPreferente>0.30</recargoPreferente>" + asientos + "</mapa>");
    }

    private static void asiento(StringBuilder xml, String codigo, String clase, String estado, int fila, char letra,
                                boolean emergencia, boolean ventana) {
        xml.append("<asientos><codigo>").append(codigo).append("</codigo><clase>").append(clase)
                .append("</clase><ocupado>").append(!"LIBRE".equals(estado)).append("</ocupado><estado>")
                .append(estado).append("</estado><fila>").append(fila).append("</fila><letra>").append(letra)
                .append("</letra><salidaEmergencia>").append(emergencia).append("</salidaEmergencia><ventana>")
                .append(ventana).append("</ventana></asientos>");
    }

    public static String sugerencia() {
        return TransporteFalso.ok("sugerirAsientos", "<sugerencia><asignaciones><numeroPasajero>1</numeroPasajero>"
                + "<codigoAsiento>7B</codigoAsiento></asignaciones><asignaciones><numeroPasajero>2</numeroPasajero>"
                + "<codigoAsiento>7A</codigoAsiento></asignaciones><juntos>true</juntos></sugerencia>");
    }

    public static String amortizacion() {
        return TransporteFalso.ok("simularAmortizacion", "<idCredito>0</idCredito><plazoMeses>3</plazoMeses>"
                + "<monto>358.23</monto><tasaAnual>0.165</tasaAnual><valorCuota>122.71</valorCuota>" + CUOTAS);
    }

    private static String boleto(long id, String pasajero, String asiento, String tipo, String qr) {
        return "<boletos><idBoleto>" + id + "</idBoleto><pasajero>" + pasajero + "</pasajero>"
                + "<numeroVuelo>CO103</numeroVuelo><ciudadOrigen>UIO</ciudadOrigen><ciudadDestino>GYE</ciudadDestino>"
                + "<horaSalida>2026-12-20T17:00</horaSalida><asiento>" + asiento + "</asiento><estado>EMITIDO</estado>"
                + "<codigoReserva>FASJMR</codigoReserva><tipoPasajero>" + tipo + "</tipoPasajero>"
                + "<esInfante>false</esInfante><codigoQr>VIAJECITOS|BOLETO|" + qr + "</codigoQr><idVuelo>3</idVuelo>"
                + "<horaLlegada>2026-12-20T17:55</horaLlegada><clase>ECONOMICA</clase>"
                + "<grupoAbordaje>2</grupoAbordaje></boletos>";
    }

    /** pagarCarrito a crédito en 3 cuotas: factura 1147 con dos boletos. */
    public static String pagado() {
        return TransporteFalso.ok("pagarCarrito", "<factura><numeroFactura>1147</numeroFactura><idBoleto>1171</idBoleto>"
                + "<idCredito>13</idCredito><idVuelo>3</idVuelo><plazoMeses>3</plazoMeses><pasajero>Ana Torres</pasajero>"
                + "<numeroVuelo>CO103</numeroVuelo><ciudadOrigen>UIO</ciudadOrigen><ciudadDestino>GYE</ciudadDestino>"
                + "<horaSalida>2026-12-20T17:00</horaSalida><asiento>7B</asiento><fecha>2026-12-18T17:29:29</fecha>"
                + "<formaPago>CREDITO</formaPago><monedaReferencia>USD</monedaReferencia>"
                + "<subtotal>311.50</subtotal><iva>46.73</iva><total>358.23</total><tasa>1.0000000000</tasa>"
                + "<totalReferencia>358.23</totalReferencia><valorCuota>122.71</valorCuota>" + CUOTAS
                + "<codigoReserva>FASJMR</codigoReserva>"
                + LINEAS.replace("<lineas>", "<detalle>").replace("</lineas>", "</detalle>")
                + boleto(1171, "Ana Torres", "7B", "ADULTO", "00c90c98-40ce-4cae-a75c-782049dc557b")
                + boleto(1172, "Mateo Torres", "7A", "NINO", "310f0878-5d83-407e-9338-8aa3083dd3b6")
                + "</factura>");
    }

    /** listarMisCompras: solo cabeceras, una próxima y una del pasado. */
    public static String misCompras() {
        return TransporteFalso.ok("listarMisCompras", cabecera(1147, "FASJMR", "2026-12-20T17:00", "CREDITO", 3)
                + cabecera(1001, "QWERTY", "2026-11-02T07:00", "CONTADO", 0)
                + cabecera(1134, "KXPLMN", "2026-12-20T12:00", "CREDITO", 6));
    }

    private static String cabecera(long numero, String pnr, String salida, String forma, int plazo) {
        return "<facturas><numeroFactura>" + numero + "</numeroFactura><plazoMeses>" + plazo + "</plazoMeses>"
                + "<pasajero>Ana Torres</pasajero><numeroVuelo>CO103</numeroVuelo><ciudadOrigen>UIO</ciudadOrigen>"
                + "<ciudadDestino>GYE</ciudadDestino><horaSalida>" + salida + "</horaSalida>"
                + "<fecha>2026-10-18T17:29:29</fecha><formaPago>" + forma + "</formaPago>"
                + "<monedaReferencia>USD</monedaReferencia><subtotal>311.50</subtotal><iva>46.73</iva>"
                + "<total>358.23</total><codigoReserva>" + pnr + "</codigoReserva></facturas>";
    }
}
