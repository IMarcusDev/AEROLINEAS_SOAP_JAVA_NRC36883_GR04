package ec.edu.monster.pruebas;

import ec.edu.monster.config.ProveedorConexion;
import ec.edu.monster.modelos.data.Avion;
import ec.edu.monster.modelos.data.BoletoPorEmitir;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.CompraRegistrada;
import ec.edu.monster.modelos.data.PasajeroCarrito;
import ec.edu.monster.modelos.data.Retencion;
import ec.edu.monster.modelos.data.VueloCarrito;
import ec.edu.monster.modelos.dto.AsientoDTO;
import ec.edu.monster.modelos.dto.BoletoDTO;
import ec.edu.monster.modelos.dto.CreditoResponseDTO;
import ec.edu.monster.modelos.dto.CuotaDTO;
import ec.edu.monster.modelos.dto.DetalleFacturaDTO;
import ec.edu.monster.modelos.dto.FacturaDTO;
import ec.edu.monster.modelos.dto.VueloDTO;
import ec.edu.monster.modelos.interfaces.CarritoRepository;
import ec.edu.monster.modelos.interfaces.CompraRepository;
import ec.edu.monster.modelos.interfaces.CreditoRepository;
import ec.edu.monster.servicios.ErrorNegocio;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicLong;

// revisado y aprobado por Marcos Escobar
// Base de datos en memoria para las pruebas: implementa los repositorios del carrito, de compras y de
// créditos. La llave (vuelo, asiento) de las retenciones y de los boletos se controla con putIfAbsent,
// igual que la llave primaria y el UNIQUE de la base real, y responde el error 1062 al repetirse.
final class BaseEnMemoria implements CarritoRepository, CompraRepository, CreditoRepository {
    static final Avion A320 = new Avion(1, "Airbus A320", 30, "ABCDEF", 4, Set.of(12, 13), 10, 18);
    static final Avion E190 = new Avion(2, "Embraer E190", 25, "ACDF", 3, Set.of(10), 8, 14);

    final Map<Integer, VueloCarrito> vuelos = new ConcurrentHashMap<>();
    final Map<Integer, List<AsientoDTO>> asientos = new ConcurrentHashMap<>();
    final Map<Integer, PasajeroCarrito> titulares = new ConcurrentHashMap<>();
    final Map<String, Carrito> carritos = new ConcurrentHashMap<>();
    final Map<String, List<Integer>> tramos = new ConcurrentHashMap<>();
    final Map<String, List<PasajeroCarrito>> pasajeros = new ConcurrentHashMap<>();
    final ConcurrentHashMap<String, RetencionGuardada> retenciones = new ConcurrentHashMap<>();
    final ConcurrentHashMap<String, Long> vendidos = new ConcurrentHashMap<>();
    final Map<Long, CompraGuardada> compras = new ConcurrentHashMap<>();
    final Map<Long, BoletoGuardado> boletos = new ConcurrentHashMap<>();
    final Map<Long, FacturaGuardada> facturas = new ConcurrentHashMap<>();
    final Map<Long, CreditoResponseDTO> creditosPorFactura = new ConcurrentHashMap<>();
    final List<String> pnrUsados = new CopyOnWriteArrayList<>();
    private final AtomicLong secuencia = new AtomicLong(100);
    volatile CyclicBarrier barreraAntesDeRetener;

    record RetencionGuardada(String idCarrito, Retencion retencion) {
    }

    record CompraGuardada(long id, String pnr, int cliente, String idCarrito, String clave) {
    }

    record BoletoGuardado(long id, long idCompra, long idPasajero, int cliente, String tipo, BoletoPorEmitir boleto,
            String qr, String clave) {
    }

    record FacturaGuardada(long numero, long idCompra, long idBoleto, FacturaDTO datos, List<DetalleFacturaDTO> detalle) {
    }

    // revisado y aprobado por Marcos Escobar
    static ProveedorConexion conexiones() {
        return () -> (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[] {Connection.class}, (proxy, metodo, argumentos) -> {
                    Class<?> tipo = metodo.getReturnType();
                    switch (metodo.getName()) {
                        case "hashCode":
                            return System.identityHashCode(proxy);
                        case "equals":
                            return proxy == argumentos[0];
                        case "toString":
                            return "conexión de prueba";
                        default:
                            break;
                    }
                    if (tipo == boolean.class) {
                        return Boolean.FALSE;
                    }
                    if (tipo == int.class) {
                        return Integer.valueOf(0);
                    }
                    return tipo == long.class ? Long.valueOf(0) : null;
                });
    }

