package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controlador.ValidadorDatos;
import ec.edu.monster.controlador.ValidadorPasajeros;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.ErrorPasajero;
import ec.edu.monster.modelos.data.FormularioPasajero;
import ec.edu.monster.modelos.data.Pasajero;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.SolicitudBusqueda;
import ec.edu.monster.modelos.enums.TipoDocumento;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.Tabla;
import ec.edu.monster.vista.utils.Terminal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/**
 * Registrar Pasajeros, con las reglas del móvil: «Yo también viajo» en el primer adulto, cédula o pasaporte
 * validados al escribirlos, tipo de pasajero calculado con la fecha del primer vuelo y el adulto que lleva a
 * cada infante. La lista completa se valida antes de enviarla y el borrador se conserva al volver.
 */
public class PasajerosView extends Pantalla {

    private final CarritoControlador carrito;
    private final List<FormularioPasajero> formularios = new ArrayList<>();
    private final List<TipoPasajero> esperados = new ArrayList<>();

    public PasajerosView(AplicacionTerminal app, Terminal t) {
        super(app, t);
        this.carrito = app.crearCarritoControlador();
    }

    // revisado y aprobado por Marcos Escobar
    CompraFlujo.Paso mostrar() {
        Carrito actual = carrito.actual();
        if (actual == null) {
            t.error(CarritoControlador.SIN_CARRITO);
            return CompraFlujo.Paso.MENU;
        }
        cargar(actual);
        for (int i = 0; i < formularios.size(); i++) {
            if (formularios.get(i) == null) {
                editar(i);
            }
        }
        while (true) {
            if (reservaVencida(carrito)) {
                return CompraFlujo.Paso.MENU;
            }
            t.titulo("PASAJEROS", estadoReserva(carrito));
            t.linea(Estilo.gris("Primer vuelo: " + Formato.fechaLarga(carrito.primerVuelo())
                    + ". El tipo de pasajero se calcula con esa fecha."));
            t.linea(resumen());
            t.linea((formularios.size() == 1 ? "1" : "1–" + formularios.size()) + ". Editar un pasajero");
            t.linea("C. Continuar a elegir asientos");
            t.linea("0. Volver");
            String opcion = t.pedir("\nSeleccione una opción").toUpperCase(Locale.ROOT);
            if ("0".equals(opcion)) {
                app.getCarrito().setBorrador(new ArrayList<>(formularios));
                return CompraFlujo.Paso.ATRAS;
            }
            if ("C".equals(opcion)) {
                CompraFlujo.Paso paso = continuar();
                if (paso != null) {
                    return paso;
                }
                continue;
            }
            int n = numero(opcion);
            if (n >= 1 && n <= formularios.size()) {
                editar(n - 1);
            } else {
                t.error(Terminal.OPCION_INVALIDA);
            }
        }
    }

    /** Borrador local, pasajeros ya registrados en el servidor o formularios vacíos según la búsqueda. */
    private void cargar(Carrito actual) {
        List<FormularioPasajero> previos = app.getCarrito().getBorrador();
        if (previos == null && !actual.getPasajeros().isEmpty()) {
            previos = new ArrayList<>();
            for (Pasajero p : actual.getPasajeros()) {
                previos.add(new FormularioPasajero(p.getNombres(), TipoDocumento.desde(p.getTipoDocumento()),
                        p.getNumeroDocumento(), p.getFechaNacimiento(), p.getAcompanante(), p.esTitular()));
            }
        }
        SolicitudBusqueda solicitud = app.getViaje().getSolicitud();
        ConteoPasajeros conteo = solicitud == null ? ConteoPasajeros.unAdulto() : solicitud.getPasajeros();
        for (int i = 0; i < conteo.getAdultos(); i++) {
            esperados.add(TipoPasajero.ADULTO);
        }
        for (int i = 0; i < conteo.getNinos(); i++) {
            esperados.add(TipoPasajero.NINO);
        }
        for (int i = 0; i < conteo.getInfantes(); i++) {
            esperados.add(TipoPasajero.INFANTE);
        }
        int total = previos != null ? previos.size() : esperados.size();
        for (int i = 0; i < total; i++) {
            formularios.add(previos == null ? null : previos.get(i));
            if (i >= esperados.size()) {
                esperados.add(TipoPasajero.ADULTO);
            }
        }
    }

