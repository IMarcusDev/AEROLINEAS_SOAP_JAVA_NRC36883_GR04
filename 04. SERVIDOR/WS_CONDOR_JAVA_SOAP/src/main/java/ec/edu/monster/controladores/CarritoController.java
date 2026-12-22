package ec.edu.monster.controladores;

import com.google.zxing.WriterException;
import ec.edu.monster.config.Parametros;
import ec.edu.monster.config.ProveedorConexion;
import ec.edu.monster.modelos.data.BoletoPorEmitir;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.CompraRegistrada;
import ec.edu.monster.modelos.data.PasajeroCarrito;
import ec.edu.monster.modelos.data.Retencion;
import ec.edu.monster.modelos.data.VueloCarrito;
import ec.edu.monster.modelos.dto.AsientoDTO;
import ec.edu.monster.modelos.dto.AsignacionAsientoDTO;
import ec.edu.monster.modelos.dto.CarritoDTO;
import ec.edu.monster.modelos.dto.DetalleFacturaDTO;
import ec.edu.monster.modelos.dto.FacturaDTO;
import ec.edu.monster.modelos.dto.MapaAvionDTO;
import ec.edu.monster.modelos.dto.PagoQrResponseDTO;
import ec.edu.monster.modelos.dto.PasajeroDTO;
import ec.edu.monster.modelos.dto.SugerenciaDTO;
import ec.edu.monster.modelos.dto.TramoDTO;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.interfaces.CarritoRepository;
import ec.edu.monster.modelos.interfaces.CompraRepository;
import ec.edu.monster.modelos.interfaces.CreditoRepository;
import ec.edu.monster.modelos.repositorios.CarritoImplRepository;
import ec.edu.monster.modelos.repositorios.CompraImplRepository;
import ec.edu.monster.modelos.repositorios.CreditoImplRepository;
import ec.edu.monster.modelos.repositorios.PagoQrRepository;
import ec.edu.monster.modelos.repositorios.PagoQrRepository.Solicitud;
import ec.edu.monster.servicios.CodigoQrService;
import ec.edu.monster.servicios.ConversionService;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.SugerenciaService;
import ec.edu.monster.servicios.TarifaService;
import ec.edu.monster.servicios.TokenService;
import ec.edu.monster.servicios.Validaciones;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

// revisado y aprobado por Marcos Escobar
// Carrito de compra: de 1 a 4 vuelos en orden de fecha y de 1 a 9 pasajeros. Los asientos se retienen
// por CONDOR_MINUTOS_RETENCION minutos desde la primera asignación, con una sola extensión. Cada
// operación que cambia el carrito bloquea su fila con FOR UPDATE, y la asignación bloquea además los
// asientos en orden de código; la llave primaria de RETENCIONES_ASIENTO es la última defensa.
public class CarritoController {
    static final String VENCIDO = "Su reserva venció y los asientos fueron liberados";
    private static final int MAXIMO_TRAMOS = 4;
    private static final int MAXIMO_PASAJEROS = 9;
    private static final String PREFIJO_QR = "VIAJECITOS|PAGO|";

    private final CarritoRepository carritos;
    private final CompraRepository compras;
    private final CreditoRepository creditos;
    private final ProveedorConexion conexiones;
    private final Clock reloj;
    private final PagoQrRepository pagosQr;

    public CarritoController() {
        this(new CarritoImplRepository(), new CompraImplRepository(), new CreditoImplRepository(),
                ProveedorConexion.baseDeDatos(), Clock.system(Validaciones.ZONA));
    }

    // revisado y aprobado por Marcos Escobar
    public CarritoController(CarritoRepository carritos, CompraRepository compras, CreditoRepository creditos,
            ProveedorConexion conexiones, Clock reloj) {
        this(carritos, compras, creditos, conexiones, reloj, new PagoQrRepository());
    }

    public CarritoController(CarritoRepository carritos, CompraRepository compras, CreditoRepository creditos,
            ProveedorConexion conexiones, Clock reloj, PagoQrRepository pagosQr) {
        this.carritos = carritos;
        this.compras = compras;
        this.creditos = creditos;
        this.conexiones = conexiones;
        this.reloj = reloj;
        this.pagosQr = pagosQr;
    }

    // revisado y aprobado por Marcos Escobar
    // Un cliente tiene un solo carrito abierto: si ya tiene uno vigente se devuelve ese, con sus vuelos,
    // pasajeros y asientos; los que vencieron se marcan VENCIDO y liberan sus asientos. El bloqueo del
    // cliente evita que dos llamadas simultáneas abran dos carritos.
    public CarritoDTO crear(String token) throws SQLException {
        int cliente = cliente(token);
        LocalDateTime ahora = ahora();
        return enTransaccion(conexion -> {
            compras.bloquearCliente(conexion, cliente);
            Carrito vigente = null;
            for (String anterior : carritos.listarAbiertos(conexion, cliente)) {
                Carrito carrito = carritos.bloquear(conexion, anterior);
                if (carrito == null || !"ABIERTO".equals(carrito.estado())) {
                    continue;
                }
                if (vencido(carrito, ahora)) {
                    vencer(conexion, carrito);
                } else if (vigente == null || carrito.creado().isAfter(vigente.creado())) {
                    vigente = carrito;
                }
            }
            if (vigente != null) {
                return armar(conexion, vigente, ahora);
            }
            Carrito nuevo = new Carrito(UUID.randomUUID().toString(), cliente, "ABIERTO", ahora, null, false);
            carritos.crear(conexion, nuevo);
            return armar(conexion, nuevo, ahora);
        });
    }