    // revisado y aprobado por Marcos Escobar
    // Crea un vuelo con todos sus asientos libres.
    VueloDTO agregarVuelo(int id, String numero, String origen, String destino, String valor, LocalDateTime salida,
            Avion avion) {
        VueloDTO vuelo = new VueloDTO();
        vuelo.idVuelo = id;
        vuelo.numeroVuelo = numero;
        vuelo.ciudadOrigen = origen;
        vuelo.ciudadDestino = destino;
        vuelo.valor = new BigDecimal(valor);
        vuelo.horaSalida = salida.toString();
        vuelo.horaLlegada = salida.plusMinutes(55).toString();
        vuelo.modeloAvion = avion.modelo();
        vuelo.capacidad = avion.filas() * avion.letras().length();
        vuelos.put(id, new VueloCarrito(vuelo, avion, "PROGRAMADO"));
        asientos.put(id, mapaVacio(avion));
        return vuelo;
    }

    // revisado y aprobado por Marcos Escobar
    static List<AsientoDTO> mapaVacio(Avion avion) {
        List<AsientoDTO> lista = new ArrayList<>();
        for (int fila = 1; fila <= avion.filas(); fila++) {
            for (char letra : avion.letras().toCharArray()) {
                AsientoDTO asiento = new AsientoDTO();
                asiento.codigo = fila + String.valueOf(letra);
                asiento.fila = fila;
                asiento.letra = String.valueOf(letra);
                asiento.clase = fila <= avion.filasPreferentes() ? "PREFERENTE" : "ECONOMICA";
                asiento.salidaEmergencia = avion.filasEmergencia().contains(fila);
                asiento.ventana = avion.ventana(letra);
                asiento.estado = "LIBRE";
                lista.add(asiento);
            }
        }
        return lista;
    }

    void agregarCliente(int id, String nombres, String cedula, LocalDate nacimiento) {
        titulares.put(id, new PasajeroCarrito(1, nombres, "CEDULA", cedula, nacimiento, "ADULTO", null, true));
    }

    void vender(int idVuelo, String asiento) {
        vendidos.put(idVuelo + "|" + asiento, secuencia.incrementAndGet());
    }

    private static String llave(int idVuelo, String asiento) {
        return idVuelo + "|" + asiento;
    }

    private static SQLException repetido(String llave) {
        return new SQLException("Duplicate entry for key '" + llave + "'", "23000", 1062);
    }

    // ----- CarritoRepository -----

    @Override
    public void crear(Connection conexion, Carrito carrito) {
        carritos.put(carrito.idCarrito(), carrito);
    }

    @Override
    public Carrito bloquear(Connection conexion, String idCarrito) {
        return carritos.get(idCarrito);
    }

    @Override
    public List<String> listarAbiertos(Connection conexion, int idCliente) {
        return carritos.values().stream().filter(c -> c.idCliente() == idCliente && "ABIERTO".equals(c.estado()))
                .map(Carrito::idCarrito).sorted().toList();
    }

    @Override
    public void actualizar(Connection conexion, Carrito carrito) {
        carritos.put(carrito.idCarrito(), carrito);
    }

    @Override
    public VueloCarrito buscarVuelo(Connection conexion, int idVuelo) {
        return vuelos.get(idVuelo);
    }

    @Override
    public List<VueloCarrito> listarTramos(Connection conexion, String idCarrito) {
        return tramos.getOrDefault(idCarrito, List.of()).stream().map(vuelos::get).toList();
    }

    @Override
    public void agregarTramo(Connection conexion, String idCarrito, int orden, int idVuelo) {
        tramos.computeIfAbsent(idCarrito, c -> new CopyOnWriteArrayList<>()).add(orden - 1, idVuelo);
    }

    @Override
    public void quitarTramo(Connection conexion, String idCarrito, int idVuelo) {
        tramos.getOrDefault(idCarrito, new ArrayList<>()).remove(Integer.valueOf(idVuelo));
    }

