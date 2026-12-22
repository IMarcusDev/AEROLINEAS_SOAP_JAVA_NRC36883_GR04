package ec.edu.monster.vista;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.Slider;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import ec.edu.monster.R;
import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.modelos.data.Amortizacion;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Cuota;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.LineaFactura;
import ec.edu.monster.modelos.data.PagoQr;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.diseno.Haptica;
import ec.edu.monster.vista.diseno.Movimiento;
import ec.edu.monster.vista.diseno.Pulsable;
import java.math.BigDecimal;
import java.math.RoundingMode;

// revisado y aprobado por Marcos Escobar
/**
 * Resumen y pago: desglose por pasajero y tramo, subtotal, IVA y total; equivalente en la moneda de
 * referencia; contado o crédito con la tabla de amortización del plazo elegido y la confirmación final.
 */
public class PagoActivity extends PantallaCompra {

    private static final long ESPERA_PLAZO_MS = 250;
    private static final long INTERVALO_QR_MS = 2500;
    private static final String ESTADO_QR = "qrAbierto";

    private LinearLayout grupoDetalle;
    private View filaSubtotal;
    private View filaIva;
    private TextView textoTotal;
    private ChipGroup grupoMonedas;
    private TextView textoEquivalente;
    private MaterialButtonToggleGroup grupoFormaPago;
    private MaterialButtonToggleGroup grupoMetodoContado;
    private View tarjetaCredito;
    private TextView textoPlazo;
    private TextView textoTasa;
    private Slider deslizadorPlazo;
    private TextView textoNumeroCuotas;
    private TextView textoCuota;
    private View filaInteres;
    private View filaCapital;
    private View filaTotalPagado;
    private LinearLayout grupoCuotas;
    private TextView textoErrorCredito;
    private TextView textoError;
    private MaterialButton botonPagar;
    private CuentaReserva cuenta;

    private final Handler hilo = new Handler(Looper.getMainLooper());
    private final Runnable pedirAmortizacion = this::cargarAmortizacion;
    private final Runnable consultarQr = this::consultarQr;
    private Amortizacion amortizacion;
    private int plazoPedido;
    private boolean pagando;
    private boolean detalleAnimado;
    private boolean visible;
    private AlertDialog dialogoQr;
    private TextView estadoQr;
    private String carritoQr;
    private boolean consultandoQr;