    // revisado y aprobado por Marcos Escobar
    // El vuelo nuevo se agrega al final y debe salir después de que llegue el vuelo anterior.
    public CarritoDTO agregarTramo(String token, String idCarrito, int idVuelo) throws SQLException {
        int cliente = cliente(token);
        String id = Validaciones.idCarrito(idCarrito);
        LocalDateTime ahora = ahora();
        return enTransaccion(conexion -> {
            Carrito carrito = abierto(conexion, cliente, id, ahora);
            List<VueloCarrito> tramos = carritos.listarTramos(conexion, id);
            if (tramos.size() >= MAXIMO_TRAMOS) {
                throw new ErrorNegocio("El carrito admite hasta 4 vuelos");
            }
            if (tramos.stream().anyMatch(t -> t.vuelo().idVuelo == idVuelo)) {
                throw new ErrorNegocio("El vuelo ya está en el carrito");
            }
            VueloCarrito vuelo = vigente(carritos.buscarVuelo(conexion, idVuelo), ahora);
            if (!tramos.isEmpty()) {
                LocalDateTime llegadaAnterior = LocalDateTime.parse(tramos.get(tramos.size() - 1).vuelo().horaLlegada);
                if (!LocalDateTime.parse(vuelo.vuelo().horaSalida).isAfter(llegadaAnterior)) {
                    throw new ErrorNegocio("Los vuelos deben estar en orden de fecha");
                }
            }
            carritos.agregarTramo(conexion, id, tramos.size() + 1, idVuelo);
            String aviso = revisarEdades(conexion, id);
            return conAviso(armar(conexion, carrito, ahora), aviso);
        });
    }

    // revisado y aprobado por Marcos Escobar
    // Si se quita el primer vuelo cambia la fecha con la que se calcula la edad. Si con ella cambia el tipo
    // de algún pasajero, se borran los pasajeros y los asientos y el carrito lo avisa.
    public CarritoDTO quitarTramo(String token, String idCarrito, int idVuelo) throws SQLException {
        int cliente = cliente(token);
        String id = Validaciones.idCarrito(idCarrito);
        LocalDateTime ahora = ahora();
        return enTransaccion(conexion -> {
            Carrito carrito = abierto(conexion, cliente, id, ahora);
            List<VueloCarrito> tramos = carritos.listarTramos(conexion, id);
            if (tramos.stream().noneMatch(t -> t.vuelo().idVuelo == idVuelo)) {
                throw new ErrorNegocio("El vuelo no está en el carrito");
            }
            carritos.borrarRetenciones(conexion, id, idVuelo);
            carritos.quitarTramo(conexion, id, idVuelo);

            String aviso = revisarEdades(conexion, id);
            return conAviso(armar(conexion, carrito, ahora), aviso);
        });
    }

    // revisado y aprobado por Marcos Escobar
    // La edad se calcula a la fecha del primer vuelo. Si al cambiar los vuelos cambia el tipo de algún
    // pasajero (por ejemplo, un infante que ya cumplió dos años), se borran los pasajeros y sus asientos.
    private String revisarEdades(Connection conexion, String id) throws SQLException {
        List<VueloCarrito> tramos = carritos.listarTramos(conexion, id);
        List<PasajeroCarrito> pasajeros = carritos.listarPasajeros(conexion, id);
        if (tramos.isEmpty() || pasajeros.isEmpty()) {
            return null;
        }
        LocalDate primerVuelo = fechaPrimerVuelo(tramos);
        boolean cambia = pasajeros.stream().anyMatch(p ->
                !p.tipoPasajero().equals(Validaciones.tipoPasajero(p.fechaNacimiento(), primerVuelo)));
        if (!cambia) {
            return null;
        }
        carritos.borrarRetenciones(conexion, id, null);
        carritos.guardarPasajeros(conexion, id, List.of());
        return "Registre los pasajeros otra vez porque cambió la fecha del primer vuelo";
    }

    private static CarritoDTO conAviso(CarritoDTO dto, String aviso) {
        dto.aviso = aviso;
        return dto;
    }

    // revisado y aprobado por Marcos Escobar
    // Reemplaza la lista de pasajeros. El número de cada pasajero es su posición (1 a 9) y el tipo se
    // calcula con la edad a la fecha del primer vuelo. Si la lista cambia, se liberan los asientos.
    public CarritoDTO registrarPasajeros(String token, String idCarrito, List<PasajeroDTO> lista) throws SQLException {
        int cliente = cliente(token);
        String id = Validaciones.idCarrito(idCarrito);
        LocalDateTime ahora = ahora();
        List<PasajeroDTO> recibidos = lista == null ? List.of() : lista;
        if (recibidos.isEmpty()) {
            throw new ErrorNegocio("Debe viajar al menos un adulto");
        }
        if (recibidos.size() > MAXIMO_PASAJEROS) {
            throw new ErrorNegocio("El carrito admite hasta 9 pasajeros");
        }
        return enTransaccion(conexion -> {
            Carrito carrito = abierto(conexion, cliente, id, ahora);
            List<VueloCarrito> tramos = carritos.listarTramos(conexion, id);
            if (tramos.isEmpty()) {
                throw new ErrorNegocio("Agregue un vuelo al carrito");
            }
            List<PasajeroCarrito> pasajeros = validarPasajeros(conexion, cliente, recibidos,
                    fechaPrimerVuelo(tramos), ahora.toLocalDate());
            if (!pasajeros.equals(carritos.listarPasajeros(conexion, id))) {
                carritos.borrarRetenciones(conexion, id, null);
                carritos.guardarPasajeros(conexion, id, pasajeros);
            }
            return armar(conexion, carrito, ahora);
        });
    }

