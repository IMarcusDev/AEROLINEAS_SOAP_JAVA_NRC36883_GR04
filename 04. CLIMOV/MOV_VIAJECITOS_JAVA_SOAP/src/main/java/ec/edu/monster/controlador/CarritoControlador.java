package ec.edu.monster.controlador;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Amortizacion;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.ErrorPasajero;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.FormularioPasajero;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sugerencia;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.interfaces.CarritoRepositorio;
import ec.edu.monster.modelos.interfaces.ConversionRepositorio;
import ec.edu.monster.modelos.interfaces.CreditoRepositorio;
import ec.edu.monster.modelos.repositorios.SoapErrores;
import ec.edu.monster.servicios.CarritoServicio;
import ec.edu.monster.servicios.SesionServicio;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
/**
 * Compra de varios pasajeros y varios vuelos: arma el carrito con los vuelos elegidos, registra los
 * pasajeros, retiene asientos, muestra la vista previa del pago y paga con una clave de idempotencia
 * que se conserva si el pago se repite por un fallo de red.
 */
public class CarritoControlador extends ControladorConSesion {

    public static final String RESERVA_VENCIDA = "Su reserva venció y los asientos fueron liberados";
    public static final String SIN_CARRITO = "Carrito no disponible";
    public static final String PLAZO_INVALIDO = "Seleccione un plazo de " + SoapConfig.PLAZO_MINIMO + " a "
            + SoapConfig.PLAZO_MAXIMO + " meses";
    private static final ZoneId ECUADOR = ZoneId.of("America/Guayaquil");

    private final CarritoRepositorio carritos;
    private final CreditoRepositorio creditos;
    private final ConversionRepositorio conversion;
    private final CarritoServicio servicio;
    private final Clock reloj;
    private final Supplier<String> nuevaClave;

    public CarritoControlador(CarritoRepositorio carritos, CreditoRepositorio creditos,
                              ConversionRepositorio conversion, SesionServicio sesion, CarritoServicio servicio,
                              Clock reloj, Supplier<String> nuevaClave) {
        super(sesion);
        this.carritos = carritos;
        this.creditos = creditos;
        this.conversion = conversion;
        this.servicio = servicio;
        this.reloj = reloj;
        this.nuevaClave = nuevaClave;
    }

    public Carrito actual() {
        return servicio.getCarrito();
    }

    /** Segundos que quedan de la retención según el reloj del teléfono (0 si no hay asientos retenidos). */
    public long segundosRestantes() {
        return CuentaRegresiva.restantes(servicio.getVence(), reloj.instant());
    }

    public boolean hayReservaAbierta() {
        return actual() != null && servicio.getVence() != null && segundosRestantes() > 0;
    }

    public LocalDate hoy() {
        return LocalDate.now(reloj.withZone(ECUADOR));
    }

    /**
     * Abre el carrito con los vuelos elegidos. Si el servidor devuelve un carrito abierto con esos mismos
     * vuelos, se retoma (conserva pasajeros y asientos); si tiene otros vuelos, se cancela y se abre uno nuevo.
     */
    public Resultado<Carrito> iniciar(List<Vuelo> vuelos) {
        if (!haySesion()) {
            return Resultado.sesionExpirada(MENSAJE_SESION_EXPIRADA);
        }
        List<Integer> ids = new ArrayList<>();
        for (Vuelo vuelo : vuelos) {
            ids.add(vuelo.getId());
        }
        Resultado<Carrito> creado = guardar(carritos.crear(getToken()));
        if (!creado.isExito()) {
            return creado;
        }
        Carrito carrito = creado.getDatos();
        if (carrito.idsVuelos().equals(ids)) {
            return creado;
        }
        if (!carrito.getTramos().isEmpty()) {
            Resultado<Carrito> cancelado = guardar(carritos.cancelar(getToken(), carrito.getId()));
            if (!cancelado.isExito()) {
                return cancelado;
            }
            creado = guardar(carritos.crear(getToken()));
            if (!creado.isExito()) {
                return creado;
            }
        }
        Resultado<Carrito> actual = creado;
        for (Integer id : ids) {
            actual = guardar(carritos.agregarTramo(getToken(), actual.getDatos().getId(), id));
            if (!actual.isExito()) {
                return actual;
            }
        }
        return actual;
    }

    /** Valida en el teléfono y, si no hay errores, reemplaza la lista de pasajeros en el servidor. */
    public Resultado<Carrito> registrarPasajeros(List<FormularioPasajero> pasajeros) {
        Carrito carrito = actual();
        if (carrito == null || carrito.getTramos().isEmpty()) {
            return Resultado.error(SIN_CARRITO);
        }
        ErrorPasajero error = validar(pasajeros);
        if (error != null) {
            return Resultado.error(error.getMensaje());
        }
        return guardar(carritos.registrarPasajeros(getToken(), carrito.getId(), pasajeros));
    }

    public ErrorPasajero validar(List<FormularioPasajero> pasajeros) {
        return ValidadorPasajeros.validar(pasajeros, primerVuelo(), hoy());
    }

    /** Fecha del primer vuelo del carrito: con ella se calcula el tipo de cada pasajero. */
    public LocalDate primerVuelo() {
        Carrito carrito = actual();
        if (carrito == null || carrito.getTramos().isEmpty() || carrito.getTramos().get(0).getVuelo() == null
                || carrito.getTramos().get(0).getVuelo().getSalida() == null) {
            return hoy();
        }
        return carrito.getTramos().get(0).getVuelo().getSalida().toLocalDate();
    }

    public Resultado<MapaAvion> mapa(int idVuelo) {
        Carrito carrito = actual();
        if (carrito == null) {
            return Resultado.error(SIN_CARRITO);
        }
        return revisar(carritos.mapa(getToken(), carrito.getId(), idVuelo));
    }

