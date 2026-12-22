package ec.edu.monster.web;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.config.WsConfig;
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
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.enums.Perfil;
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
import jakarta.servlet.http.HttpSession;
import java.time.Clock;
import java.time.ZoneId;
import java.util.UUID;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
/**
 * Contenedor de cada HttpSession, igual que AplicacionEscritorio: arma los repositorios wsimport y los servicios
 * del visitante y crea los controladores. Los atributos token, usuario y rol de la sesión HTTP siguen siendo la
 * fuente de la sesión (los usan AuthFilter y las páginas); {@link #de(HttpSession)} los copia en SesionServicio
 * en cada petición. Al invalidar la sesión HTTP el contenedor se descarta con ella, junto con el carrito local.
 */
public class AplicacionWeb {

    /** Atributo de la HttpSession donde vive el contenedor. */
    public static final String ATRIBUTO = "aplicacionWeb";
    public static final String ATRIBUTO_TOKEN = "token";
    public static final String ATRIBUTO_USUARIO = "usuario";
    public static final String ATRIBUTO_ROL = "rol";

    private static final ZoneId ECUADOR = ZoneId.of("America/Guayaquil");

    private final SesionServicio sesion = new SesionServicio();
    private final CatalogoServicio catalogo = new CatalogoServicio();
    private final ViajeServicio viaje = new ViajeServicio();
    private final CarritoServicio carrito = new CarritoServicio();
    private final Clock reloj;
    private final Supplier<String> claves;
    private final ProveedorRutas rutas;

    private final LoginWsRepositorio loginRepositorio;
    private final VueloWsRepositorio vueloRepositorio;
    private final CiudadWsRepositorio ciudadRepositorio;
    private final ConversionWsRepositorio conversionRepositorio;
    private final CarritoWsRepositorio carritoRepositorio;
    private final CompraWsRepositorio compraRepositorio;
    private final CreditoWsRepositorio creditoRepositorio;

    // revisado y aprobado por Marcos Escobar
    /** La URL debe llevar la barra final, como la devuelve WsConfig.urlBase(). */
    public AplicacionWeb(String urlBase, ProveedorRutas rutas, Clock reloj, Supplier<String> claves) {
        this.reloj = reloj;
        this.claves = claves;
        this.rutas = rutas;
        loginRepositorio = new LoginWsRepositorio(urlBase);
        vueloRepositorio = new VueloWsRepositorio(urlBase);
        ciudadRepositorio = new CiudadWsRepositorio(urlBase);
        conversionRepositorio = new ConversionWsRepositorio(urlBase);
        carritoRepositorio = new CarritoWsRepositorio(urlBase);
        compraRepositorio = new CompraWsRepositorio(urlBase);
        creditoRepositorio = new CreditoWsRepositorio(urlBase);
    }

    // revisado y aprobado por Marcos Escobar
    /** El contenedor real: URL de WsConfig, OSRM público, hora de Ecuador y claves de pago UUID. */
    public static AplicacionWeb crear() {
        return new AplicacionWeb(WsConfig.urlBase(), new OsrmProveedor(new ClienteHttpJava(SoapConfig.AGENTE_USUARIO)),
                Clock.system(ECUADOR), () -> UUID.randomUUID().toString());
    }

    // revisado y aprobado por Marcos Escobar
    /** Contenedor de la sesión HTTP, creado la primera vez, con SesionServicio al día con los atributos. */
    public static AplicacionWeb de(HttpSession sesionHttp) {
        return de(sesionHttp, AplicacionWeb::crear);
    }

    // revisado y aprobado por Marcos Escobar
    /** Igual que {@link #de(HttpSession)}, con la fábrica que usan las pruebas. */
    public static AplicacionWeb de(HttpSession sesionHttp, Supplier<AplicacionWeb> fabrica) {
        AplicacionWeb app;
        synchronized (sesionHttp) {
            app = (AplicacionWeb) sesionHttp.getAttribute(ATRIBUTO);
            if (app == null) {
                app = fabrica.get();
                sesionHttp.setAttribute(ATRIBUTO, app);
            }
        }
        app.sincronizar(sesionHttp);
        return app;
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Copia en SesionServicio el token de la sesión HTTP. Sin token, borra la sesión y el carrito local; con un
     * token distinto del guardado (otro inicio de sesión), lo reemplaza.
     */
    public synchronized void sincronizar(HttpSession sesionHttp) {
        String token = (String) sesionHttp.getAttribute(ATRIBUTO_TOKEN);
        Sesion actual = sesion.getSesion();
        if (token == null || token.isBlank()) {
            if (actual != null) {
                sesion.limpiar();
                carrito.limpiar();
            }
            return;
        }
        if (actual == null || !token.equals(actual.getToken())) {
            if (actual != null) {
                carrito.limpiar();
            }
            sesion.iniciar(new Sesion(token, Perfil.desde((String) sesionHttp.getAttribute(ATRIBUTO_ROL)),
                    (String) sesionHttp.getAttribute(ATRIBUTO_USUARIO)));
        }
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Inicio de sesión hecho con LoginControlador: guarda la sesión y deja los atributos token, usuario y rol
     * como los deja SesionController, para que AuthFilter y las páginas la reconozcan.
     */
    public synchronized void iniciarSesion(HttpSession sesionHttp, Sesion nueva) {
        sesion.iniciar(nueva);
        sesionHttp.setAttribute(ATRIBUTO_TOKEN, nueva.getToken());
        sesionHttp.setAttribute(ATRIBUTO_USUARIO, nueva.getUsuario());
        sesionHttp.setAttribute(ATRIBUTO_ROL, nueva.getPerfil().name());
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Borra la sesión y el carrito del contenedor y los atributos de la sesión HTTP. No cancela el carrito en el
     * servidor, como el móvil al cerrar sesión. SesionController lo llama antes de invalidar la sesión.
     */
    public static void cerrarSesion(HttpSession sesionHttp) {
        AplicacionWeb app = (AplicacionWeb) sesionHttp.getAttribute(ATRIBUTO);
        sesionHttp.removeAttribute(ATRIBUTO_TOKEN);
        sesionHttp.removeAttribute(ATRIBUTO_USUARIO);
        sesionHttp.removeAttribute(ATRIBUTO_ROL);
        if (app != null) {
            synchronized (app) {
                app.sesion.limpiar();
                app.carrito.limpiar();
            }
        }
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

    public CarritoWsRepositorio getCarritoRepositorio() {
        return carritoRepositorio;
    }

    public CarritoServicio getCarrito() {
        return carrito;
    }

    // revisado y aprobado por Marcos Escobar: permite resolver vuelos por ID al iniciar el carrito tras login
    public VueloWsRepositorio getVueloRepositorio() {
        return vueloRepositorio;
    }

    public ConversionWsRepositorio getConversionRepositorio() {
        return conversionRepositorio;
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