    // revisado y aprobado por Marcos Escobar
    public MapaAvionDTO listarAsientos(String token, String idCarrito, int idVuelo) throws SQLException {
        int cliente = cliente(token);
        String id = Validaciones.idCarrito(idCarrito);
        LocalDateTime ahora = ahora();
        return enTransaccion(conexion -> {
            abierto(conexion, cliente, id, ahora);
            VueloCarrito vuelo = tramo(conexion, id, idVuelo);
            MapaAvionDTO mapa = new MapaAvionDTO();
            mapa.idVuelo = idVuelo;
            mapa.modelo = vuelo.avion().modelo();
            mapa.filas = vuelo.avion().filas();
            mapa.letras = vuelo.avion().letras();
            mapa.pasilloDespuesDe = String.valueOf(vuelo.avion().pasilloDespuesDe());
            mapa.filaAlaInicio = vuelo.avion().filaAlaInicio();
            mapa.filaAlaFin = vuelo.avion().filaAlaFin();
            mapa.filasEmergencia = new ArrayList<>(new TreeSet<>(vuelo.avion().filasEmergencia()));
            mapa.filasPreferentes = vuelo.avion().filasPreferentes();
            mapa.recargoPreferente = Parametros.RECARGO_PREFERENTE;
            mapa.asientos = carritos.mapa(conexion, idVuelo, id, ahora);
            return mapa;
        });
    }

    // revisado y aprobado por Marcos Escobar
    // Solo sugiere; los asientos se retienen con asignarAsientos.
    public SugerenciaDTO sugerirAsientos(String token, String idCarrito, int idVuelo, boolean incluirPreferente)
            throws SQLException {
        int cliente = cliente(token);
        String id = Validaciones.idCarrito(idCarrito);
        LocalDateTime ahora = ahora();
        return enTransaccion(conexion -> {
            abierto(conexion, cliente, id, ahora);
            VueloCarrito vuelo = tramo(conexion, id, idVuelo);
            List<PasajeroCarrito> pasajeros = carritos.listarPasajeros(conexion, id);
            return SugerenciaService.sugerir(vuelo.avion(), carritos.mapa(conexion, idVuelo, id, ahora), pasajeros,
                    incluirPreferente);
        });
    }

    // revisado y aprobado por Marcos Escobar
    // Retiene un asiento por pasajero en el vuelo y reemplaza las retenciones anteriores del carrito en ese
    // vuelo. Si algún asiento está tomado no se retiene ninguno.
    public CarritoDTO asignarAsientos(String token, String idCarrito, int idVuelo, List<AsignacionAsientoDTO> lista)
            throws SQLException {
        int cliente = cliente(token);
        String id = Validaciones.idCarrito(idCarrito);
        LocalDateTime ahora = ahora();
        List<AsignacionAsientoDTO> asignaciones = lista == null ? List.of() : lista;
        return enTransaccion(conexion -> {
            Carrito carrito = abierto(conexion, cliente, id, ahora);
            vigente(tramo(conexion, id, idVuelo), ahora);
            List<PasajeroCarrito> pasajeros = carritos.listarPasajeros(conexion, id);
            Map<Integer, PasajeroCarrito> sentados = new HashMap<>();
            Set<Integer> conInfante = new HashSet<>();
            for (PasajeroCarrito pasajero : pasajeros) {
                if (pasajero.llevaAsiento()) {
                    sentados.put(pasajero.numero(), pasajero);
                } else {
                    conInfante.add(pasajero.acompanante());
                }
            }
            if (sentados.isEmpty() || asignaciones.size() != sentados.size()) {
                throw new ErrorNegocio("Asigne un asiento a cada pasajero");
            }

            Map<String, Integer> porAsiento = new HashMap<>();
            Set<Integer> numeros = new HashSet<>();
            for (AsignacionAsientoDTO asignacion : asignaciones) {
                String codigo = asignacion == null || asignacion.codigoAsiento == null ? ""
                        : asignacion.codigoAsiento.strip().toUpperCase(Locale.ROOT);
                if (asignacion == null || !sentados.containsKey(asignacion.numeroPasajero)
                        || !numeros.add(asignacion.numeroPasajero)) {
                    throw new ErrorNegocio("Asigne un asiento a cada pasajero");
                }
                if (codigo.isEmpty() || porAsiento.put(codigo, asignacion.numeroPasajero) != null) {
                    throw new ErrorNegocio("Asiento no válido para este vuelo");
                }
            }

            List<String> codigos = new ArrayList<>(new TreeSet<>(porAsiento.keySet()));
            Map<String, AsientoDTO> asientos = new HashMap<>();
            for (AsientoDTO asiento : carritos.bloquearAsientos(conexion, idVuelo, codigos)) {
                asientos.put(asiento.codigo, asiento);
            }
            for (String codigo : codigos) {
                AsientoDTO asiento = asientos.get(codigo);
                if (asiento == null) {
                    throw new ErrorNegocio("Asiento no válido para este vuelo");
                }
                PasajeroCarrito pasajero = sentados.get(porAsiento.get(codigo));
                if (asiento.salidaEmergencia && ("NINO".equals(pasajero.tipoPasajero())
                        || conInfante.contains(pasajero.numero()))) {
                    throw new ErrorNegocio("Un niño o un adulto con infante no puede ir en la salida de emergencia");
                }
            }

            carritos.borrarRetencionesVencidas(conexion, idVuelo, ahora);
            List<String> tomados = carritos.asientosTomados(conexion, idVuelo, codigos, id, ahora);
            if (!tomados.isEmpty()) {
                throw new ErrorNegocio("Asiento ocupado: " + tomados.get(0));
            }

            LocalDateTime vence = carrito.vence() != null ? carrito.vence()
                    : ahora.plusMinutes(Parametros.MINUTOS_RETENCION);
            carritos.borrarRetenciones(conexion, id, idVuelo);
            for (String codigo : codigos) {
                try {
                    carritos.insertarRetencion(conexion, id, new Retencion(idVuelo, codigo, porAsiento.get(codigo),
                            vence, asientos.get(codigo).clase));
                } catch (SQLException e) {
                    if (e.getErrorCode() == 1062) {
                        throw new ErrorNegocio("Asiento ocupado: " + codigo);
                    }
                    throw e;
                }
            }
            Carrito actualizado = carrito;
            if (carrito.vence() == null) {
                actualizado = carrito.con("ABIERTO", vence, false);
                carritos.actualizar(conexion, actualizado);
            }
            return armar(conexion, actualizado, ahora);
        });
    }

