package ec.edu.monster.vista;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.util.Pair;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import ec.edu.monster.AplicacionViajecitos;
import ec.edu.monster.R;
import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controlador.LoginControlador;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.data.SolicitudBusqueda;
import ec.edu.monster.modelos.data.Tramo;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.diseno.Movimiento;
import ec.edu.monster.vista.diseno.Pulsable;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Inicio: saludo, buscador rápido (origen, destino, fechas, pasajeros y solo ida o ida y regreso) y
 * accesos a Rutas, Oficinas, Verificar boleto y Convertir moneda. Mis viajes y la tarjeta de la reserva
 * abierta llegan con la compra en la Fase 4.
 */
public class InicioActivity extends AppCompatActivity {

    private static final String ESTADO_ORIGEN = "origen";
    private static final String ESTADO_DESTINO = "destino";
    private static final String ESTADO_IDA = "ida";
    private static final String ESTADO_REGRESO = "regreso";
    private static final String ESTADO_REDONDO = "redondo";
    private static final String ESTADO_PASAJEROS = "pasajeros";

    private BusquedaControlador busqueda;
    private LoginControlador login;
    private CarritoControlador carrito;
    private View tarjetaReserva;
    private CuentaReserva cuentaReserva;

    private TextView textoSaludo;
    private TextView textoTitulo;
    private MaterialButton botonSesion;
    private TextView codigoOrigen;
    private TextView nombreOrigen;
    private TextView codigoDestino;
    private TextView nombreDestino;
    private TextView fechaIda;
    private TextView fechaRegreso;
    private View selectorRegreso;
    private TextView textoPasajeros;
    private TextView textoError;
    private MaterialButtonToggleGroup grupoTipo;

    private List<Ciudad> ciudades;
    private String origen;
    private String destino;
    private LocalDate ida;
    private LocalDate regreso;
    private boolean redondo;
    private ConteoPasajeros pasajeros = ConteoPasajeros.unAdulto();

