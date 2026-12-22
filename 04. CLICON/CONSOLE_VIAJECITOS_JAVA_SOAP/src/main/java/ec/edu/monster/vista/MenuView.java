package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Tramo;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.utils.Arte;
import ec.edu.monster.vista.utils.EntradaTerminada;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.Recuadro;
import ec.edu.monster.vista.utils.Terminal;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Menú principal, el equivalente del Inicio del móvil: búsqueda, Mis viajes, la reserva en curso con su cuenta
 * regresiva y los accesos a Verificar boleto, Rutas, Oficinas y Convertir moneda. Ningún error cierra la
 * aplicación: una excepción no prevista se informa y el menú sigue.
 */
public class MenuView extends Pantalla {

    static final String ERROR_INESPERADO = "Ocurrió un error inesperado. Intente nuevamente.";

    private final LoginView login;

    public MenuView(AplicacionTerminal app, Terminal t) {
        super(app, t);
        this.login = new LoginView(app, t);
    }

    // revisado y aprobado por Marcos Escobar
    public void mostrar() {
        t.vacia();
        t.linea(Arte.logo());
        t.vacia();
        t.linea(Arte.monstruo("¡Hola! ¿A dónde vamos hoy?"));
        t.linea(Estilo.gris("  Servidor: " + app.getUrlBase()));
        while (true) {
            CarritoControlador carrito = app.crearCarritoControlador();
            reservaVencida(carrito);
            boolean sesion = app.getSesion().estaAutenticado();
            boolean reserva = sesion && carrito.actual() != null;
            t.titulo("INICIO", estadoReserva(carrito));
            t.linea(sesion ? Estilo.verde("● ") + "Sesión de " + Estilo.negrita(app.getSesion().getSesion().getUsuario())
                    : Estilo.gris("○ Sin sesión"));
            if (reserva) {
                t.linea(tarjetaReserva(carrito));
            }
            t.vacia();
            t.linea("1. Buscar vuelos");
            t.linea("2. Mis viajes");
            t.linea("3. Verificar boleto");
            t.linea("4. Rutas entre ciudades");
            t.linea("5. Oficinas");
            t.linea("6. Convertir moneda");
            t.linea(sesion ? "7. Cerrar sesión" : "7. Iniciar sesión");
            if (reserva) {
                t.linea("8. Retomar reserva");
                t.linea("9. Cancelar reserva");
            }
            t.linea("10. Ver todos los vuelos");
            t.linea("0. Salir");
            String opcion = t.pedir("\nSeleccione una opción");
            if ("0".equals(opcion)) {
                t.vacia();
                t.linea(Arte.monstruo("¡Hasta pronto! Gracias por viajar con Viajecitos."));
                return;
            }
            try {
                atender(opcion, reserva, sesion);
            } catch (EntradaTerminada e) {
                throw e;
            } catch (RuntimeException e) {
                t.error(ERROR_INESPERADO);
            }
        }
    }

    private void atender(String opcion, boolean reserva, boolean sesion) {
        switch (opcion) {
            case "1":
                new BusquedaView(app, t).mostrar();
                break;
            case "2":
                new MisViajesView(app, t).mostrar();
                break;
            case "3":
                new VerificarView(app, t).mostrar();
                break;
            case "4":
                new RutasView(app, t).mostrar();
                break;
            case "5":
                new OficinasView(app, t).mostrar();
                break;
            case "6":
                new ConversionView(app, t).mostrar();
                break;
            case "7":
                if (!sesion) {
                    login.mostrar();
                } else if (t.confirmar("¿Cerrar la sesión de " + app.getSesion().getSesion().getUsuario() + "?",
                        true)) {
                    login.cerrarSesion();
                }
                break;
            case "8":
                if (reserva) {
                    retomar();
                    break;
                }
                t.error(Terminal.OPCION_INVALIDA);
                break;
            case "9":
                if (reserva) {
                    cancelar();
                    break;
                }
                t.error(Terminal.OPCION_INVALIDA);
                break;
            case "10":
                Vuelo vuelo = new CatalogoVuelosView(app, t).elegir();
                if (vuelo != null) {
                    new BusquedaView(app, t).mostrar(vuelo);
                }
                break;
            default:
                t.error(Terminal.OPCION_INVALIDA);
        }
    }

    /** «Reserva en curso» con los vuelos del carrito. */
    private String tarjetaReserva(CarritoControlador carrito) {
        List<String> lineas = new ArrayList<>();
        for (Tramo tramo : carrito.actual().getTramos()) {
            Vuelo v = tramo.getVuelo();
            lineas.add(v.getNumero() + "  " + v.getOrigen() + " → " + v.getDestino() + Estilo.gris("  ·  "
                    + Formato.fechaCorta(v.getSalida().toLocalDate()) + " " + Formato.hora(v.getSalida())));
        }
        String estado = estadoReserva(carrito);
        lineas.add(estado.isEmpty() ? Estilo.gris("Sin asientos retenidos todavía") : estado);
        return Recuadro.de(Recuadro.Marco.SIMPLE, "Reserva en curso", 40, lineas);
    }

    // revisado y aprobado por Marcos Escobar
    /** Como «Retomar» del móvil: consulta el carrito y abre Pago si todos tienen asiento, o el paso pendiente. */
    private void retomar() {
        CarritoControlador carrito = app.crearCarritoControlador();
        t.procesando();
        Resultado<Carrito> r = carrito.consultar();
        if (!r.isExito()) {
            fallo(r);
            return;
        }
        new CompraFlujo(app, t).ejecutar(CompraFlujo.pasoParaRetomar(r.getDatos()));
    }

    private void cancelar() {
        if (!t.confirmar("Se liberarán los asientos retenidos. ¿Cancelar la reserva?", false)) {
            return;
        }
        t.procesando();
        Resultado<Carrito> r = app.crearCarritoControlador().cancelar();
        if (r.isExito()) {
            t.exito("Reserva cancelada");
        } else {
            fallo(r);
        }
    }
}