    // revisado y aprobado por Marcos Escobar
    // Una sola extensión, de CONDOR_MINUTOS_RETENCION minutos contados desde ahora.
    public CarritoDTO extenderRetencion(String token, String idCarrito) throws SQLException {
        int cliente = cliente(token);
        String id = Validaciones.idCarrito(idCarrito);
        LocalDateTime ahora = ahora();
        return enTransaccion(conexion -> {
            Carrito carrito = abierto(conexion, cliente, id, ahora);
            if (carrito.extendido()) {
                throw new ErrorNegocio("La reserva ya fue extendida");
            }
            if (carrito.vence() == null) {
                throw new ErrorNegocio("Asigne un asiento a cada pasajero");
            }
            LocalDateTime vence = ahora.plusMinutes(Parametros.MINUTOS_RETENCION);
            Carrito extendido = carrito.con("ABIERTO", vence, true);
            carritos.extenderRetenciones(conexion, id, vence);
            carritos.actualizar(conexion, extendido);
            return armar(conexion, extendido, ahora);
        });
    }

    // revisado y aprobado por Marcos Escobar
    // Devuelve el carrito en cualquier estado. Si el plazo terminó, libera los asientos y lo marca VENCIDO.
    public CarritoDTO consultar(String token, String idCarrito) throws SQLException {
        int cliente = cliente(token);
        String id = Validaciones.idCarrito(idCarrito);
        LocalDateTime ahora = ahora();
        return enTransaccion(conexion -> {
            Carrito carrito = propio(conexion, cliente, id);
            if (vencido(carrito, ahora)) {
                carrito = vencer(conexion, carrito);
            }
            return armar(conexion, carrito, ahora);
        });
    }

    // revisado y aprobado por Marcos Escobar
    public CarritoDTO cancelar(String token, String idCarrito) throws SQLException {
        int cliente = cliente(token);
        String id = Validaciones.idCarrito(idCarrito);
        LocalDateTime ahora = ahora();
        return enTransaccion(conexion -> {
            Carrito carrito = propio(conexion, cliente, id);
            if (!"ABIERTO".equals(carrito.estado())) {
                throw new ErrorNegocio("Carrito no disponible");
            }
            carritos.borrarRetenciones(conexion, id, null);
            Carrito cancelado = carrito.con("CANCELADO", carrito.vence(), carrito.extendido());
            carritos.actualizar(conexion, cancelado);
            return armar(conexion, cancelado, ahora);
        });
    }

    // revisado y aprobado por Marcos Escobar
    // Paga el carrito en una sola transacción. La clave de idempotencia hace que un reintento devuelva la
    // misma factura; el crédito se calcula sobre el total con IVA.
    public FacturaDTO pagar(String token, String idCarrito, FormaPago formaPago, int plazoMeses, String monedaReferencia,
            String claveIdempotencia) throws SQLException, InterruptedException, IOException, WriterException {
        int cliente = cliente(token);
        String id = Validaciones.idCarrito(idCarrito);
        String clave = Validaciones.claveIdempotencia(claveIdempotencia);
        if (formaPago == null) {
            throw new ErrorNegocio("Forma de pago no válida");
        }
        String moneda = monedaReferencia == null || monedaReferencia.isBlank() ? "USD"
                : ConversionService.moneda(monedaReferencia);
        int plazo = formaPago == FormaPago.CONTADO ? 0 : plazoMeses;
        Pago pago = new Pago(cliente, id, clave, formaPago, plazo, moneda);

        FacturaDTO factura;
        try (Connection conexion = conexiones.abrir()) {
            factura = repetida(conexion, pago);
        }
        if (factura == null) {
            if (formaPago == FormaPago.CREDITO) {
                CreditoController.validarPlazo(plazo);
            }
            BigDecimal tasa = ConversionService.tasa(moneda);
            LocalDateTime ahora = ahora();
            factura = enTransaccion(conexion -> {
                compras.bloquearCliente(conexion, cliente);
                FacturaDTO anterior = repetida(conexion, pago);
                return anterior != null ? anterior : emitir(conexion, pago, tasa, ahora);
            });
        }
        return EmisionCompra.conQr(factura);
    }