    @Override
    protected void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        // El encabezado es oscuro en los dos temas: íconos claros en la barra de estado.
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT));
        setContentView(R.layout.activity_inicio);

        AplicacionViajecitos app = AplicacionViajecitos.de(this);
        busqueda = app.crearBusquedaControlador();
        login = app.crearLoginControlador();
        carrito = app.crearCarritoControlador();

        enlazarVistas();
        AjusteBordes.barraSuperior(findViewById(R.id.encabezado));
        AjusteBordes.contenidoInferior(findViewById(R.id.contenido));

        if (estado != null) {
            origen = estado.getString(ESTADO_ORIGEN);
            destino = estado.getString(ESTADO_DESTINO);
            ida = fecha(estado.getString(ESTADO_IDA));
            regreso = fecha(estado.getString(ESTADO_REGRESO));
            redondo = estado.getBoolean(ESTADO_REDONDO);
            int[] p = estado.getIntArray(ESTADO_PASAJEROS);
            if (p != null) {
                pasajeros = new ConteoPasajeros(p[0], p[1], p[2]);
            }
        } else {
            ida = busqueda.hoy().plusDays(1);
            aplicarVueloCatalogo(getIntent());
        }
        grupoTipo.check(redondo ? R.id.botonIdaRegreso : R.id.botonSoloIda);
        pintarBuscador();
        cargarCiudades();

        if (estado == null) {
            // Entrada única al abrir la app: la tarjeta y luego los accesos.
            Movimiento.entrar(findViewById(R.id.tarjetaBuscador), 0);
            Movimiento.entrarHijos(findViewById(R.id.grupoAccesos));
        }
    }

    @Override
    protected void onNewIntent(Intent intento) {
        super.onNewIntent(intento);
        aplicarVueloCatalogo(intento);
        pintarBuscador();
    }

    private void aplicarVueloCatalogo(Intent intento) {
        String nuevoOrigen = intento.getStringExtra(CatalogoVuelosActivity.EXTRA_ORIGEN);
        String nuevoDestino = intento.getStringExtra(CatalogoVuelosActivity.EXTRA_DESTINO);
        LocalDate nuevaIda = fecha(intento.getStringExtra(CatalogoVuelosActivity.EXTRA_FECHA));
        if (nuevoOrigen == null || nuevoDestino == null || nuevaIda == null
                || !nuevoOrigen.matches("[A-Z]{3}") || !nuevoDestino.matches("[A-Z]{3}")
                || nuevoOrigen.equals(nuevoDestino) || nuevaIda.isBefore(busqueda.hoy())) {
            return;
        }
        origen = nuevoOrigen;
        destino = nuevoDestino;
        ida = nuevaIda;
        if (regreso != null && regreso.isBefore(ida)) {
            regreso = ida;
        }
        Vistas.ocultar(textoError);
    }

    @Override
    protected void onResume() {
        super.onResume();
        pintarSesion();
        pintarReserva();
    }

    @Override
    protected void onPause() {
        super.onPause();
        cuentaReserva.detener();
    }

    // revisado y aprobado por Marcos Escobar
    /** Tarjeta «Tu reserva vence en mm:ss» mientras el carrito retiene asientos. */
    private void pintarReserva() {
        Carrito actual = carrito.actual();
        if (!carrito.haySesion() || !carrito.hayReservaAbierta() || actual == null) {
            tarjetaReserva.setVisibility(View.GONE);
            cuentaReserva.detener();
            return;
        }
        StringBuilder ruta = new StringBuilder();
        for (Tramo tramo : actual.getTramos()) {
            if (ruta.length() == 0) {
                ruta.append(tramo.getVuelo().getOrigen());
            }
            ruta.append(" → ").append(tramo.getVuelo().getDestino());
        }
        ((TextView) findViewById(R.id.textoReservaRuta)).setText(ruta);
        if (tarjetaReserva.getVisibility() != View.VISIBLE) {
            tarjetaReserva.setVisibility(View.VISIBLE);
            Movimiento.entrar(tarjetaReserva, 0);
        }
        cuentaReserva.reiniciar();
        cuentaReserva.iniciar();
    }

    // revisado y aprobado por Marcos Escobar
    private void retomarReserva() {
        Carrito actual = carrito.actual();
        if (actual == null) {
            tarjetaReserva.setVisibility(View.GONE);
            return;
        }
        Class<?> pantalla = actual.isListoParaPagar() ? PagoActivity.class : AsientosActivity.class;
        startActivity(new Intent(this, pantalla));
    }

    // revisado y aprobado por Marcos Escobar
    private void cancelarReserva() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.cancelar_reserva)
                .setMessage(R.string.cancelar_reserva_pregunta)
                .setNegativeButton(R.string.seguir_comprando, null)
                .setPositiveButton(R.string.cancelar_reserva, (d, w) -> {
                    cuentaReserva.detener();
                    Movimiento.ocultar(tarjetaReserva);
                    AplicacionViajecitos.de(this).getTareas().ejecutar(carrito::cancelar, r -> { }, e -> { });
                })
                .show();
    }

    @Override
    protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putString(ESTADO_ORIGEN, origen);
        estado.putString(ESTADO_DESTINO, destino);
        estado.putString(ESTADO_IDA, ida == null ? null : ida.toString());
        estado.putString(ESTADO_REGRESO, regreso == null ? null : regreso.toString());
        estado.putBoolean(ESTADO_REDONDO, redondo);
        estado.putIntArray(ESTADO_PASAJEROS,
                new int[] {pasajeros.getAdultos(), pasajeros.getNinos(), pasajeros.getInfantes()});
    }

    private void enlazarVistas() {
        textoSaludo = findViewById(R.id.textoSaludo);
        textoTitulo = findViewById(R.id.textoTitulo);
        botonSesion = findViewById(R.id.botonSesion);
        codigoOrigen = findViewById(R.id.textoCodigoOrigen);
        nombreOrigen = findViewById(R.id.textoNombreOrigen);
        codigoDestino = findViewById(R.id.textoCodigoDestino);
        nombreDestino = findViewById(R.id.textoNombreDestino);
        fechaIda = findViewById(R.id.textoFechaIda);
        fechaRegreso = findViewById(R.id.textoFechaRegreso);
        selectorRegreso = findViewById(R.id.selectorFechaRegreso);
        textoPasajeros = findViewById(R.id.textoPasajeros);
        textoError = findViewById(R.id.textoError);
        grupoTipo = findViewById(R.id.grupoTipoViaje);

        grupoTipo.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (!marcado) {
                return;
            }
            redondo = id == R.id.botonIdaRegreso;
            if (redondo && regreso == null && ida != null) {
                regreso = ida.plusDays(3);
            }
            Vistas.ocultar(textoError);
            pintarBuscador();
        });

        View selectorOrigen = findViewById(R.id.selectorOrigen);
        View selectorDestino = findViewById(R.id.selectorDestino);
        View selectorIda = findViewById(R.id.selectorFechaIda);
        View selectorPasajeros = findViewById(R.id.selectorPasajeros);
        View intercambiar = findViewById(R.id.botonIntercambiar);
        View buscar = findViewById(R.id.botonBuscar);
        View catalogo = findViewById(R.id.botonCatalogoVuelos);
        catalogo.setOnClickListener(v -> startActivity(new Intent(this, CatalogoVuelosActivity.class)));
        View deuna = findViewById(R.id.accesoDeuna);
        deuna.setOnClickListener(v -> startActivity(new Intent(this, DeunaActivity.class)));

        selectorOrigen.setOnClickListener(v -> elegirCiudad(true));
        selectorDestino.setOnClickListener(v -> elegirCiudad(false));
        selectorIda.setOnClickListener(v -> elegirFechas());
        selectorRegreso.setOnClickListener(v -> elegirFechas());
        selectorPasajeros.setOnClickListener(v -> HojaPasajeros.mostrar(this, pasajeros, nuevo -> {
            pasajeros = nuevo;
            Vistas.ocultar(textoError);
            pintarBuscador();
        }));
        intercambiar.setOnClickListener(v -> {
            String antes = origen;
            origen = destino;
            destino = antes;
            Movimiento.girar(v);
            pintarBuscador();
        });
        buscar.setOnClickListener(v -> buscar());
        botonSesion.setOnClickListener(v -> sesion());

        acceso(R.id.accesoRutas, R.drawable.ic_ruta, R.string.acceso_rutas, RutasActivity.class);
        acceso(R.id.accesoOficinas, R.drawable.ic_oficina, R.string.acceso_oficinas, OficinasActivity.class);
        acceso(R.id.accesoVerificar, R.drawable.ic_qr, R.string.acceso_verificar, VerificarBoletoActivity.class);
        acceso(R.id.accesoConvertir, R.drawable.ic_moneda, R.string.acceso_convertir, ConversionActivity.class);
        View misViajes = findViewById(R.id.accesoMisViajes);
        misViajes.setContentDescription(getString(R.string.acceso_mis_viajes) + ", "
                + getString(R.string.acceso_mis_viajes_detalle));
        misViajes.setOnClickListener(v -> startActivity(new Intent(this, MisViajesActivity.class)));

        tarjetaReserva = findViewById(R.id.tarjetaReserva);
        View retomar = findViewById(R.id.botonRetomar);
        View cancelar = findViewById(R.id.botonCancelarReserva);
        retomar.setOnClickListener(v -> retomarReserva());
        cancelar.setOnClickListener(v -> cancelarReserva());
        cuentaReserva = new CuentaReserva(findViewById(R.id.textoCuentaInicio), R.string.vence_en,
                carrito::segundosRestantes, new CuentaReserva.Escucha() {
                    @Override
                    public void segundos(long restantes) { }

                    @Override
                    public void vencida() {
                        Movimiento.ocultar(tarjetaReserva);
                    }
                });

        Pulsable.aplicar(misViajes, retomar, cancelar);
        Pulsable.aplicar(buscar, catalogo, deuna, botonSesion, intercambiar, findViewById(R.id.accesoRutas),
                findViewById(R.id.accesoOficinas), findViewById(R.id.accesoVerificar), findViewById(R.id.accesoConvertir));
    }

    private void acceso(int id, @DrawableRes int icono, @StringRes int texto, Class<?> pantalla) {
        View mosaico = findViewById(id);
        ((ImageView) mosaico.findViewById(R.id.iconoAcceso)).setImageResource(icono);
        ((TextView) mosaico.findViewById(R.id.textoAcceso)).setText(texto);
        mosaico.setContentDescription(getString(texto));
        mosaico.setOnClickListener(v -> startActivity(new Intent(this, pantalla)));
    }

    private void cargarCiudades() {
        AplicacionViajecitos.de(this).getTareas().ejecutar(busqueda::ciudades, resultado -> {
            if (isFinishing()) {
                return;
            }
            if (resultado.isExito()) {
                ciudades = resultado.getDatos();
                if (origen == null && AplicacionViajecitos.de(this).getCatalogo().ciudad("UIO") != null) {
                    origen = "UIO";
                }
                pintarBuscador();
            } else {
                Vistas.error(textoError, resultado.getMensaje());
            }
        }, error -> Vistas.error(textoError, getString(R.string.sin_servidor)));
    }

    private void elegirCiudad(boolean esOrigen) {
        if (ciudades == null) {
            cargarCiudades();
            return;
        }
        HojaCiudades.mostrar(this, getString(esOrigen ? R.string.ciudad_origen : R.string.ciudad_destino), ciudades,
                ciudad -> {
                    if (esOrigen) {
                        origen = ciudad.getCodigo();
                    } else {
                        destino = ciudad.getCodigo();
                    }
                    Vistas.ocultar(textoError);
                    pintarBuscador();
                });
    }

    /** Calendario de Material: un día para solo ida y un rango para ida y regreso, sin días pasados. */
    private void elegirFechas() {
        long hoy = milis(busqueda.hoy());
        CalendarConstraints limites = new CalendarConstraints.Builder()
                .setStart(hoy)
                .setValidator(DateValidatorPointForward.from(hoy))
                .build();
        if (redondo) {
            MaterialDatePicker<Pair<Long, Long>> selector = MaterialDatePicker.Builder.dateRangePicker()
                    .setTitleText(R.string.fecha_viaje)
                    .setCalendarConstraints(limites)
                    .setSelection(ida == null || regreso == null ? null : new Pair<>(milis(ida), milis(regreso)))
                    .build();
            selector.addOnPositiveButtonClickListener(rango -> {
                ida = dia(rango.first);
                regreso = dia(rango.second);
                Vistas.ocultar(textoError);
                pintarBuscador();
            });
            selector.show(getSupportFragmentManager(), "fechas");
        } else {
            MaterialDatePicker<Long> selector = MaterialDatePicker.Builder.datePicker()
                    .setTitleText(R.string.fecha_viaje)
                    .setCalendarConstraints(limites)
                    .setSelection(ida == null ? null : milis(ida))
                    .build();
            selector.addOnPositiveButtonClickListener(dia -> {
                ida = dia(dia);
                Vistas.ocultar(textoError);
                pintarBuscador();
            });
            selector.show(getSupportFragmentManager(), "fecha");
        }
    }

    private void pintarBuscador() {
        pintarCiudad(origen, codigoOrigen, nombreOrigen, R.string.ciudad_origen);
        pintarCiudad(destino, codigoDestino, nombreDestino, R.string.ciudad_destino);
        fechaIda.setText(ida == null ? getString(R.string.fecha_viaje) : Formato.fechaCorta(ida));
        fechaRegreso.setText(regreso == null ? getString(R.string.fecha_regreso) : Formato.fechaCorta(regreso));
        selectorRegreso.setVisibility(redondo ? View.VISIBLE : View.INVISIBLE);
        textoPasajeros.setText(HojaPasajeros.resumen(pasajeros));
    }

    private void pintarCiudad(String codigo, TextView texto, TextView nombre, @StringRes int vacio) {
        Ciudad ciudad = AplicacionViajecitos.de(this).getCatalogo().ciudad(codigo);
        texto.setText(codigo == null ? getString(R.string.sin_dato_iata) : codigo);
        nombre.setText(ciudad != null ? ciudad.getNombre() : getString(vacio));
    }

    private void buscar() {
        SolicitudBusqueda solicitud = new SolicitudBusqueda(origen, destino, ida, redondo ? regreso : null, pasajeros);
        ValidacionResultado validacion = busqueda.validar(solicitud);
        if (!validacion.isValido()) {
            Vistas.error(textoError, validacion.getMensaje());
            return;
        }
        Vistas.ocultar(textoError);
        AplicacionViajecitos.de(this).getViaje().nuevaBusqueda(solicitud);
        startActivity(new Intent(this, ResultadosActivity.class));
    }

    private void pintarSesion() {
        int hora = LocalTime.now(BusquedaControlador.ZONA).getHour();
        textoSaludo.setText(hora < 12 ? R.string.saludo_manana : hora < 19 ? R.string.saludo_tarde : R.string.saludo_noche);
        Sesion sesion = login.getSesion();
        if (login.haySesion() && sesion != null) {
            textoTitulo.setText(getString(R.string.saludo_usuario, sesion.getUsuario()));
            botonSesion.setText(sesion.getUsuario());
            botonSesion.setContentDescription(getString(R.string.cerrar_sesion));
        } else {
            textoTitulo.setText(R.string.saludo_invitado);
            botonSesion.setText(R.string.iniciar_sesion);
            botonSesion.setContentDescription(getString(R.string.iniciar_sesion));
        }
    }

    private void sesion() {
        if (!login.haySesion()) {
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.cerrar_sesion)
                .setMessage(getString(R.string.cerrar_sesion_pregunta, login.getSesion().getUsuario()))
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.cerrar_sesion, (d, w) -> AplicacionViajecitos.de(this).getTareas()
                        .ejecutar(login::logout, this::alCerrarSesion, e -> pintarSesion()))
                .show();
    }

    private void alCerrarSesion(Resultado<Void> resultado) {
        // revisado y aprobado por Marcos Escobar: el carrito es del cliente que cerró la sesión
        AplicacionViajecitos.de(this).getCarrito().limpiar();
        pintarReserva();
        pintarSesion();
        Vistas.aviso(findViewById(R.id.contenido), resultado.getMensaje());
    }

    private static long milis(LocalDate fecha) {
        return fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    private static LocalDate dia(Long milis) {
        return milis == null ? null : Instant.ofEpochMilli(milis).atZone(ZoneOffset.UTC).toLocalDate();
    }

    private static LocalDate fecha(String texto) {
        return texto == null ? null : LocalDate.parse(texto);
    }
}
