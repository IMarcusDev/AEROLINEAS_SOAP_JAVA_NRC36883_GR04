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
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.repositorios.BoletoSoapRepositorio;
import ec.edu.monster.modelos.repositorios.CarritoSoapRepositorio;
import ec.edu.monster.modelos.repositorios.CiudadSoapRepositorio;
import ec.edu.monster.modelos.repositorios.CompraSoapRepositorio;
import ec.edu.monster.modelos.repositorios.ConversionSoapRepositorio;
import ec.edu.monster.modelos.repositorios.CreditoSoapRepositorio;
import ec.edu.monster.modelos.repositorios.LoginSoapRepositorio;
import ec.edu.monster.modelos.repositorios.VueloSoapRepositorio;
import ec.edu.monster.modelos.soap.SoapTransporte;
import ec.edu.monster.servicios.CarritoServicio;
import ec.edu.monster.servicios.CatalogoServicio;
import ec.edu.monster.servicios.SesionServicio;
import ec.edu.monster.servicios.ViajeServicio;
import java.time.Clock;
import java.util.UUID;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
/**
 * Arma una sola vez los repositorios SOAP y los servicios, y crea los controladores, como AplicacionViajecitos
 * en el móvil. El transporte, las rutas, el reloj y las claves de pago se inyectan para las pruebas.
 */
public class AplicacionTerminal {

    private final String urlBase;
    private final SesionServicio sesion = new SesionServicio();
    private final CatalogoServicio catalogo = new CatalogoServicio();
    private final ViajeServicio viaje = new ViajeServicio();
    private final CarritoServicio carrito = new CarritoServicio();
    private final Clock reloj;
    private final Supplier<String> claves;

    private final LoginSoapRepositorio loginRepositorio;
    private final VueloSoapRepositorio vueloRepositorio;
    private final CiudadSoapRepositorio ciudadRepositorio;
    private final ConversionSoapRepositorio conversionRepositorio;
    private final BoletoSoapRepositorio boletoRepositorio;
    private final CarritoSoapRepositorio carritoRepositorio;
    private final CompraSoapRepositorio compraRepositorio;
    private final CreditoSoapRepositorio creditoRepositorio;
    private final ProveedorRutas rutas;

    // revisado y aprobado por Marcos Escobar
    public AplicacionTerminal(String urlBase, SoapTransporte transporte, ProveedorRutas rutas, Clock reloj,
                              Supplier<String> claves) {
        this.urlBase = SoapConfig.normalizarUrl(urlBase);
        this.reloj = reloj;
        this.claves = claves;
        this.rutas = rutas;
        // La consola no consulta el estado de la red: un fallo de conexión se informa al enviar.
        VerificadorRed red = () -> false;
        loginRepositorio = new LoginSoapRepositorio(this.urlBase, transporte, red);
        vueloRepositorio = new VueloSoapRepositorio(this.urlBase, transporte, red);
        ciudadRepositorio = new CiudadSoapRepositorio(this.urlBase, transporte, red);
        conversionRepositorio = new ConversionSoapRepositorio(this.urlBase, transporte, red);
        boletoRepositorio = new BoletoSoapRepositorio(this.urlBase, transporte, red);
        carritoRepositorio = new CarritoSoapRepositorio(this.urlBase, transporte, red);
        compraRepositorio = new CompraSoapRepositorio(this.urlBase, transporte, red);
        creditoRepositorio = new CreditoSoapRepositorio(this.urlBase, transporte, red);
    }

    /** La aplicación real: SOAP por HTTP, OSRM público, hora del equipo y claves UUID. */
    public static AplicacionTerminal crear(String urlBase) {
        return new AplicacionTerminal(urlBase, new SoapTransporte(),
                new OsrmProveedor(new ClienteHttpJava(SoapConfig.AGENTE_USUARIO)), Clock.systemDefaultZone(),
                () -> UUID.randomUUID().toString());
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

    public VerificacionControlador crearVerificacionControlador() {
        return new VerificacionControlador(boletoRepositorio);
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