    public void generarPagoQr(String token, String idCarrito, String monedaReferencia, PagoQrResponseDTO respuesta)
            throws SQLException, IOException, WriterException {
        int comprador = cliente(token);
        String id = Validaciones.idCarrito(idCarrito);
        String moneda = vacio(monedaReferencia) ? "USD" : ConversionService.moneda(monedaReferencia);
        Solicitud solicitud = enTransaccion(conexion -> {
            Carrito carrito = propio(conexion, comprador, id);
            Solicitud anterior = pagosQr.porCarrito(conexion, id);
            if (anterior != null && anterior.pagado()) {
                return anterior;
            }
            LocalDateTime ahora = ahora();
            abierto(conexion, comprador, id, ahora);
            CarritoDTO datos = carritoParaQr(conexion, carrito, ahora);
            if (anterior != null && anterior.vence().equals(carrito.vence())
                    && anterior.total().compareTo(datos.total) == 0 && anterior.moneda().equals(moneda)) {
                return anterior;
            }
            Solicitud nueva = new Solicitud(id, comprador, UUID.randomUUID().toString(), datos.total, moneda,
                    carrito.vence(), false);
            pagosQr.guardar(conexion, nueva, anterior == null);
            return nueva;
        });
        datosQr(respuesta, solicitud);
        if (solicitud.pagado()) {
            respuesta.factura = facturaQr(solicitud);
        } else {
            respuesta.qrPng = CodigoQrService.generarPng(respuesta.codigo);
        }
    }

    public void consultarPagoQr(String token, String idCarrito, PagoQrResponseDTO respuesta)
            throws SQLException, IOException, WriterException {
        int comprador = cliente(token);
        String id = Validaciones.idCarrito(idCarrito);
        Solicitud solicitud = enTransaccion(conexion -> {
            Carrito carrito = propio(conexion, comprador, id);
            Solicitud qr = pagosQr.porCarrito(conexion, id);
            if (qr == null) {
                throw new ErrorNegocio("Pago QR no disponible");
            }
            if (!qr.pagado()) {
                comprobarQr(conexion, carrito, qr, ahora());
            }
            return qr;
        });
        datosQr(respuesta, solicitud);
        if (solicitud.pagado()) {
            respuesta.factura = facturaQr(solicitud);
        }
    }

    public void leerPagoQr(String token, String codigo, PagoQrResponseDTO respuesta) throws SQLException {
        cliente(token);
        Solicitud solicitud = buscarQr(codigo);
        enTransaccion(conexion -> {
            Carrito carrito = propio(conexion, solicitud.cliente(), solicitud.idCarrito());
            Solicitud qr = vigenteQr(conexion, solicitud);
            if (!qr.pagado()) {
                comprobarQr(conexion, carrito, qr, ahora());
            }
            datosQr(respuesta, qr);
            return null;
        });
    }

    public void confirmarPagoQr(String token, String codigo, PagoQrResponseDTO respuesta)
            throws SQLException, InterruptedException, IOException {
        cliente(token);
        Solicitud solicitud = buscarQr(codigo);
        if (solicitud.pagado()) {
            datosQr(respuesta, solicitud);
            return;
        }
        BigDecimal tasa = ConversionService.tasa(solicitud.moneda());
        Solicitud confirmada = enTransaccion(conexion -> {
            compras.bloquearCliente(conexion, solicitud.cliente());
            Carrito carrito = propio(conexion, solicitud.cliente(), solicitud.idCarrito());
            Solicitud qr = vigenteQr(conexion, solicitud);
            if (!qr.pagado()) {
                LocalDateTime ahora = ahora();
                comprobarQr(conexion, carrito, qr, ahora);
                emitir(conexion, pagoQr(qr), tasa, ahora);
                pagosQr.marcarPagado(conexion, qr);
            }
            return pagosQr.porCarrito(conexion, solicitud.idCarrito());
        });
        datosQr(respuesta, confirmada);
    }

    private Solicitud buscarQr(String codigo) throws SQLException {
        if (codigo == null || !codigo.matches("VIAJECITOS\\|PAGO\\|[0-9a-f-]{36}")) {
            throw new ErrorNegocio("Código QR de pago no válido");
        }
        try (Connection conexion = conexiones.abrir()) {
            Solicitud solicitud = pagosQr.porCodigo(conexion, codigo.substring(PREFIJO_QR.length()));
            if (solicitud == null) {
                throw new ErrorNegocio("Pago QR no disponible");
            }
            return solicitud;
        }
    }

    private Solicitud vigenteQr(Connection conexion, Solicitud anterior) throws SQLException {
        Solicitud qr = pagosQr.porCarrito(conexion, anterior.idCarrito());
        if (qr == null || !anterior.codigo().equals(qr.codigo())) {
            throw new ErrorNegocio("El código QR ya no está vigente");
        }
        return qr;
    }

    private CarritoDTO carritoParaQr(Connection conexion, Carrito carrito, LocalDateTime ahora) throws SQLException {
        CarritoDTO datos = armar(conexion, carrito, ahora);
        if (!datos.listoParaPagar || carrito.vence() == null) {
            throw new ErrorNegocio("Complete los pasajeros y asientos antes de generar el QR");
        }
        return datos;
    }