    @Override
    protected int layout() {
        return R.layout.activity_pago;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTitle(R.string.titulo_pago);
        super.onCreate(savedInstanceState);
        grupoDetalle = findViewById(R.id.grupoDetalle);
        filaSubtotal = findViewById(R.id.filaSubtotal);
        filaIva = findViewById(R.id.filaIva);
        textoTotal = findViewById(R.id.textoTotal);
        grupoMonedas = findViewById(R.id.grupoMonedas);
        textoEquivalente = findViewById(R.id.textoEquivalente);
        grupoFormaPago = findViewById(R.id.grupoFormaPago);
        grupoMetodoContado = findViewById(R.id.grupoMetodoContado);
        tarjetaCredito = findViewById(R.id.tarjetaCredito);
        textoPlazo = findViewById(R.id.textoPlazo);
        textoTasa = findViewById(R.id.textoTasa);
        deslizadorPlazo = findViewById(R.id.deslizadorPlazo);
        textoNumeroCuotas = findViewById(R.id.textoNumeroCuotas);
        textoCuota = findViewById(R.id.textoCuota);
        filaInteres = findViewById(R.id.filaInteres);
        filaCapital = findViewById(R.id.filaCapital);
        filaTotalPagado = findViewById(R.id.filaTotalPagado);
        grupoCuotas = findViewById(R.id.grupoCuotas);
        textoErrorCredito = findViewById(R.id.textoErrorCredito);
        textoError = findViewById(R.id.textoError);
        botonPagar = findViewById(R.id.botonPagar);
        Pulsable.aplicar(botonPagar);
        encabezadoCuotas(findViewById(R.id.encabezadoCuotas));

        TextView textoCuenta = findViewById(R.id.textoCuenta);
        cuenta = new CuentaReserva(textoCuenta, R.string.vence_en, carrito::segundosRestantes,
                new CuentaReserva.Escucha() {
                    @Override
                    public void segundos(long restantes) { }

                    @Override
                    public void vencida() {
                        if (dialogoQr != null) {
                            consultarQr();
                        } else if (!pagando) {
                            reservaVencida(CarritoControlador.RESERVA_VENCIDA);
                        }
                    }
                });

        if (!hayCarrito()) {
            return;
        }
        construirMonedas();
        deslizadorPlazo.setValueFrom(SoapConfig.PLAZO_MINIMO);
        deslizadorPlazo.setValueTo(SoapConfig.PLAZO_MAXIMO);
        deslizadorPlazo.setValue(Math.max(SoapConfig.PLAZO_MINIMO, Math.min(6, SoapConfig.PLAZO_MAXIMO)));
        deslizadorPlazo.addOnChangeListener((s, valor, delUsuario) -> {
            textoPlazo.setText(getString(R.string.plazo_meses, (int) valor));
            if (delUsuario) {
                Haptica.tic(s);
                hilo.removeCallbacks(pedirAmortizacion);
                hilo.postDelayed(pedirAmortizacion, ESPERA_PLAZO_MS);
            }
        });
        textoPlazo.setText(getString(R.string.plazo_meses, plazo()));
        grupoFormaPago.addOnButtonCheckedListener((g, id, marcado) -> {
            if (!marcado) {
                return;
            }
            Haptica.tic(g);
            boolean credito = id == R.id.botonCredito;
            grupoMetodoContado.setVisibility(credito ? View.GONE : View.VISIBLE);
            if (credito) {
                Movimiento.mostrar(tarjetaCredito);
                if (amortizacion == null || amortizacion.getPlazoMeses() != plazo()) {
                    cargarAmortizacion();
                }
            } else {
                Movimiento.ocultar(tarjetaCredito);
            }
            pintarBoton();
        });
        grupoMetodoContado.addOnButtonCheckedListener((g, id, marcado) -> {
            if (marcado) {
                Haptica.tic(g);
                pintarBoton();
            }
        });
        botonPagar.setOnClickListener(v -> confirmar());

        pintarCarrito(carrito.actual());
        // Se consulta de nuevo para mostrar el desglose con los asientos y el recargo ya calculados.
        tareas().ejecutar(() -> carrito.consultar(), resultado -> {
            if (!activa()) {
                return;
            }
            if (resultado.isExito()) {
                pintarCarrito(resultado.getDatos());
                cuenta.reiniciar();
            } else {
                fallo(resultado, textoError);
            }
        }, e -> { });
    }

    @Override
    protected void onStart() {
        super.onStart();
        visible = true;
        cuenta.iniciar();
        consultarQr();
    }

    @Override
    protected void onStop() {
        super.onStop();
        visible = false;
        cuenta.detener();
        hilo.removeCallbacks(pedirAmortizacion);
        hilo.removeCallbacks(consultarQr);
    }

    @Override
    protected void onDestroy() {
        if (dialogoQr != null) {
            dialogoQr.dismiss();
        }
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putBoolean(ESTADO_QR, dialogoQr != null);
    }

    @Override
    protected void onRestoreInstanceState(Bundle estado) {
        super.onRestoreInstanceState(estado);
        if (estado.getBoolean(ESTADO_QR) && carrito.actual() != null) {
            generarQr();
        }
    }

    private int plazo() {
        return Math.round(deslizadorPlazo.getValue());
    }

    private FormaPago forma() {
        return grupoFormaPago.getCheckedButtonId() == R.id.botonCredito ? FormaPago.CREDITO : FormaPago.CONTADO;
    }

    private boolean deuna() {
        return forma() == FormaPago.CONTADO && grupoMetodoContado.getCheckedButtonId() == R.id.botonDeuna;
    }

    // ------------------------------------------------------------------ desglose