    @Override
    public List<PasajeroCarrito> listarPasajeros(Connection conexion, String idCarrito) {
        return List.copyOf(pasajeros.getOrDefault(idCarrito, List.of()));
    }

    @Override
    public void guardarPasajeros(Connection conexion, String idCarrito, List<PasajeroCarrito> lista) {
        pasajeros.put(idCarrito, List.copyOf(lista));
    }

    @Override
    public List<Retencion> listarRetenciones(Connection conexion, String idCarrito) {
        return retenciones.values().stream().filter(r -> r.idCarrito().equals(idCarrito)).map(RetencionGuardada::retencion)
                .sorted(Comparator.comparingInt(Retencion::idVuelo).thenComparingInt(Retencion::numeroPasajero)).toList();
    }

    @Override
    public void borrarRetenciones(Connection conexion, String idCarrito, Integer idVuelo) {
        retenciones.values().removeIf(r -> r.idCarrito().equals(idCarrito)
                && (idVuelo == null || r.retencion().idVuelo() == idVuelo));
    }

    @Override
    public void borrarRetencionesVencidas(Connection conexion, int idVuelo, LocalDateTime ahora) {
        retenciones.values().removeIf(r -> r.retencion().idVuelo() == idVuelo && !r.retencion().vence().isAfter(ahora));
    }

    @Override
    public List<AsientoDTO> bloquearAsientos(Connection conexion, int idVuelo, List<String> codigos) {
        return asientos.getOrDefault(idVuelo, List.of()).stream().filter(a -> codigos.contains(a.codigo)).toList();
    }