    private void comprobarQr(Connection conexion, Carrito carrito, Solicitud qr, LocalDateTime ahora)
            throws SQLException {
        abierto(conexion, qr.cliente(), qr.idCarrito(), ahora);
        if (!qr.vence().isAfter(ahora)) {
            throw new ErrorNegocio("El código QR venció. Genere otro desde la reserva");
        }
        if (carritoParaQr(conexion, carrito, ahora).total.compareTo(qr.total()) != 0) {
            throw new ErrorNegocio("El total de la reserva cambió. Genere otro código QR");
        }
    }

    private FacturaDTO facturaQr(Solicitud qr) throws SQLException, IOException, WriterException {
        try (Connection conexion = conexiones.abrir()) {
            return EmisionCompra.conQr(repetida(conexion, pagoQr(qr)));
        }
    }

    private static Pago pagoQr(Solicitud qr) {
        return new Pago(qr.cliente(), qr.idCarrito(), "DEUNA-" + qr.codigo(), FormaPago.CONTADO, 0, qr.moneda());
    }

    private static void datosQr(PagoQrResponseDTO respuesta, Solicitud qr) {
        respuesta.codigo = PREFIJO_QR + qr.codigo();
        respuesta.total = qr.total();
        respuesta.estadoQr = qr.pagado() ? "PAGADO" : "PENDIENTE";
    }

    private FacturaDTO emitir(Connection conexion, Pago pago, BigDecimal tasa, LocalDateTime ahora) throws SQLException {
        Carrito carrito = abierto(conexion, pago.cliente(), pago.idCarrito(), ahora);
        List<VueloCarrito> tramos = carritos.listarTramos(conexion, pago.idCarrito());
        if (tramos.isEmpty()) {
            throw new ErrorNegocio("Agregue un vuelo al carrito");
        }
        List<PasajeroCarrito> pasajeros = carritos.listarPasajeros(conexion, pago.idCarrito());
        if (pasajeros.isEmpty()) {
            throw new ErrorNegocio("Registre los pasajeros del carrito");
        }
        for (VueloCarrito tramo : tramos) {
            vigente(tramo, ahora);
        }
        List<BoletoPorEmitir> boletos = boletos(tramos, pasajeros, carritos.listarRetenciones(conexion, pago.idCarrito()));
        if (boletos.stream().anyMatch(b -> b.asiento() == null && !"INFANTE".equals(b.precio().tipoPasajero))) {
            throw new ErrorNegocio("Asigne un asiento a cada pasajero");
        }

        long numero = EmisionCompra.emitir(conexion, compras, creditos, pago.cliente(), pago.idCarrito(), pago.clave(),
                false, pasajeros, boletos, pago.formaPago(), pago.plazo(), pago.moneda(), tasa, ahora);
        carritos.borrarRetenciones(conexion, pago.idCarrito(), null);
        carritos.actualizar(conexion, carrito.con("PAGADO", carrito.vence(), carrito.extendido()));
        return EmisionCompra.consultar(conexion, compras, creditos, pago.cliente(), numero);
    }

    // revisado y aprobado por Marcos Escobar
    private FacturaDTO repetida(Connection conexion, Pago pago) throws SQLException {
        CompraRegistrada registrada = compras.buscarPorClave(conexion, pago.cliente(), pago.clave());
        if (registrada == null) {
            return null;
        }
        if (!pago.idCarrito().equals(registrada.idCarrito())) {
            throw new ErrorNegocio("Ya se realizó en otra compra");
        }
        FacturaDTO factura = EmisionCompra.consultar(conexion, compras, creditos, pago.cliente(),
                registrada.numeroFactura());
        if (!factura.formaPago.equals(pago.formaPago().name()) || factura.plazoMeses != pago.plazo()
                || !factura.monedaReferencia.equals(pago.moneda())) {
            throw new ErrorNegocio("Ya se realizó en otra compra");
        }
        return factura;
    }

    // revisado y aprobado por Marcos Escobar
    // Arma la vista del carrito con los asientos retenidos y una línea de precio por pasajero y vuelo.
    private CarritoDTO armar(Connection conexion, Carrito carrito, LocalDateTime ahora) throws SQLException {
        CarritoDTO dto = new CarritoDTO();
        dto.idCarrito = carrito.idCarrito();
        dto.estado = carrito.estado();
        dto.creado = carrito.creado().toString();
        dto.vence = carrito.vence() == null ? null : carrito.vence().toString();
        dto.ahora = ahora.toString();
        dto.extendido = carrito.extendido();
        boolean abierto = "ABIERTO".equals(carrito.estado());
        if (abierto && carrito.vence() != null) {
            dto.segundosRestantes = Math.max(0, Duration.between(ahora, carrito.vence()).getSeconds());
        }
        dto.titular = compras.titular(conexion, carrito.idCliente()).nombres();

        List<VueloCarrito> tramos = carritos.listarTramos(conexion, carrito.idCarrito());
        List<PasajeroCarrito> pasajeros = carritos.listarPasajeros(conexion, carrito.idCarrito());
        List<Retencion> retenciones = abierto ? carritos.listarRetenciones(conexion, carrito.idCarrito()) : List.of();
        for (int i = 0; i < tramos.size(); i++) {
            TramoDTO tramo = new TramoDTO();
            tramo.orden = i + 1;
            tramo.vuelo = tramos.get(i).vuelo();
            for (Retencion retencion : retenciones) {
                if (retencion.idVuelo() == tramo.vuelo.idVuelo) {
                    AsignacionAsientoDTO asignacion = new AsignacionAsientoDTO();
                    asignacion.numeroPasajero = retencion.numeroPasajero();
                    asignacion.codigoAsiento = retencion.codigoAsiento();
                    tramo.asignaciones.add(asignacion);
                }
            }
            dto.tramos.add(tramo);
        }
        for (PasajeroCarrito pasajero : pasajeros) {
            PasajeroDTO p = new PasajeroDTO();
            p.numero = pasajero.numero();
            p.nombres = pasajero.nombres();
            p.tipoDocumento = pasajero.tipoDocumento();
            p.numeroDocumento = pasajero.numeroDocumento();
            p.fechaNacimiento = pasajero.fechaNacimiento().toString();
            p.tipoPasajero = pasajero.tipoPasajero();
            p.acompanante = pasajero.acompanante();
            p.esTitular = pasajero.esTitular();
            dto.pasajeros.add(p);
        }

        long sentados = pasajeros.stream().filter(PasajeroCarrito::llevaAsiento).count();
        dto.asientosNecesarios = (int) sentados * tramos.size();
        BigDecimal subtotal = BigDecimal.ZERO.setScale(2);
        for (BoletoPorEmitir boleto : boletos(tramos, pasajeros, retenciones)) {
            boleto.precio().linea = dto.lineas.size() + 1;
            dto.lineas.add(boleto.precio());
            subtotal = subtotal.add(boleto.precio().subtotal);
        }
        dto.subtotal = subtotal;
        dto.iva = TarifaService.iva(subtotal);
        dto.total = subtotal.add(dto.iva);
        dto.listoParaPagar = abierto && !tramos.isEmpty() && !pasajeros.isEmpty()
                && retenciones.size() == dto.asientosNecesarios
                && (carrito.vence() == null || carrito.vence().isAfter(ahora));
        return dto;
    }