    // ------------------------------------------------------------------ formulario

    // revisado y aprobado por Marcos Escobar
    /** Pide los datos de un pasajero. Cada campo se valida al escribirlo, como al salir del campo en el móvil. */
    private void editar(int i) {
        TipoPasajero esperado = esperados.get(i);
        FormularioPasajero previo = formularios.get(i);
        t.vacia();
        t.linea(Estilo.negrita("Pasajero " + (i + 1)) + Estilo.gris(" · " + esperado.getEtiqueta()
                + (esperado == TipoPasajero.ADULTO ? " (12 años o más)" : esperado == TipoPasajero.NINO
                ? " (de 2 a 11 años)" : " (menor de 2 años, en brazos)")));
        if (i == 0 && esperado == TipoPasajero.ADULTO) {
            t.linea(Estilo.gris("Yo también viajo: usamos sus datos de cliente. Si no registró su fecha de "
                    + "nacimiento, ingrésela."));
            if (t.confirmar("¿Usted también viaja?", previo != null && previo.esTitular())) {
                LocalDate nacimiento = t.pedirFechaOpcional("Fecha de nacimiento (opcional)");
                formularios.set(i, FormularioPasajero.titular(nacimiento));
                return;
            }
        }
        String nombres = pedirNombres(previo);
        TipoDocumento tipoDocumento = t.pedirEntero("Documento: 1. Cédula  2. Pasaporte", 1, 2,
                previo != null && previo.getTipoDocumento() == TipoDocumento.PASAPORTE ? 2 : 1) == 2
                ? TipoDocumento.PASAPORTE : TipoDocumento.CEDULA;
        String documento = pedirDocumento(tipoDocumento);
        LocalDate nacimiento = pedirNacimiento();
        FormularioPasajero formulario = new FormularioPasajero(nombres, tipoDocumento, documento, nacimiento, null,
                false);
        TipoPasajero tipo = ValidadorPasajeros.tipo(formulario, carrito.primerVuelo());
        t.linea(Estilo.gris("Tipo de pasajero: ") + Estilo.negrita(tipo.getEtiqueta()));
        if (tipo != esperado) {
            t.aviso("La búsqueda pedía " + esperado.getEtiqueta().toLowerCase(Locale.ROOT)
                    + "; la tarifa se calcula como " + tipo.getEtiqueta().toLowerCase(Locale.ROOT) + ".");
        }
        if (tipo == TipoPasajero.INFANTE) {
            formulario = formulario.conAcompanante(pedirAcompanante(i));
        }
        formularios.set(i, formulario);
    }

    private String pedirNombres(FormularioPasajero previo) {
        String anterior = previo == null || previo.esTitular() ? null : previo.getNombres();
        while (true) {
            String nombres = t.pedir("Nombres y apellidos" + (anterior != null ? " [" + anterior + "]" : ""));
            if (nombres.isEmpty() && anterior != null) {
                return anterior;
            }
            if (!nombres.isEmpty()) {
                return nombres;
            }
            t.error(ValidadorPasajeros.SIN_NOMBRES);
        }
    }

    private String pedirDocumento(TipoDocumento tipo) {
        while (true) {
            String numero = t.pedir(tipo.getEtiqueta()).toUpperCase(Locale.ROOT);
            boolean valido = tipo == TipoDocumento.PASAPORTE ? ValidadorDatos.pasaporteValido(numero)
                    : ValidadorDatos.cedulaValida(numero);
            if (valido) {
                return numero;
            }
            t.error(tipo == TipoDocumento.PASAPORTE ? ValidadorPasajeros.PASAPORTE : ValidadorPasajeros.CEDULA);
        }
    }

    private LocalDate pedirNacimiento() {
        LocalDate hoy = carrito.hoy();
        while (true) {
            LocalDate fecha = t.pedirFecha("Fecha de nacimiento", null);
            if (fecha != null && !fecha.isAfter(hoy) && !fecha.isBefore(hoy.minusYears(120))) {
                return fecha;
            }
            t.error(ValidadorPasajeros.NACIMIENTO);
        }
    }