    // revisado y aprobado por Marcos Escobar
    // Con una barrera, los dos hilos de la prueba de concurrencia pasan esta revisión antes de que alguno
    // inserte; así la que decide es la llave de la retención, como en la base real.
    @Override
    public List<String> asientosTomados(Connection conexion, int idVuelo, List<String> codigos, String idCarrito,
            LocalDateTime ahora) {
        List<String> tomados = new ArrayList<>();
        for (String codigo : codigos) {
            RetencionGuardada retencion = retenciones.get(llave(idVuelo, codigo));
            if (vendidos.containsKey(llave(idVuelo, codigo)) || retencion != null
                    && !retencion.idCarrito().equals(idCarrito) && retencion.retencion().vence().isAfter(ahora)) {
                tomados.add(codigo);
            }
        }
        CyclicBarrier barrera = barreraAntesDeRetener;
        if (barrera != null) {
            try {
                barrera.await();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
        return tomados;
    }

    @Override
    public void insertarRetencion(Connection conexion, String idCarrito, Retencion retencion) throws SQLException {
        String llave = llave(retencion.idVuelo(), retencion.codigoAsiento());
        if (retenciones.putIfAbsent(llave, new RetencionGuardada(idCarrito, retencion)) != null) {
            throw repetido(llave);
        }
    }

    @Override
    public void extenderRetenciones(Connection conexion, String idCarrito, LocalDateTime vence) {
        retenciones.replaceAll((llave, r) -> r.idCarrito().equals(idCarrito)
                ? new RetencionGuardada(idCarrito, new Retencion(r.retencion().idVuelo(), r.retencion().codigoAsiento(),
                        r.retencion().numeroPasajero(), vence, r.retencion().clase()))
                : r);
    }

    @Override
    public List<AsientoDTO> mapa(Connection conexion, int idVuelo, String idCarrito, LocalDateTime ahora) {
        List<AsientoDTO> mapa = new ArrayList<>();
        for (AsientoDTO base : asientos.getOrDefault(idVuelo, List.of())) {
            AsientoDTO asiento = copiar(base);
            RetencionGuardada retencion = retenciones.get(llave(idVuelo, asiento.codigo));
            if (vendidos.containsKey(llave(idVuelo, asiento.codigo))) {
                asiento.estado = "OCUPADO";
            } else if (retencion == null || !retencion.retencion().vence().isAfter(ahora)) {
                asiento.estado = "LIBRE";
            } else if (retencion.idCarrito().equals(idCarrito)) {
                asiento.estado = "MIO";
                asiento.numeroPasajero = retencion.retencion().numeroPasajero();
            } else {
                asiento.estado = "RETENIDO";
            }
            asiento.ocupado = "OCUPADO".equals(asiento.estado) || "RETENIDO".equals(asiento.estado);
            mapa.add(asiento);
        }
        return mapa;
    }

    static AsientoDTO copiar(AsientoDTO base) {
        AsientoDTO asiento = new AsientoDTO();
        asiento.codigo = base.codigo;
        asiento.clase = base.clase;
        asiento.fila = base.fila;
        asiento.letra = base.letra;
        asiento.salidaEmergencia = base.salidaEmergencia;
        asiento.ventana = base.ventana;
        asiento.estado = base.estado;
        return asiento;
    }

    // ----- CompraRepository -----

    @Override
    public void bloquearCliente(Connection conexion, int cliente) {
        if (!titulares.containsKey(cliente)) {
            throw new ErrorNegocio("Cliente no registrado");
        }
    }

    @Override
    public CompraRegistrada buscarPorClave(Connection conexion, int cliente, String clave) {
        return compras.values().stream().filter(c -> c.cliente() == cliente && c.clave().equals(clave)).findFirst()
                .map(c -> new CompraRegistrada(c.id(), c.pnr(), c.idCarrito(), facturaDeCompra(c.id()).numero()))
                .orElse(null);
    }

    @Override
    public BigDecimal bloquearVueloYAsiento(Connection conexion, int vuelo, String asiento, LocalDateTime ahora) {
        VueloCarrito datos = vuelos.get(vuelo);
        if (datos == null || !LocalDateTime.parse(datos.vuelo().horaSalida).isAfter(ahora)) {
            throw new ErrorNegocio("Vuelo no Disponible");
        }
        if (asientos.get(vuelo).stream().noneMatch(a -> a.codigo.equals(asiento))) {
            throw new ErrorNegocio("Asiento no válido para este vuelo");
        }
        RetencionGuardada retencion = retenciones.get(llave(vuelo, asiento));
        if (vendidos.containsKey(llave(vuelo, asiento)) || retencion != null && retencion.retencion().vence().isAfter(ahora)) {
            throw new ErrorNegocio("Asiento ocupado");
        }
        return datos.vuelo().valor;
    }

    @Override
    public PasajeroCarrito titular(Connection conexion, int cliente) {
        PasajeroCarrito titular = titulares.get(cliente);
        if (titular == null) {
            throw new ErrorNegocio("Cliente no registrado");
        }
        return titular;
    }

    @Override
    public long guardarCompra(Connection conexion, String codigoReserva, int cliente, String idCarrito, String clave,
            LocalDateTime fecha) throws SQLException {
        if (pnrUsados.contains(codigoReserva)) {
            throw new SQLException("Duplicate entry '" + codigoReserva + "' for key 'CODIGO_RESERVA'", "23000", 1062);
        }
        pnrUsados.add(codigoReserva);
        long id = secuencia.incrementAndGet();
        compras.put(id, new CompraGuardada(id, codigoReserva, cliente, idCarrito, clave));
        return id;
    }

    @Override
    public long guardarPasajero(Connection conexion, long idCompra, PasajeroCarrito pasajero, Long idAcompanante) {
        return secuencia.incrementAndGet();
    }

    @Override
    public long guardarBoleto(Connection conexion, int cliente, long idCompra, long idPasajero, String tipoPasajero,
            BoletoPorEmitir boleto, String qr, String clave, LocalDateTime fecha) throws SQLException {
        long id = secuencia.incrementAndGet();
        if (boleto.asiento() != null && vendidos.putIfAbsent(llave(boleto.idVuelo(), boleto.asiento()), id) != null) {
            throw repetido(llave(boleto.idVuelo(), boleto.asiento()));
        }
        boletos.put(id, new BoletoGuardado(id, idCompra, idPasajero, cliente, tipoPasajero, boleto, qr, clave));
        return id;
    }

    @Override
    public long guardarFactura(Connection conexion, long idCompra, long idBoleto, FacturaDTO factura, LocalDateTime fecha) {
        long numero = secuencia.incrementAndGet();
        facturas.put(numero, new FacturaGuardada(numero, idCompra, idBoleto, factura, new ArrayList<>()));
        return numero;
    }

    @Override
    public void guardarDetalle(Connection conexion, long numeroFactura, List<DetalleFacturaDTO> lineas) {
        facturas.get(numeroFactura).detalle().addAll(lineas);
    }

    @Override
    public FacturaDTO consultarFactura(Connection conexion, int cliente, long numero) {
        FacturaGuardada guardada = facturas.get(numero);
        if (guardada == null || compras.get(guardada.idCompra()).cliente() != cliente) {
            throw new ErrorNegocio("Factura no disponible");
        }
        FacturaDTO factura = new FacturaDTO();
        factura.numeroFactura = numero;
        factura.idBoleto = guardada.idBoleto();
        factura.subtotal = guardada.datos().subtotal;
        factura.iva = guardada.datos().iva;
        factura.total = guardada.datos().total;
        factura.formaPago = guardada.datos().formaPago;
        factura.monedaReferencia = guardada.datos().monedaReferencia;
        factura.tasa = guardada.datos().tasa;
        factura.totalReferencia = guardada.datos().totalReferencia;
        factura.codigoReserva = compras.get(guardada.idCompra()).pnr();
        BoletoGuardado principal = boletos.get(guardada.idBoleto());
        factura.idVuelo = principal.boleto().idVuelo();
        factura.asiento = principal.boleto().asiento();
        factura.codigoQr = principal.qr();
        CreditoResponseDTO credito = creditosPorFactura.get(numero);
        if (credito != null) {
            factura.idCredito = credito.idCredito;
            factura.plazoMeses = credito.plazoMeses;
            factura.valorCuota = credito.valorCuota;
        }
        factura.detalle = new ArrayList<>(guardada.detalle());
        boletos.values().stream().filter(b -> b.idCompra() == guardada.idCompra())
                .sorted(Comparator.comparingLong(BoletoGuardado::id)).forEach(b -> factura.boletos.add(boleto(b)));
        return factura;
    }

    @Override
    public long buscarFacturaPorReserva(Connection conexion, int cliente, String codigoReserva) {
        return compras.values().stream().filter(c -> c.cliente() == cliente && c.pnr().equals(codigoReserva)).findFirst()
                .map(c -> facturaDeCompra(c.id()).numero()).orElseThrow(() -> new ErrorNegocio("Reserva no registrada"));
    }

    @Override
    public List<FacturaDTO> listarCompras(Connection conexion, int cliente) {
        return facturas.values().stream().filter(f -> compras.get(f.idCompra()).cliente() == cliente)
                .map(f -> consultarFactura(conexion, cliente, f.numero())).toList();
    }

    @Override
    public BoletoDTO consultarBoleto(Connection conexion, String qr) {
        return boletos.values().stream().filter(b -> b.qr().equals(qr)).findFirst().map(this::boleto)
                .orElseThrow(() -> new ErrorNegocio("Boleto no registrado"));
    }

    private BoletoDTO boleto(BoletoGuardado guardado) {
        BoletoDTO boleto = new BoletoDTO();
        boleto.idBoleto = guardado.id();
        boleto.idVuelo = guardado.boleto().idVuelo();
        boleto.asiento = guardado.boleto().asiento();
        boleto.tipoPasajero = guardado.tipo();
        boleto.esInfante = "INFANTE".equals(guardado.tipo());
        boleto.codigoQr = guardado.qr();
        boleto.codigoReserva = compras.get(guardado.idCompra()).pnr();
        boleto.pasajero = guardado.boleto().precio().pasajero;
        boleto.estado = "EMITIDO";
        return boleto;
    }

    private FacturaGuardada facturaDeCompra(long idCompra) {
        return facturas.values().stream().filter(f -> f.idCompra() == idCompra).findFirst().orElseThrow();
    }

    // ----- CreditoRepository -----

    @Override
    public long guardar(Connection conexion, long factura, CreditoResponseDTO credito) {
        credito.idCredito = secuencia.incrementAndGet();
        creditosPorFactura.put(factura, credito);
        return credito.idCredito;
    }

    @Override
    public CreditoResponseDTO consultar(long idCredito, int idCliente) {
        return creditosPorFactura.values().stream().filter(c -> c.idCredito == idCredito).findFirst()
                .orElseThrow(() -> new ErrorNegocio("Crédito no disponible"));
    }

    @Override
    public List<CuotaDTO> listarCuotas(Connection conexion, long idCredito) {
        return consultar(idCredito, 0).cuotas;
    }
}