    // revisado y aprobado por Marcos Escobar
    // Un boleto por pasajero y vuelo, en orden de vuelo y de pasajero. El precio usa la clase del asiento
    // retenido; sin asiento todavía, la línea no lleva recargo.
    private static List<BoletoPorEmitir> boletos(List<VueloCarrito> tramos, List<PasajeroCarrito> pasajeros,
            List<Retencion> retenciones) {
        Map<String, Retencion> porPasajero = new HashMap<>();
        for (Retencion retencion : retenciones) {
            porPasajero.put(retencion.idVuelo() + "-" + retencion.numeroPasajero(), retencion);
        }
        List<BoletoPorEmitir> boletos = new ArrayList<>();
        for (VueloCarrito tramo : tramos) {
            for (PasajeroCarrito pasajero : pasajeros) {
                Retencion retencion = porPasajero.get(tramo.vuelo().idVuelo + "-" + pasajero.numero());
                DetalleFacturaDTO precio = TarifaService.linea(tramo.vuelo().valor, pasajero.tipoPasajero(),
                        retencion == null ? null : retencion.clase());
                precio.numeroPasajero = pasajero.numero();
                precio.pasajero = pasajero.nombres();
                precio.idVuelo = tramo.vuelo().idVuelo;
                precio.numeroVuelo = tramo.vuelo().numeroVuelo;
                precio.ciudadOrigen = tramo.vuelo().ciudadOrigen;
                precio.ciudadDestino = tramo.vuelo().ciudadDestino;
                precio.asiento = retencion == null ? null : retencion.codigoAsiento();
                boletos.add(new BoletoPorEmitir(pasajero.numero(), tramo.vuelo().idVuelo, precio.asiento, precio));
            }
        }
        return boletos;
    }

    // revisado y aprobado por Marcos Escobar
    private List<PasajeroCarrito> validarPasajeros(Connection conexion, int cliente, List<PasajeroDTO> recibidos,
            LocalDate primerVuelo, LocalDate hoy) throws SQLException {
        List<PasajeroCarrito> pasajeros = new ArrayList<>();
        Set<String> documentos = new HashSet<>();
        boolean hayTitular = false;
        for (int i = 0; i < recibidos.size(); i++) {
            PasajeroDTO dato = recibidos.get(i) == null ? new PasajeroDTO() : recibidos.get(i);
            String nombres = dato.nombres;
            String tipoDocumento = dato.tipoDocumento;
            String documento = dato.numeroDocumento;
            String nacimiento = dato.fechaNacimiento;
            if (dato.esTitular) {
                if (hayTitular) {
                    throw new ErrorNegocio("Solo un pasajero puede ser el titular");
                }
                hayTitular = true;
                PasajeroCarrito titular = compras.titular(conexion, cliente);
                nombres = vacio(nombres) ? titular.nombres() : nombres;
                if (vacio(documento)) {
                    tipoDocumento = titular.tipoDocumento();
                    documento = titular.numeroDocumento();
                }
                if (vacio(nacimiento) && titular.fechaNacimiento() != null) {
                    nacimiento = titular.fechaNacimiento().toString();
                }
            }

            nombres = Validaciones.texto(nombres, 120, "Nombres");
            String tipo = tipoDocumento == null ? "" : tipoDocumento.strip().toUpperCase(Locale.ROOT);
            if ("CEDULA".equals(tipo)) {
                documento = documento == null ? "" : documento.strip();
                if (!Validaciones.cedulaValida(documento)) {
                    throw new ErrorNegocio("Cédula no válida");
                }
            } else if ("PASAPORTE".equals(tipo)) {
                documento = Validaciones.pasaporte(documento);
            } else {
                throw new ErrorNegocio("Tipo de documento no válido");
            }
            if (!documentos.add(documento)) {
                throw new ErrorNegocio("El documento ya está en el carrito");
            }
            LocalDate fecha = Validaciones.fechaNacimiento(nacimiento, hoy);
            String tipoPasajero = Validaciones.tipoPasajero(fecha, primerVuelo);
            Integer acompanante = "INFANTE".equals(tipoPasajero) ? dato.acompanante : null;
            pasajeros.add(new PasajeroCarrito(i + 1, nombres, tipo, documento, fecha, tipoPasajero, acompanante,
                    dato.esTitular));
        }

        if (pasajeros.stream().noneMatch(p -> "ADULTO".equals(p.tipoPasajero()))) {
            throw new ErrorNegocio("Debe viajar al menos un adulto");
        }
        Set<Integer> adultosConInfante = new HashSet<>();
        for (PasajeroCarrito pasajero : pasajeros) {
            if ("INFANTE".equals(pasajero.tipoPasajero())) {
                Integer adulto = pasajero.acompanante();
                boolean valido = adulto != null && adulto >= 1 && adulto <= pasajeros.size()
                        && "ADULTO".equals(pasajeros.get(adulto - 1).tipoPasajero());
                if (!valido || !adultosConInfante.add(adulto)) {
                    throw new ErrorNegocio("Cada infante debe viajar con un adulto distinto");
                }
            }
        }
        return pasajeros;
    }