    /** El adulto que lleva al infante en brazos, entre los adultos ya registrados. */
    private Integer pedirAcompanante(int indiceInfante) {
        List<Integer> adultos = new ArrayList<>();
        t.linea("Viaja en brazos de:");
        for (int j = 0; j < formularios.size(); j++) {
            if (j != indiceInfante && tipo(j) == TipoPasajero.ADULTO) {
                adultos.add(j + 1);
                t.linea("  " + (j + 1) + ". " + nombre(j));
            }
        }
        if (adultos.isEmpty()) {
            t.aviso(ValidadorPasajeros.SIN_ADULTO);
            return null;
        }
        while (true) {
            int n = t.pedirEntero("Número del adulto", 1, formularios.size(),
                    adultos.size() == 1 ? adultos.get(0) : null);
            if (adultos.contains(n)) {
                return n;
            }
            t.error("Elija un adulto de la lista");
        }
    }

    // ------------------------------------------------------------------ envío

    // revisado y aprobado por Marcos Escobar
    /** Valida en el equipo y registra en el servidor; null si hay que seguir en esta pantalla. */
    private CompraFlujo.Paso continuar() {
        for (int i = 0; i < formularios.size(); i++) {
            if (formularios.get(i) == null) {
                t.error("Pasajero " + (i + 1) + ": complete sus datos");
                return null;
            }
        }
        List<FormularioPasajero> envio = paraEnviar();
        ErrorPasajero error = carrito.validar(envio);
        if (error != null) {
            t.error((error.getIndice() >= 0 ? "Pasajero " + (error.getIndice() + 1) + ": " : "") + error.getMensaje());
            return null;
        }
        t.procesando();
        Resultado<Carrito> r = carrito.registrarPasajeros(envio);
        if (!r.isExito()) {
            return fallo(r) ? CompraFlujo.Paso.MENU : null;
        }
        app.getCarrito().setBorrador(null);
        t.exito("Pasajeros registrados");
        return CompraFlujo.Paso.SIGUIENTE;
    }

    /** El acompañante solo se envía si el pasajero es infante, como en el móvil. */
    private List<FormularioPasajero> paraEnviar() {
        List<FormularioPasajero> envio = new ArrayList<>();
        for (int i = 0; i < formularios.size(); i++) {
            FormularioPasajero f = formularios.get(i);
            envio.add(tipo(i) == TipoPasajero.INFANTE || f.esTitular() ? f : f.conAcompanante(null));
        }
        return envio;
    }

    private TipoPasajero tipo(int i) {
        FormularioPasajero f = formularios.get(i);
        if (f == null || !f.esTitular() && f.getFechaNacimiento() == null) {
            return esperados.get(i);
        }
        return ValidadorPasajeros.tipo(f, carrito.primerVuelo());
    }

    private String nombre(int i) {
        FormularioPasajero f = formularios.get(i);
        if (f != null && f.esTitular()) {
            return "Usted (" + app.getSesion().getSesion().getUsuario() + ")";
        }
        return f == null || f.getNombres() == null || f.getNombres().isEmpty() ? "Pasajero " + (i + 1) : f.getNombres();
    }

    private String resumen() {
        Tabla tabla = new Tabla("N.º", "Pasajero", "Tipo", "Documento", "Nacimiento", "Viaja con").derecha(0);
        for (int i = 0; i < formularios.size(); i++) {
            FormularioPasajero f = formularios.get(i);
            if (f == null) {
                tabla.fila(String.valueOf(i + 1), Estilo.gris("Sin completar"), esperados.get(i).getEtiqueta(),
                        "", "", "");
                continue;
            }
            String documento = f.esTitular() ? Estilo.gris("datos del cliente")
                    : f.getTipoDocumento().getEtiqueta() + " " + f.getNumeroDocumento();
            Integer con = f.getAcompanante();
            tabla.fila(String.valueOf(i + 1), nombre(i), tipo(i).getEtiqueta(), documento,
                    f.getFechaNacimiento() == null ? Formato.SIN_DATO : Terminal.fecha(f.getFechaNacimiento()),
                    tipo(i) == TipoPasajero.INFANTE && con != null && con >= 1 && con <= formularios.size()
                            ? nombre(con - 1) : "");
        }
        return tabla.toString();
    }

    private static int numero(String texto) {
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
