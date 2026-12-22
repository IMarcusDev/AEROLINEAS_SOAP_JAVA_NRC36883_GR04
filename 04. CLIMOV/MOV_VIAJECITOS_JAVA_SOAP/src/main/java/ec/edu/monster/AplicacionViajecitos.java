package ec.edu.monster;

import android.app.Application;
import android.content.Context;
import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controlador.ConversionControlador;
import ec.edu.monster.controlador.LoginControlador;
import ec.edu.monster.controlador.MisViajesControlador;
import ec.edu.monster.controlador.OficinasControlador;
import ec.edu.monster.controlador.RutasControlador;
import ec.edu.monster.controlador.VerificacionControlador;
import ec.edu.monster.integracion.ClienteHttpUrlConnection;
import ec.edu.monster.integracion.OsrmProveedor;
import ec.edu.monster.modelos.interfaces.BoletoRepositorio;
import ec.edu.monster.modelos.interfaces.CarritoRepositorio;
import ec.edu.monster.modelos.interfaces.CiudadRepositorio;
import ec.edu.monster.modelos.interfaces.CompraRepositorio;
import ec.edu.monster.modelos.interfaces.ConversionRepositorio;
import ec.edu.monster.modelos.interfaces.CreditoRepositorio;
import ec.edu.monster.modelos.interfaces.LoginRepositorio;
import ec.edu.monster.modelos.interfaces.ProveedorRutas;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.interfaces.VueloRepositorio;
import ec.edu.monster.modelos.repositorios.BoletoSoapRepositorio;
import ec.edu.monster.modelos.repositorios.CarritoSoapRepositorio;
import ec.edu.monster.modelos.repositorios.CiudadSoapRepositorio;
import ec.edu.monster.modelos.repositorios.CompraSoapRepositorio;
import ec.edu.monster.modelos.repositorios.ConversionSoapRepositorio;
import ec.edu.monster.modelos.repositorios.CreditoSoapRepositorio;
import ec.edu.monster.modelos.repositorios.LoginSoapRepositorio;
import ec.edu.monster.modelos.repositorios.PagoQrSoapRepositorio;
import ec.edu.monster.modelos.repositorios.VueloSoapRepositorio;
import ec.edu.monster.modelos.soap.SoapTransporte;
import ec.edu.monster.servicios.CarritoServicio;
import ec.edu.monster.servicios.CatalogoServicio;
import ec.edu.monster.servicios.EjecutorTareas;
import ec.edu.monster.servicios.RedAndroid;
import ec.edu.monster.servicios.SesionServicio;
import ec.edu.monster.servicios.ViajeServicio;
import java.time.Clock;
import java.util.UUID;
import java.util.concurrent.Executors;
import org.osmdroid.config.Configuration;

// revisado y aprobado por Marcos Escobar
/** Arma los repositorios y servicios una sola vez y crea los controladores de cada pantalla. */
public class AplicacionViajecitos extends Application {

    private SesionServicio sesion;
    private CatalogoServicio catalogo;
    private ViajeServicio viaje;
    private CarritoServicio carrito;
    private LoginRepositorio loginRepositorio;
    private VueloRepositorio vueloRepositorio;
    private CiudadRepositorio ciudadRepositorio;
    private ConversionRepositorio conversionRepositorio;
    private BoletoRepositorio boletoRepositorio;
    private CarritoRepositorio carritoRepositorio;
    private CompraRepositorio compraRepositorio;
    private CreditoRepositorio creditoRepositorio;
    private PagoQrSoapRepositorio pagoQrRepositorio;
    private ProveedorRutas rutas;
    private EjecutorTareas tareas;

    public static AplicacionViajecitos de(Context contexto) {
        return (AplicacionViajecitos) contexto.getApplicationContext();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        sesion = new SesionServicio();
        catalogo = new CatalogoServicio();
        viaje = new ViajeServicio();
        carrito = new CarritoServicio();

        SoapTransporte transporte = new SoapTransporte();
        VerificadorRed red = new RedAndroid(this);
        loginRepositorio = new LoginSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        vueloRepositorio = new VueloSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        ciudadRepositorio = new CiudadSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        conversionRepositorio = new ConversionSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        boletoRepositorio = new BoletoSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        carritoRepositorio = new CarritoSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        pagoQrRepositorio = new PagoQrSoapRepositorio(SoapConfig.URL_BASE, transporte, red, sesion);
        compraRepositorio = new CompraSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        creditoRepositorio = new CreditoSoapRepositorio(SoapConfig.URL_BASE, transporte, red);
        rutas = new OsrmProveedor(new ClienteHttpUrlConnection(SoapConfig.AGENTE_USUARIO));

        // OpenStreetMap exige un User-Agent propio para descargar las teselas.
        Configuration.getInstance().setUserAgentValue(SoapConfig.AGENTE_USUARIO);
        Configuration.getInstance().setOsmdroidBasePath(getCacheDir());
        Configuration.getInstance().setOsmdroidTileCache(getCacheDir());

        tareas = new EjecutorTareas(Executors.newCachedThreadPool());
    }

    public EjecutorTareas getTareas() {
        return tareas;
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

    public PagoQrSoapRepositorio getPagoQrRepositorio() {
        return pagoQrRepositorio;
    }

    public LoginControlador crearLoginControlador() {
        return new LoginControlador(loginRepositorio, sesion);
    }

    public BusquedaControlador crearBusquedaControlador() {
        return new BusquedaControlador(vueloRepositorio, ciudadRepositorio, catalogo, Clock.systemDefaultZone());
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

    // revisado y aprobado por Marcos Escobar: compra con carrito y Mis viajes (Fase 4)
    public CarritoControlador crearCarritoControlador() {
        return new CarritoControlador(carritoRepositorio, creditoRepositorio, conversionRepositorio, sesion, carrito,
                Clock.systemDefaultZone(), () -> UUID.randomUUID().toString());
    }

    public MisViajesControlador crearMisViajesControlador() {
        return new MisViajesControlador(compraRepositorio, sesion, Clock.systemDefaultZone());
    }
}