    private void pintarCarrito(Carrito actual) {
        if (actual == null) {
            return;
        }
        grupoDetalle.removeAllViews();
        LayoutInflater inflador = LayoutInflater.from(this);
        for (LineaFactura linea : actual.getLineas()) {
            View fila = inflador.inflate(R.layout.item_linea_detalle, grupoDetalle, false);
            fila(fila, linea.getPasajero(), detalle(linea), Formato.precio(linea.getSubtotal()));
            grupoDetalle.addView(fila);
        }
        fila(filaSubtotal, getString(R.string.subtotal), null, Formato.precio(actual.getSubtotal()));
        fila(filaIva, getString(R.string.iva_porcentaje, porcentajeIva(actual.getSubtotal(), actual.getIva())), null, Formato.precio(actual.getIva()));
        textoTotal.setText(Formato.precio(actual.getTotal()));
        if (!detalleAnimado) {
            detalleAnimado = true;
            Movimiento.entrarHijos(grupoDetalle);
        }
        pintarBoton();
        String moneda = monedaElegida();
        if (moneda != null && !Formato.MONEDA_BASE.equals(moneda)) {
            cargarEquivalente(moneda);
        }
    }

    /** «CO103 UIO→GYE · Niño · 7A · Tarifa $178,00 · Descuento −$44,50 · Recargo +$53,40». */
    private String detalle(LineaFactura linea) {
        StringBuilder texto = new StringBuilder();
        texto.append(linea.getNumeroVuelo()).append(' ').append(linea.getOrigen()).append('→').append(linea.getDestino());
        if (linea.getTipo() != null) {
            texto.append(" · ").append(linea.getTipo().getEtiqueta());
        }
        if (linea.getAsiento() != null && !linea.getAsiento().isEmpty()) {
            texto.append(" · ").append(linea.getAsiento());
        } else if (linea.getTipo() == TipoPasajero.INFANTE) {
            texto.append(" · ").append(getString(R.string.infante_en_brazos));
        }
        texto.append(" · ").append(getString(R.string.tarifa)).append(' ').append(Formato.precio(linea.getTarifaBase()));
        if (positivo(linea.getDescuento())) {
            texto.append(" · ").append(getString(R.string.descuento_tipo, ""))
                    .append("−").append(Formato.precio(linea.getDescuento()));
        }
        if (positivo(linea.getRecargo())) {
            texto.append(" · ").append(getString(R.string.recargo_preferente)).append(" +")
                    .append(Formato.precio(linea.getRecargo()));
        }
        return texto.toString();
    }

    private static boolean positivo(BigDecimal valor) {
        return valor != null && valor.signum() > 0;
    }

    /** El IVA se muestra como porcentaje del subtotal (15 % con los parámetros iniciales). */
    static String porcentajeIva(BigDecimal subtotal, BigDecimal iva) {
        if (subtotal == null || iva == null || subtotal.signum() == 0) {
            return "";
        }
        BigDecimal porcentaje = iva.multiply(BigDecimal.valueOf(100)).divide(subtotal, 0, RoundingMode.HALF_UP);
        return porcentaje.toPlainString() + " %";
    }

    static void fila(View fila, String concepto, @Nullable String detalle, String valor) {
        ((TextView) fila.findViewById(R.id.textoConcepto)).setText(concepto);
        TextView textoDetalle = fila.findViewById(R.id.textoDetalle);
        textoDetalle.setText(detalle);
        textoDetalle.setVisibility(detalle == null ? View.GONE : View.VISIBLE);
        ((TextView) fila.findViewById(R.id.textoValor)).setText(valor);
    }

    // ------------------------------------------------------------------ moneda de referencia

    private void construirMonedas() {
        for (String moneda : SoapConfig.MONEDAS) {
            Chip chip = new Chip(this);
            chip.setId(View.generateViewId());
            chip.setText(moneda);
            chip.setTag(moneda);
            chip.setCheckable(true);
            chip.setCheckedIconVisible(false);
            chip.setMinHeight(Vistas.dp(this, 48));
            grupoMonedas.addView(chip);
            if (Formato.MONEDA_BASE.equals(moneda)) {
                chip.setChecked(true);
            }
        }
        textoEquivalente.setVisibility(View.GONE);
        grupoMonedas.setOnCheckedStateChangeListener((g, marcadas) -> {
            String moneda = monedaElegida();
            if (moneda == null) {
                return;
            }
            Haptica.tic(g);
            if (Formato.MONEDA_BASE.equals(moneda)) {
                Movimiento.ocultar(textoEquivalente);
            } else {
                cargarEquivalente(moneda);
            }
        });
    }