    // revisado y aprobado por Marcos Escobar
    // Bloquea el carrito y exige que sea del cliente y esté abierto. Si su plazo terminó, libera los
    // asientos, lo marca VENCIDO y la transacción confirma ese cambio antes de informar el error.
    private Carrito abierto(Connection conexion, int cliente, String id, LocalDateTime ahora) throws SQLException {
        Carrito carrito = propio(conexion, cliente, id);
        if ("VENCIDO".equals(carrito.estado())) {
            throw new ErrorNegocio(VENCIDO);
        }
        if (!"ABIERTO".equals(carrito.estado())) {
            throw new ErrorNegocio("Carrito no disponible");
        }
        if (vencido(carrito, ahora)) {
            vencer(conexion, carrito);
            throw new CarritoVencido();
        }
        return carrito;
    }

    private Carrito propio(Connection conexion, int cliente, String id) throws SQLException {
        Carrito carrito = carritos.bloquear(conexion, id);
        if (carrito == null || carrito.idCliente() != cliente) {
            throw new ErrorNegocio("Carrito no disponible");
        }
        return carrito;
    }

    private static boolean vencido(Carrito carrito, LocalDateTime ahora) {
        return "ABIERTO".equals(carrito.estado()) && carrito.vence() != null && !carrito.vence().isAfter(ahora);
    }

    private Carrito vencer(Connection conexion, Carrito carrito) throws SQLException {
        carritos.borrarRetenciones(conexion, carrito.idCarrito(), null);
        Carrito vencido = carrito.con("VENCIDO", carrito.vence(), carrito.extendido());
        carritos.actualizar(conexion, vencido);
        return vencido;
    }

    private VueloCarrito tramo(Connection conexion, String id, int idVuelo) throws SQLException {
        return carritos.listarTramos(conexion, id).stream().filter(t -> t.vuelo().idVuelo == idVuelo).findFirst()
                .orElseThrow(() -> new ErrorNegocio("El vuelo no está en el carrito"));
    }

    // Un vuelo se puede vender si existe, está programado y aún no sale.
    private static VueloCarrito vigente(VueloCarrito vuelo, LocalDateTime ahora) {
        if (vuelo == null || !"PROGRAMADO".equals(vuelo.estado())
                || !LocalDateTime.parse(vuelo.vuelo().horaSalida).isAfter(ahora)) {
            throw new ErrorNegocio("Vuelo no Disponible");
        }
        return vuelo;
    }

    private static LocalDate fechaPrimerVuelo(List<VueloCarrito> tramos) {
        return tramos.stream().map(t -> LocalDateTime.parse(t.vuelo().horaSalida)).min(Comparator.naturalOrder())
                .orElseThrow().toLocalDate();
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private static int cliente(String token) {
        return TokenService.validarTipo(token, "CLIENTE").idUsuario();
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
    }

    // revisado y aprobado por Marcos Escobar
    // Ejecuta el trabajo en una transacción READ COMMITTED. Repite hasta tres veces ante un interbloqueo y,
    // si el carrito venció, confirma la liberación de sus asientos antes de devolver el mensaje.
    private <T> T enTransaccion(Trabajo<T> trabajo) throws SQLException {
        for (int intento = 1; ; intento++) {
            try (Connection conexion = conexiones.abrir()) {
                conexion.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
                conexion.setAutoCommit(false);
                try {
                    T resultado = trabajo.ejecutar(conexion);
                    conexion.commit();
                    return resultado;
                } catch (CarritoVencido e) {
                    conexion.commit();
                    throw new ErrorNegocio(VENCIDO);
                } catch (SQLException | RuntimeException e) {
                    try {
                        conexion.rollback();
                    } catch (SQLException rollback) {
                        e.addSuppressed(rollback);
                    }
                    if (intento < 3 && EmisionCompra.sePuedeRepetir(e)) {
                        continue;
                    }
                    throw e;
                }
            }
        }
    }

    @FunctionalInterface
    private interface Trabajo<T> {
        T ejecutar(Connection conexion) throws SQLException;
    }

    private record Pago(int cliente, String idCarrito, String clave, FormaPago formaPago, int plazo, String moneda) {
    }

    private static final class CarritoVencido extends RuntimeException {
        CarritoVencido() {
            super(VENCIDO, null, false, false);
        }
    }
}
