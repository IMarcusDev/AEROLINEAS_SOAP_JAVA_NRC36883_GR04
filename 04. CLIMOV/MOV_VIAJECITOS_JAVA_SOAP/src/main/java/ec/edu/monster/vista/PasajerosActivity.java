package ec.edu.monster.vista;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import ec.edu.monster.R;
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
import ec.edu.monster.vista.diseno.Haptica;
import ec.edu.monster.vista.diseno.Movimiento;
import ec.edu.monster.vista.diseno.Pulsable;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Datos de los pasajeros en tarjetas plegables: validación en línea de cédula y pasaporte, tipo calculado
 * con la fecha del primer vuelo, «Yo también viajo» para el cliente y el adulto que lleva a cada infante.
 */
public class PasajerosActivity extends PantallaCompra {

    private LinearLayout lista;
    private NestedScrollView desplazamiento;
    private TextView textoError;
    private MaterialButton botonContinuar;
    private final List<Tarjeta> tarjetas = new ArrayList<>();

    @Override
    protected int layout() {
        return R.layout.activity_pasajeros;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTitle(R.string.titulo_pasajeros);
        super.onCreate(savedInstanceState);
        lista = findViewById(R.id.listaPasajeros);
        desplazamiento = findViewById(R.id.desplazamiento);
        textoError = findViewById(R.id.textoError);
        botonContinuar = findViewById(R.id.botonContinuar);
        Pulsable.aplicar(botonContinuar);
        botonContinuar.setOnClickListener(v -> continuar());

        if (!hayCarrito()) {
            return;
        }
        construir(savedInstanceState == null);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (!tarjetas.isEmpty() && carrito.actual() != null) {
            app().getCarrito().setBorrador(formularios());
        }
    }

    /** Arma una tarjeta por pasajero: con el borrador, con los pasajeros del servidor o con la búsqueda. */
    private void construir(boolean animar) {
        List<FormularioPasajero> previos = app().getCarrito().getBorrador();
        Carrito actual = carrito.actual();
        if (previos == null && !actual.getPasajeros().isEmpty()) {
            previos = new ArrayList<>();
            for (Pasajero p : actual.getPasajeros()) {
                previos.add(new FormularioPasajero(p.getNombres(), TipoDocumento.desde(p.getTipoDocumento()),
                        p.getNumeroDocumento(), p.getFechaNacimiento(), p.getAcompanante(), p.esTitular()));
            }
        }
        List<TipoPasajero> esperados = new ArrayList<>();
        SolicitudBusqueda solicitud = app().getViaje().getSolicitud();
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
        LayoutInflater inflador = LayoutInflater.from(this);
        for (int i = 0; i < total; i++) {
            TipoPasajero esperado = i < esperados.size() ? esperados.get(i) : TipoPasajero.ADULTO;
            Tarjeta tarjeta = new Tarjeta(inflador.inflate(R.layout.item_pasajero, lista, false), i, esperado);
            tarjetas.add(tarjeta);
            lista.addView(tarjeta.raiz);
        }
        for (Tarjeta tarjeta : tarjetas) {
            tarjeta.cargar(previos == null ? null : previos.get(tarjeta.indice));
        }
        // Solo la primera tarjeta incompleta queda abierta; las demás muestran su resumen.
        boolean abierta = false;
        for (Tarjeta tarjeta : tarjetas) {
            boolean abrir = !abierta && !tarjeta.completa();
            tarjeta.plegar(!abrir, false);
            abierta |= abrir;
        }
        if (animar) {
            Movimiento.entrarHijos(lista);
        }
    }

    private List<FormularioPasajero> formularios() {
        List<FormularioPasajero> resultado = new ArrayList<>();
        for (Tarjeta tarjeta : tarjetas) {
            resultado.add(tarjeta.formulario());
        }
        return resultado;
    }

