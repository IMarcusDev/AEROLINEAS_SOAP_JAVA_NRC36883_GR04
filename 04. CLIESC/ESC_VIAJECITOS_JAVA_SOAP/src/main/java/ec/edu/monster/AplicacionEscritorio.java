package ec.edu.monster;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controlador.ConversionControlador;
import ec.edu.monster.controlador.LoginControlador;
import ec.edu.monster.controlador.MisViajesControlador;
import ec.edu.monster.controlador.OficinasControlador;
import ec.edu.monster.controlador.RutasControlador;
import ec.edu.monster.controlador.VerificacionControlador;
import ec.edu.monster.integracion.ClienteHttpJava;
import ec.edu.monster.integracion.OsrmProveedor;
import ec.edu.monster.modelos.interfaces.ProveedorRutas;
import ec.edu.monster.modelos.repositorios.CarritoWsRepositorio;
import ec.edu.monster.modelos.repositorios.CiudadWsRepositorio;
import ec.edu.monster.modelos.repositorios.CompraWsRepositorio;
import ec.edu.monster.modelos.repositorios.ConversionWsRepositorio;
import ec.edu.monster.modelos.repositorios.CreditoWsRepositorio;
import ec.edu.monster.modelos.repositorios.LoginWsRepositorio;
import ec.edu.monster.modelos.repositorios.VueloWsRepositorio;
import ec.edu.monster.servicios.CarritoServicio;
import ec.edu.monster.servicios.CatalogoServicio;
import ec.edu.monster.servicios.SesionServicio;
import ec.edu.monster.servicios.ViajeServicio;
import java.time.Clock;
import java.util.UUID;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
/**
 * Arma una sola vez los repositorios wsimport y los servicios, y crea los controladores, igual que
 * AplicacionTerminal en la consola. Las rutas, el reloj y las claves de pago se inyectan para las pruebas.
 */
public class AplicacionEscritorio {

    private final String urlBase;
    private final SesionServicio sesion = new SesionServicio();
    private final CatalogoServicio catalogo = new CatalogoServicio();
    private final ViajeServicio viaje = new ViajeServicio();
    private final CarritoServicio carrito = new CarritoServicio();
    private final Clock reloj;
    private final Supplier<String> claves;

    private final LoginWsRepositorio loginRepositorio;
    private final VueloWsRepositorio vueloRepositorio;
    private final CiudadWsRepositorio ciudadRepositorio;
    private final ConversionWsRepositorio conversionRepositorio;
    private final CarritoWsRepositorio carritoRepositorio;
    private final CompraWsRepositorio compraRepositorio;
    private final CreditoWsRepositorio creditoRepositorio;
    private final ProveedorRutas rutas;

    // revisado y aprobado por Marcos Escobar
    public AplicacionEscritorio(String urlBase, ProveedorRutas rutas, Clock reloj, Supplier<String> claves) {
        this.urlBase = SoapConfig.normalizarUrl(urlBase);
        this.reloj = reloj;
        this.claves = claves;
        this.rutas = rutas;
        loginRepositorio = new LoginWsRepositorio(this.urlBase);
        vueloRepositorio = new VueloWsRepositorio(this.urlBase);
        ciudadRepositorio = new CiudadWsRepositorio(this.urlBase);
        conversionRepositorio = new ConversionWsRepositorio(this.urlBase);
        carritoRepositorio = new CarritoWsRepositorio(this.urlBase);
        compraRepositorio = new CompraWsRepositorio(this.urlBase);
        creditoRepositorio = new CreditoWsRepositorio(this.urlBase);
    }

    // revisado y aprobado por Marcos Escobar
    /** La aplicación real: SOAP por HTTP, OSRM público, hora del equipo y claves UUID. */
    public static AplicacionEscritorio crear(String urlBase) {
        return new AplicacionEscritorio(urlBase, new OsrmProveedor(new ClienteHttpJava(SoapConfig.AGENTE_USUARIO)),
                Clock.systemDefaultZone(), () -> UUID.randomUUID().toString());
    }

    public String getUrlBase() {
        return urlBase;
    }

    public Clock getReloj() {
        return reloj;
    }

    public SesionServicio getSesion() {
        return sesion;
    }

    public CatalogoServicio getCatalogo() {
        return catalogo;
    }

    public ViajeServicio getViaje() {
        return viaje;
    }

    public CarritoServicio getCarrito() {
        return carrito;
    }

    public LoginControlador crearLoginControlador() {
        return new LoginControlador(loginRepositorio, sesion);
    }

    public BusquedaControlador crearBusquedaControlador() {
        return new BusquedaControlador(vueloRepositorio, ciudadRepositorio, catalogo, reloj);
    }

    public RutasControlador crearRutasControlador() {
        return new RutasControlador(vueloRepositorio, rutas);
    }

    public OficinasControlador crearOficinasControlador() {
        return new OficinasControlador(ciudadRepositorio, rutas);
    }

    /** La verificación del QR es una operación de CompraWebService. */
    public VerificacionControlador crearVerificacionControlador() {
        return new VerificacionControlador(compraRepositorio);
    }

    public ConversionControlador crearConversionControlador() {
        return new ConversionControlador(conversionRepositorio, sesion);
    }

    public CarritoControlador crearCarritoControlador() {
        return new CarritoControlador(carritoRepositorio, creditoRepositorio, conversionRepositorio, sesion, carrito,
                reloj, claves);
    }

    public MisViajesControlador crearMisViajesControlador() {
        return new MisViajesControlador(compraRepositorio, sesion, reloj);
    }
}