    public Resultado<Sugerencia> sugerir(int idVuelo, boolean incluirPreferente) {
        Carrito carrito = actual();
        if (carrito == null) {
            return Resultado.error(SIN_CARRITO);
        }
        return revisar(carritos.sugerir(getToken(), carrito.getId(), idVuelo, incluirPreferente));
    }

    public Resultado<Carrito> asignar(int idVuelo, Map<Integer, String> asignaciones) {
        Carrito carrito = actual();
        if (carrito == null) {
            return Resultado.error(SIN_CARRITO);
        }
        return guardar(carritos.asignar(getToken(), carrito.getId(), idVuelo, asignaciones));
    }

    public Resultado<Carrito> extender() {
        Carrito carrito = actual();
        if (carrito == null) {
            return Resultado.error(SIN_CARRITO);
        }
        return guardar(carritos.extender(getToken(), carrito.getId()));
    }

    public Resultado<Carrito> consultar() {
        Carrito carrito = actual();
        if (carrito == null) {
            return Resultado.error(SIN_CARRITO);
        }
        return guardar(carritos.consultar(getToken(), carrito.getId()));
    }

    public Resultado<Carrito> cancelar() {
        Carrito carrito = actual();
        if (carrito == null) {
            return Resultado.error(SIN_CARRITO);
        }
        Resultado<Carrito> resultado = revisar(carritos.cancelar(getToken(), carrito.getId()));
        servicio.limpiar();
        return resultado;
    }

    /** Vista previa de la tabla de amortización sobre el total del carrito. */
    public Resultado<Amortizacion> amortizacion(int plazoMeses) {
        Carrito carrito = actual();
        if (carrito == null || carrito.getTotal() == null) {
            return Resultado.error(SIN_CARRITO);
        }
        if (!plazoValido(plazoMeses)) {
            return Resultado.error(PLAZO_INVALIDO);
        }
        return creditos.simular(carrito.getTotal(), plazoMeses);
    }

    /** Equivalente del total en la moneda de referencia; en USD no hace falta consultar la tasa. */
    public Resultado<Conversion> equivalente(String moneda) {
        Carrito carrito = actual();
        if (carrito == null || carrito.getTotal() == null) {
            return Resultado.error(SIN_CARRITO);
        }
        if (SoapConfig.MONEDAS[0].equals(moneda)) {
            return Resultado.ok(new Conversion(carrito.getTotal(), moneda, moneda, BigDecimal.ONE,
                    carrito.getTotal()), "");
        }
        return revisarSesion(conversion.convertir(getToken(), carrito.getTotal(), moneda));
    }

    public static boolean plazoValido(int plazo) {
        return plazo >= SoapConfig.PLAZO_MINIMO && plazo <= SoapConfig.PLAZO_MAXIMO;
    }

    /**
     * Paga el carrito. La clave de idempotencia se crea una vez por intento y solo se descarta cuando el
     * servidor respondió: si la respuesta se perdió en la red, repetir el pago devuelve la misma factura.
     */
    public Resultado<Factura> pagar(FormaPago forma, int plazoMeses, String moneda) {
        Carrito carrito = actual();
        if (carrito == null) {
            return Resultado.error(SIN_CARRITO);
        }
        if (forma == FormaPago.CREDITO && !plazoValido(plazoMeses)) {
            return Resultado.error(PLAZO_INVALIDO);
        }
        String clave = servicio.getClavePago();
        if (clave == null) {
            clave = nuevaClave.get();
            servicio.setClavePago(clave);
        }
        Resultado<Factura> resultado = revisarSesion(carritos.pagar(getToken(), carrito.getId(), forma,
                forma == FormaPago.CREDITO ? plazoMeses : 0, moneda, clave));
        if (resultado.isExito()) {
            servicio.setUltimaCompra(resultado.getDatos());
            servicio.limpiar();
        } else if (RESERVA_VENCIDA.equals(resultado.getMensaje()) || SIN_CARRITO.equals(resultado.getMensaje())) {
            servicio.limpiar();
        } else if (!falloDeRed(resultado)) {
            servicio.setClavePago(null);
        }
        return resultado;
    }

    public Factura ultimaCompra() {
        return servicio.getUltimaCompra();
    }

    /** Sin conexión o sin respuesta del servidor: no se sabe si el pago llegó, así que se conserva la clave. */
    static boolean falloDeRed(Resultado<?> resultado) {
        String mensaje = resultado.getMensaje();
        return !resultado.isSesionExpirada() && mensaje != null
                && (mensaje.startsWith(SoapErrores.SIN_CONEXION) || mensaje.startsWith(SoapErrores.SIN_SERVIDOR)
                || mensaje.startsWith(SoapErrores.RESPUESTA_INCOMPLETA));
    }

    /** Guarda el carrito recibido; si el servidor informa que venció, lo descarta. */
    private Resultado<Carrito> guardar(Resultado<Carrito> resultado) {
        revisar(resultado);
        if (resultado.isExito() && resultado.getDatos() != null) {
            servicio.actualizar(resultado.getDatos(), Instant.now(reloj));
        } else if (resultado.isExito()) {
            return Resultado.error(SoapErrores.RESPUESTA_INCOMPLETA);
        }
        return resultado;
    }

    private <T> Resultado<T> revisar(Resultado<T> resultado) {
        revisarSesion(resultado);
        if (resultado.isSesionExpirada() || RESERVA_VENCIDA.equals(resultado.getMensaje())
                || SIN_CARRITO.equals(resultado.getMensaje())) {
            servicio.limpiar();
        }
        return resultado;
    }
}