    private void continuar() {
        Vistas.ocultar(textoError);
        List<FormularioPasajero> formularios = formularios();
        ErrorPasajero error = carrito.validar(formularios);
        if (error != null) {
            mostrarError(error);
            return;
        }
        botonContinuar.setEnabled(false);
        botonContinuar.setText(R.string.procesando);
        tareas().ejecutar(() -> carrito.registrarPasajeros(formularios), this::registrados, e -> {
            restaurarBoton();
            fallo(e, textoError);
        });
    }

    private void registrados(Resultado<Carrito> resultado) {
        if (!activa()) {
            return;
        }
        restaurarBoton();
        if (!resultado.isExito()) {
            fallo(resultado, textoError);
            return;
        }
        app().getCarrito().setBorrador(null);
        Haptica.confirmar(botonContinuar);
        startActivity(new Intent(this, AsientosActivity.class));
    }

    private void restaurarBoton() {
        botonContinuar.setEnabled(true);
        botonContinuar.setText(R.string.continuar_asientos);
    }

    /** Abre la tarjeta con el error, marca el campo y la desplaza a la vista. */
    private void mostrarError(ErrorPasajero error) {
        if (error.getIndice() < 0 || error.getIndice() >= tarjetas.size()) {
            Vistas.error(textoError, error.getMensaje());
            return;
        }
        Tarjeta tarjeta = tarjetas.get(error.getIndice());
        tarjeta.plegar(false, true);
        TextInputLayout campo;
        switch (error.getCampo()) {
            case NOMBRES:
                campo = tarjeta.campoNombres;
                break;
            case DOCUMENTO:
                campo = tarjeta.campoDocumento;
                break;
            case NACIMIENTO:
                campo = tarjeta.campoNacimiento;
                break;
            case ACOMPANANTE:
                campo = tarjeta.campoAcompanante;
                break;
            default:
                campo = null;
                break;
        }
        if (campo == null || campo.getVisibility() != View.VISIBLE) {
            Vistas.error(textoError, error.getMensaje());
        } else {
            Vistas.errorCampo(campo, error.getMensaje());
            campo.announceForAccessibility(error.getMensaje());
        }
        desplazamiento.post(() -> desplazamiento.smoothScrollTo(0, tarjeta.raiz.getTop()));
    }

    /** Nombres de los adultos para el selector del acompañante de un infante. */
    private void actualizarAcompanantes() {
        List<String> opciones = new ArrayList<>();
        List<Integer> numeros = new ArrayList<>();
        for (Tarjeta t : tarjetas) {
            if (t.tipo() == TipoPasajero.ADULTO) {
                numeros.add(t.indice + 1);
                opciones.add(t.nombreVisible());
            }
        }
        for (Tarjeta t : tarjetas) {
            t.ponerAcompanantes(opciones, numeros);
        }
    }