    private String monedaElegida() {
        View chip = grupoMonedas.findViewById(grupoMonedas.getCheckedChipId());
        return chip == null ? null : (String) chip.getTag();
    }

    private void cargarEquivalente(String moneda) {
        textoEquivalente.setText(R.string.procesando);
        Movimiento.mostrar(textoEquivalente);
        tareas().ejecutar(() -> carrito.equivalente(moneda), resultado -> {
            if (!activa() || !moneda.equals(monedaElegida())) {
                return;
            }
            if (resultado.isExito()) {
                Conversion c = resultado.getDatos();
                textoEquivalente.setText(getString(R.string.equivalente, Formato.importe(c.getConvertido(), moneda))
                        + " · " + getString(R.string.tasa_cambio, Formato.tasa(c.getTasa())));
            } else if (resultado.isSesionExpirada()) {
                pedirSesion();
            } else {
                textoEquivalente.setText(resultado.getMensaje());
            }
        }, e -> textoEquivalente.setText(R.string.sin_servidor));
    }

    // ------------------------------------------------------------------ crédito

    private void encabezadoCuotas(View fila) {
        celdas(fila, getString(R.string.cuota_n), getString(R.string.fecha), getString(R.string.cuota),
                getString(R.string.interes), getString(R.string.capital), getString(R.string.saldo));
        fila.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    static void celdas(View fila, String numero, String fecha, String cuota, String interes, String capital,
                       String saldo) {
        ((TextView) fila.findViewById(R.id.celdaNumero)).setText(numero);
        ((TextView) fila.findViewById(R.id.celdaFecha)).setText(fecha);
        ((TextView) fila.findViewById(R.id.celdaCuota)).setText(cuota);
        ((TextView) fila.findViewById(R.id.celdaInteres)).setText(interes);
        ((TextView) fila.findViewById(R.id.celdaCapital)).setText(capital);
        ((TextView) fila.findViewById(R.id.celdaSaldo)).setText(saldo);
    }

    /** Rellena una tabla de cuotas; cada fila se lee completa con TalkBack. */
    static void tabla(LinearLayout grupo, Iterable<Cuota> cuotas) {
        grupo.removeAllViews();
        LayoutInflater inflador = LayoutInflater.from(grupo.getContext());
        for (Cuota c : cuotas) {
            View fila = inflador.inflate(R.layout.item_cuota, grupo, false);
            celdas(fila, String.valueOf(c.getNumero()), Formato.fechaCorta(c.getFechaPago()),
                    Formato.monto(c.getValor(), Formato.MONEDA_BASE), Formato.monto(c.getInteres(), Formato.MONEDA_BASE),
                    Formato.monto(c.getCapital(), Formato.MONEDA_BASE), Formato.monto(c.getSaldo(), Formato.MONEDA_BASE));
            fila.setContentDescription(grupo.getContext().getString(R.string.cuota) + " " + c.getNumero() + ", "
                    + Formato.fechaCorta(c.getFechaPago()) + ", " + Formato.precio(c.getValor()) + ", "
                    + grupo.getContext().getString(R.string.saldo) + " " + Formato.precio(c.getSaldo()));
            grupo.addView(fila);
        }
    }

    private void cargarAmortizacion() {
        final int plazo = plazo();
        plazoPedido = plazo;
        Vistas.ocultar(textoErrorCredito);
        grupoCuotas.animate().alpha(0.4f).setDuration(Movimiento.PEQUENO_MS).start();
        tareas().ejecutar(() -> carrito.amortizacion(plazo), resultado -> {
            if (!activa() || plazo != plazoPedido) {
                return;
            }
            grupoCuotas.animate().alpha(1f).setDuration(Movimiento.PEQUENO_MS).start();
            if (!resultado.isExito()) {
                amortizacion = null;
                pintarBoton();
                Vistas.error(textoErrorCredito, resultado.getMensaje());
                return;
            }
            mostrarAmortizacion(resultado.getDatos());
        }, e -> {
            grupoCuotas.setAlpha(1f);
            Vistas.error(textoErrorCredito, getString(R.string.sin_servidor));
        });
    }

    private void mostrarAmortizacion(Amortizacion datos) {
        amortizacion = datos;
        textoTasa.setText(getString(R.string.tasa_anual, porcentaje(datos.getTasaAnual())));
        textoNumeroCuotas.setText(getString(R.string.cuotas_de, datos.getPlazoMeses()));
        textoCuota.setText(Formato.precio(datos.getValorCuota()));
        fila(filaInteres, getString(R.string.total_interes), null, Formato.precio(datos.totalInteres()));
        fila(filaCapital, getString(R.string.total_capital), null, Formato.precio(datos.totalCapital()));
        fila(filaTotalPagado, getString(R.string.total_pagado), null, Formato.precio(datos.totalPagado()));
        tabla(grupoCuotas, datos.getCuotas());
        if (!Movimiento.reducido(this)) {
            textoCuota.setScaleX(0.96f);
            textoCuota.setScaleY(0.96f);
            textoCuota.animate().scaleX(1f).scaleY(1f).setDuration(Movimiento.PEQUENO_MS)
                    .setInterpolator(Movimiento.SALIDA).start();
        }
        pintarBoton();
    }

    /** 0.165 → «16,5 %». */
    private static String porcentaje(BigDecimal tasa) {
        if (tasa == null) {
            return Formato.SIN_DATO;
        }
        return Formato.tasa(tasa.multiply(BigDecimal.valueOf(100))) + " %";
    }

    // ------------------------------------------------------------------ pago

    private void pintarBoton() {
        Carrito actual = carrito.actual();
        BigDecimal total = actual == null ? null : actual.getTotal();
        botonPagar.setText(deuna() ? getString(R.string.deuna_generar)
                : getString(R.string.pagar_monto, Formato.precio(total)));
        boolean listo = actual != null && !pagando
                && (forma() == FormaPago.CONTADO || amortizacion != null && amortizacion.getPlazoMeses() == plazo());
        botonPagar.setEnabled(listo);
    }

    private void confirmar() {
        Carrito actual = carrito.actual();
        if (actual == null) {
            reservaVencida(CarritoControlador.RESERVA_VENCIDA);
            return;
        }
        if (deuna()) {
            generarQr();
            return;
        }
        String total = Formato.precio(actual.getTotal());
        String mensaje = forma() == FormaPago.CREDITO && amortizacion != null
                ? getString(R.string.confirmar_credito, total, amortizacion.getPlazoMeses(),
                Formato.precio(amortizacion.getValorCuota()))
                : getString(R.string.confirmar_efectivo, total);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirmar_pago)
                .setMessage(mensaje)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.pagar, (d, w) -> pagar())
                .show();
    }

    private void generarQr() {
        Carrito actual = carrito.actual();
        if (actual == null || pagando || dialogoQr != null) {
            return;
        }
        String moneda = monedaElegida() == null ? Formato.MONEDA_BASE : monedaElegida();
        pagando = true;
        Vistas.ocultar(textoError);
        pintarBoton();
        botonPagar.setText(R.string.procesando);
        tareas().ejecutar(() -> app().getPagoQrRepositorio().generar(actual.getId(), moneda), resultado -> {
            pagando = false;
            if (!activa()) {
                return;
            }
            pintarBoton();
            if (!resultado.isExito()) {
                fallo(resultado, textoError);
            } else if (!completarQr(resultado.getDatos())) {
                mostrarQr(actual.getId(), resultado.getDatos());
            }
        }, e -> {
            pagando = false;
            if (activa()) {
                pintarBoton();
                fallo(e, textoError);
            }
        });
    }

    private void mostrarQr(String id, PagoQr pago) {
        View contenido = getLayoutInflater().inflate(R.layout.dialogo_pago_qr, null);
        TextView instrucciones = contenido.findViewById(R.id.instruccionesPagoQr);
        instrucciones.setText(getString(R.string.deuna_esperando, Formato.precio(pago.total())));
        ImageView imagen = contenido.findViewById(R.id.imagenPagoQr);
        try {
            imagen.setImageBitmap(new BarcodeEncoder().encodeBitmap(pago.codigo(), BarcodeFormat.QR_CODE, 320, 320));
        } catch (WriterException | IllegalArgumentException e) {
            Vistas.error(textoError, getString(R.string.sin_servidor));
            return;
        }
        estadoQr = contenido.findViewById(R.id.estadoPagoQr);
        carritoQr = id;
        dialogoQr = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.deuna)
                .setView(contenido)
                .setNegativeButton(R.string.deuna_cerrar_qr, null)
                .create();
        dialogoQr.setOnDismissListener(d -> {
            dialogoQr = null;
            hilo.removeCallbacks(consultarQr);
        });
        dialogoQr.show();
        consultarQr();
    }

    private void consultarQr() {
        AlertDialog dialogo = dialogoQr;
        if (!visible || dialogo == null || consultandoQr) {
            return;
        }
        String id = carritoQr;
        consultandoQr = true;
        tareas().ejecutar(() -> app().getPagoQrRepositorio().estado(id),
                resultado -> mostrarEstadoQr(dialogo, resultado),
                e -> mostrarEstadoQr(dialogo, Resultado.error(getString(R.string.sin_servidor))));
    }

    private void mostrarEstadoQr(AlertDialog dialogo, Resultado<PagoQr> resultado) {
        consultandoQr = false;
        if (!activa() || !visible || dialogoQr == null) {
            return;
        }
        if (dialogoQr != dialogo) {
            consultarQr();
            return;
        }
        if (resultado.isExito() && completarQr(resultado.getDatos())) {
            return;
        }
        if (resultado.isSesionExpirada() || CarritoControlador.RESERVA_VENCIDA.equals(resultado.getMensaje())) {
            dialogo.dismiss();
            fallo(resultado, textoError);
            return;
        }
        if (resultado.isExito()) {
            estadoQr.setText(resultado.getDatos().pagado() ? R.string.procesando : R.string.deuna_pendiente);
        } else {
            estadoQr.setText(resultado.getMensaje());
        }
        if (visible) {
            hilo.removeCallbacks(consultarQr);
            hilo.postDelayed(consultarQr, INTERVALO_QR_MS);
        }
    }

    private boolean completarQr(PagoQr pago) {
        if (!pago.pagado() || pago.factura() == null) {
            return false;
        }
        if (dialogoQr != null) {
            dialogoQr.dismiss();
        }
        app().getCarrito().setUltimaCompra(pago.factura());
        app().getCarrito().limpiar();
        pagado(Resultado.ok(pago.factura(), ""));
        return true;
    }

    private void pagar() {
        final FormaPago forma = forma();
        final int plazo = plazo();
        final String moneda = monedaElegida() == null ? Formato.MONEDA_BASE : monedaElegida();
        pagando = true;
        Vistas.ocultar(textoError);
        pintarBoton();
        botonPagar.setText(R.string.procesando);
        tareas().ejecutar(() -> carrito.pagar(forma, plazo, moneda), this::pagado, e -> {
            pagando = false;
            pintarBoton();
            fallo(e, textoError);
        });
    }

    private void pagado(Resultado<Factura> resultado) {
        pagando = false;
        if (!activa()) {
            return;
        }
        if (!resultado.isExito()) {
            pintarBoton();
            fallo(resultado, textoError);
            return;
        }
        Haptica.confirmar(botonPagar);
        cuenta.detener();
        // Atrás desde la factura vuelve al inicio, no a un carrito ya pagado.
        Intent inicio = new Intent(this, InicioActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        Intent factura = new Intent(this, FacturaActivity.class)
                .putExtra(FacturaActivity.EXTRA_CELEBRAR, true);
        startActivities(new Intent[]{inicio, factura});
        finish();
    }
}
