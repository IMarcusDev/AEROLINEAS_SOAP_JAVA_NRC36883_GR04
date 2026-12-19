package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controlador.CuentaRegresiva;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.Terminal;
import ec.edu.monster.vista.utils.Texto;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Base de las pantallas: la aplicación, la terminal y el manejo común de sesión vencida y reserva vencida. */
abstract class Pantalla {

    static final String SESION_VENCIDA = "Su sesión venció. Inicie sesión nuevamente.";

    protected final AplicacionTerminal app;
    protected final Terminal t;

    Pantalla(AplicacionTerminal app, Terminal t) {
        this.app = app;
        this.t = t;
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Muestra el error de un resultado. Devuelve true si la pantalla debe volver al menú: la sesión venció (se
     * borra, como en el móvil) o la reserva venció o ya no existe (se borra el carrito local).
     */
    protected boolean fallo(Resultado<?> resultado) {
        if (resultado.isSesionExpirada()) {
            t.error(SESION_VENCIDA);
            app.getSesion().limpiar();
            return true;
        }
        String mensaje = resultado.getMensaje();
        if (CarritoControlador.RESERVA_VENCIDA.equals(mensaje) || CarritoControlador.SIN_CARRITO.equals(mensaje)) {
            t.error(mensaje);
            app.getCarrito().limpiar();
            return true;
        }
        t.error(mensaje == null || mensaje.isEmpty() ? "No se pudo completar la operación" : mensaje);
        return false;
    }

    // revisado y aprobado por Marcos Escobar
    /** «Reserva vence en 09:12» en amarillo y, en el último minuto, en rojo; vacío si no hay asientos retenidos. */
    protected String estadoReserva(CarritoControlador carrito) {
        if (!carrito.hayReservaAbierta()) {
            return "";
        }
        long segundos = carrito.segundosRestantes();
        String texto = "Reserva vence en " + CuentaRegresiva.texto(segundos);
        return CuentaRegresiva.enAviso(segundos) ? Estilo.rojo(texto) : Estilo.amarillo(texto);
    }

    /** «UIO Quito» con el nombre de la ciudad si está en el catálogo. */
    protected String ciudad(String codigo) {
        Ciudad c = app.getCatalogo().ciudad(codigo);
        return c == null ? codigo : codigo + " " + c.getNombre();
    }

    // revisado y aprobado por Marcos Escobar
    /** Ciudades del servidor (se piden una vez y quedan en el catálogo); null si no se pudieron cargar. */
    protected List<Ciudad> ciudades() {
        Resultado<List<Ciudad>> r = app.crearBusquedaControlador().ciudades();
        if (!r.isExito()) {
            fallo(r);
            return null;
        }
        return r.getDatos();
    }

    /** Las ciudades en una línea compacta: «UIO Quito · GYE Guayaquil · …». */
    protected void listarCiudades(List<Ciudad> lista) {
        StringBuilder sb = new StringBuilder();
        int largo = 0;
        for (Ciudad c : lista) {
            String item = Estilo.negrita(c.getCodigo()) + " " + c.getNombre();
            if (largo > 0 && largo + Texto.ancho(item) + 3 > 72) {
                t.linea(Estilo.gris("  ") + sb);
                sb.setLength(0);
                largo = 0;
            }
            if (largo > 0) {
                sb.append(Estilo.gris(" · "));
                largo += 3;
            }
            sb.append(item);
            largo += Texto.ancho(item);
        }
        if (largo > 0) {
            t.linea(Estilo.gris("  ") + sb);
        }
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Pide una ciudad por código, nombre o provincia, con el filtro del móvil. Enter vacío toma la ciudad por
     * omisión; «0» devuelve null para volver.
     */
    protected Ciudad elegirCiudad(String etiqueta, List<Ciudad> lista, String porOmision) {
        while (true) {
            String texto = t.pedir(etiqueta + (porOmision != null ? " [" + porOmision + "]" : "") + " (0 = volver)");
            if ("0".equals(texto)) {
                return null;
            }
            if (texto.isEmpty() && porOmision != null) {
                texto = porOmision;
            }
            if (texto.isEmpty()) {
                t.error("Seleccione las ciudades de origen y destino");
                continue;
            }
            for (Ciudad c : lista) {
                if (c.getCodigo().equalsIgnoreCase(texto)) {
                    return c;
                }
            }
            List<Ciudad> coincidencias = BusquedaControlador.filtrar(lista, texto);
            if (coincidencias.size() == 1) {
                return coincidencias.get(0);
            }
            if (coincidencias.isEmpty()) {
                t.error("No hay ciudades que coincidan");
            } else {
                t.aviso("Varias ciudades coinciden; escriba el código:");
                listarCiudades(coincidencias);
            }
        }
    }

    /** true si la sesión existe; si no, abre el inicio de sesión. */
    protected boolean exigirSesion(String motivo) {
        if (app.getSesion().estaAutenticado()) {
            return true;
        }
        t.aviso(motivo);
        return new LoginView(app, t).mostrar();
    }

    /** La reserva local venció según el reloj: se informa, se borra el carrito y se vuelve al menú. */
    protected boolean reservaVencida(CarritoControlador carrito) {
        if (carrito.actual() != null && app.getCarrito().getVence() != null && carrito.segundosRestantes() <= 0) {
            t.error(CarritoControlador.RESERVA_VENCIDA);
            app.getCarrito().limpiar();
            return true;
        }
        return false;
    }
}