    private static long milis(LocalDate fecha) {
        return fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    private static LocalDate dia(Long milis) {
        return milis == null ? null : Instant.ofEpochMilli(milis).atZone(ZoneOffset.UTC).toLocalDate();
    }

    /** Una tarjeta de pasajero y su estado. */
    private final class Tarjeta {
        final View raiz;
        final int indice;
        final TipoPasajero esperado;
        final TextView textoNumero;
        final TextView textoTitulo;
        final TextView textoResumen;
        final TextView etiquetaTipo;
        final View iconoPlegar;
        final View cuerpo;
        final MaterialSwitch interruptorTitular;
        final TextView textoAyudaTitular;
        final View grupoIdentidad;
        final TextInputLayout campoNombres;
        final EditText entradaNombres;
        final MaterialButtonToggleGroup grupoDocumento;
        final TextInputLayout campoDocumento;
        final EditText entradaDocumento;
        final TextInputLayout campoNacimiento;
        final EditText entradaNacimiento;
        final TextInputLayout campoAcompanante;
        final MaterialAutoCompleteTextView entradaAcompanante;
        LocalDate nacimiento;
        Integer acompanante;
        List<Integer> numerosAdultos = new ArrayList<>();
        boolean plegada;

        Tarjeta(View raiz, int indice, TipoPasajero esperado) {
            this.raiz = raiz;
            this.indice = indice;
            this.esperado = esperado;
            textoNumero = raiz.findViewById(R.id.textoNumero);
            textoTitulo = raiz.findViewById(R.id.textoTitulo);
            textoResumen = raiz.findViewById(R.id.textoResumen);
            etiquetaTipo = raiz.findViewById(R.id.etiquetaTipo);
            iconoPlegar = raiz.findViewById(R.id.iconoPlegar);
            cuerpo = raiz.findViewById(R.id.cuerpo);
            interruptorTitular = raiz.findViewById(R.id.interruptorTitular);
            textoAyudaTitular = raiz.findViewById(R.id.textoAyudaTitular);
            grupoIdentidad = raiz.findViewById(R.id.grupoIdentidad);
            campoNombres = raiz.findViewById(R.id.campoNombres);
            entradaNombres = raiz.findViewById(R.id.entradaNombres);
            grupoDocumento = raiz.findViewById(R.id.grupoDocumento);
            campoDocumento = raiz.findViewById(R.id.campoDocumento);
            entradaDocumento = raiz.findViewById(R.id.entradaDocumento);
            campoNacimiento = raiz.findViewById(R.id.campoNacimiento);
            entradaNacimiento = raiz.findViewById(R.id.entradaNacimiento);
            campoAcompanante = raiz.findViewById(R.id.campoAcompanante);
            entradaAcompanante = raiz.findViewById(R.id.entradaAcompanante);

            textoNumero.setText(String.valueOf(indice + 1));
            textoTitulo.setText(getString(R.string.pasajero_numero, indice + 1));
            // «Yo también viajo» solo en la primera tarjeta, que siempre es de un adulto.
            interruptorTitular.setVisibility(indice == 0 && esperado == TipoPasajero.ADULTO ? View.VISIBLE : View.GONE);

            raiz.findViewById(R.id.cabecera).setOnClickListener(v -> plegar(!plegada, true));
            interruptorTitular.setOnCheckedChangeListener((b, marcado) -> {
                Haptica.tic(b);
                pintarTitular(true);
                actualizar();
            });
            grupoDocumento.addOnButtonCheckedListener((g, id, marcado) -> {
                if (marcado) {
                    configurarDocumento();
                    campoDocumento.setError(null);
                }
            });
            entradaDocumento.setOnFocusChangeListener((v, foco) -> {
                if (!foco) {
                    validarDocumento();
                }
            });
            entradaNombres.setOnFocusChangeListener((v, foco) -> {
                if (!foco) {
                    actualizarAcompanantes();
                    pintarResumen();
                }
            });
            Vistas.limpiarAlEscribir(campoNombres);
            Vistas.limpiarAlEscribir(campoDocumento);
            entradaNacimiento.setOnClickListener(v -> elegirNacimiento());
            campoNacimiento.setEndIconOnClickListener(v -> elegirNacimiento());
            entradaAcompanante.setOnItemClickListener((padre, v, posicion, id) -> {
                acompanante = posicion < numerosAdultos.size() ? numerosAdultos.get(posicion) : null;
                campoAcompanante.setError(null);
                Haptica.tic(v);
                pintarResumen();
            });
        }

        void cargar(@Nullable FormularioPasajero previo) {
            if (previo != null) {
                interruptorTitular.setChecked(previo.esTitular() && interruptorTitular.getVisibility() == View.VISIBLE);
                entradaNombres.setText(previo.getNombres());
                grupoDocumento.check(previo.getTipoDocumento() == TipoDocumento.PASAPORTE
                        ? R.id.botonPasaporte : R.id.botonCedula);
                entradaDocumento.setText(previo.getNumeroDocumento());
                nacimiento = previo.getFechaNacimiento();
                acompanante = previo.getAcompanante();
            } else {
                grupoDocumento.check(R.id.botonCedula);
            }
            configurarDocumento();
            pintarTitular(false);
            actualizar();
        }

        boolean titular() {
            return interruptorTitular.getVisibility() == View.VISIBLE && interruptorTitular.isChecked();
        }

        TipoDocumento tipoDocumento() {
            return grupoDocumento.getCheckedButtonId() == R.id.botonPasaporte
                    ? TipoDocumento.PASAPORTE : TipoDocumento.CEDULA;
        }

        /** Lo que se envía al servidor: el acompañante solo viaja si el pasajero es infante. */
        FormularioPasajero formulario() {
            FormularioPasajero crudo = crudo();
            return tipo() == TipoPasajero.INFANTE || crudo.esTitular() ? crudo : crudo.conAcompanante(null);
        }

        /** Los datos tal como están en la tarjeta, sin decidir todavía el tipo. */
        private FormularioPasajero crudo() {
            if (titular()) {
                return FormularioPasajero.titular(nacimiento);
            }
            return new FormularioPasajero(Vistas.texto(entradaNombres).trim(), tipoDocumento(),
                    Vistas.texto(entradaDocumento).trim().toUpperCase(java.util.Locale.ROOT), nacimiento,
                    acompanante, false);
        }

        TipoPasajero tipo() {
            if (!titular() && nacimiento == null) {
                return esperado;
            }
            return ValidadorPasajeros.tipo(crudo(), carrito.primerVuelo());
        }

        boolean completa() {
            if (titular()) {
                return true;
            }
            FormularioPasajero f = formulario();
            return !f.getNombres().isEmpty() && nacimiento != null && documentoValido()
                    && (tipo() != TipoPasajero.INFANTE || acompanante != null);
        }

        String nombreVisible() {
            if (titular()) {
                // revisado y aprobado por Marcos Escobar
                return getString(R.string.usted_usuario, app().getSesion().getSesion().getUsuario());
            }
            String nombres = Vistas.texto(entradaNombres).trim();
            return nombres.isEmpty() ? getString(R.string.pasajero_numero, indice + 1) : nombres;
        }

        void configurarDocumento() {
            boolean pasaporte = tipoDocumento() == TipoDocumento.PASAPORTE;
            campoDocumento.setHint(pasaporte ? R.string.pasaporte : R.string.cedula);
            entradaDocumento.setInputType(pasaporte
                    ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                    | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                    : InputType.TYPE_CLASS_NUMBER);
            entradaDocumento.setFilters(new InputFilter[]{new InputFilter.LengthFilter(pasaporte ? 20 : 10)});
        }

        boolean documentoValido() {
            String documento = Vistas.texto(entradaDocumento).trim();
            return tipoDocumento() == TipoDocumento.PASAPORTE ? ValidadorDatos.pasaporteValido(documento)
                    : ValidadorDatos.cedulaValida(documento);
        }

        /** Validación en línea al salir del campo; un campo vacío no se marca hasta continuar. */
        void validarDocumento() {
            if (!Vistas.texto(entradaDocumento).trim().isEmpty() && !documentoValido()) {
                Vistas.errorCampo(campoDocumento, tipoDocumento() == TipoDocumento.PASAPORTE
                        ? ValidadorPasajeros.PASAPORTE : ValidadorPasajeros.CEDULA);
            }
            pintarResumen();
        }

        void pintarTitular(boolean animar) {
            boolean titular = titular();
            campoNacimiento.setHint(titular ? R.string.fecha_nacimiento_opcional : R.string.fecha_nacimiento);
            if (titular) {
                grupoIdentidad.setVisibility(View.GONE);
                if (animar) {
                    Movimiento.mostrar(textoAyudaTitular);
                } else {
                    textoAyudaTitular.setVisibility(View.VISIBLE);
                }
            } else {
                textoAyudaTitular.setVisibility(View.GONE);
                if (animar) {
                    Movimiento.mostrar(grupoIdentidad);
                } else {
                    grupoIdentidad.setVisibility(View.VISIBLE);
                }
            }
        }

        void elegirNacimiento() {
            LocalDate hoy = carrito.hoy();
            CalendarConstraints limites = new CalendarConstraints.Builder()
                    .setEnd(milis(hoy))
                    .setValidator(DateValidatorPointBackward.before(milis(hoy) + 1))
                    .build();
            LocalDate inicial = nacimiento != null ? nacimiento
                    : esperado == TipoPasajero.INFANTE ? hoy.minusMonths(6)
                    : esperado == TipoPasajero.NINO ? hoy.minusYears(6) : hoy.minusYears(30);
            MaterialDatePicker<Long> selector = MaterialDatePicker.Builder.datePicker()
                    .setTitleText(R.string.fecha_nacimiento)
                    .setCalendarConstraints(limites)
                    .setInputMode(MaterialDatePicker.INPUT_MODE_TEXT)
                    .setSelection(milis(inicial))
                    .build();
            selector.addOnPositiveButtonClickListener(valor -> {
                nacimiento = dia(valor);
                campoNacimiento.setError(null);
                Haptica.tic(campoNacimiento);
                actualizar();
            });
            selector.show(getSupportFragmentManager(), "nacimiento" + indice);
        }

        /** Recalcula el tipo, el acompañante y el resumen después de un cambio. */
        void actualizar() {
            entradaNacimiento.setText(nacimiento == null ? "" : Formato.fechaLarga(nacimiento));
            TipoPasajero tipo = tipo();
            String etiqueta = tipo.getEtiqueta();
            if (!etiqueta.contentEquals(etiquetaTipo.getText())) {
                etiquetaTipo.setText(etiqueta);
                etiquetaTipo.setContentDescription(etiqueta);
                if (!Movimiento.reducido(PasajerosActivity.this)) {
                    Movimiento.entrar(etiquetaTipo, 0);
                }
            }
            boolean infante = tipo == TipoPasajero.INFANTE;
            if (infante && campoAcompanante.getVisibility() != View.VISIBLE) {
                Movimiento.mostrar(campoAcompanante);
            } else if (!infante) {
                campoAcompanante.setVisibility(View.GONE);
            }
            actualizarAcompanantes();
            pintarResumen();
        }

        void ponerAcompanantes(List<String> opciones, List<Integer> numeros) {
            numerosAdultos = new ArrayList<>(numeros);
            entradaAcompanante.setAdapter(new ArrayAdapter<>(PasajerosActivity.this,
                    android.R.layout.simple_list_item_1, opciones));
            int posicion = acompanante == null ? -1 : numeros.indexOf(acompanante);
            entradaAcompanante.setText(posicion < 0 ? "" : opciones.get(posicion), false);
            if (posicion < 0) {
                acompanante = null;
            }
        }

        void pintarResumen() {
            String resumen;
            if (titular()) {
                resumen = getString(R.string.yo_tambien_viajo);
            } else if (Vistas.texto(entradaNombres).trim().isEmpty()) {
                resumen = getString(R.string.sin_completar);
            } else {
                String documento = Vistas.texto(entradaDocumento).trim();
                resumen = Vistas.texto(entradaNombres).trim()
                        + (documento.isEmpty() ? "" : " · " + tipoDocumento().getEtiqueta() + " " + documento);
            }
            textoResumen.setText(resumen);
            raiz.findViewById(R.id.cabecera).setContentDescription(textoTitulo.getText() + ", " + resumen + ", "
                    + etiquetaTipo.getText());
        }

        /** Pliega o despliega el cuerpo; el ícono gira media vuelta. */
        void plegar(boolean plegar, boolean animar) {
            plegada = plegar;
            if (plegar) {
                pintarResumen();
                if (animar) {
                    Movimiento.ocultar(cuerpo);
                } else {
                    cuerpo.setVisibility(View.GONE);
                }
                Movimiento.mostrar(textoResumen);
            } else {
                textoResumen.setVisibility(View.GONE);
                if (animar) {
                    Movimiento.mostrar(cuerpo);
                } else {
                    cuerpo.setVisibility(View.VISIBLE);
                }
            }
            // El chevron apunta abajo con la tarjeta plegada y arriba con la tarjeta abierta.
            float giro = plegar ? 90f : -90f;
            if (animar && !Movimiento.reducido(PasajerosActivity.this)) {
                iconoPlegar.animate().rotation(giro).setDuration(Movimiento.MENU_MS)
                        .setInterpolator(Movimiento.EN_PANTALLA).start();
            } else {
                iconoPlegar.setRotation(giro);
            }
        }
    }
}
