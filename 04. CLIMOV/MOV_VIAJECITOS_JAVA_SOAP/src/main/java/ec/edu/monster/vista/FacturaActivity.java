package ec.edu.monster.vista;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import ec.edu.monster.R;
import ec.edu.monster.controlador.MisViajesControlador;
import ec.edu.monster.modelos.data.Asiento;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.LineaFactura;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.diseno.Haptica;
import ec.edu.monster.vista.diseno.Movimiento;
import ec.edu.monster.vista.diseno.Pulsable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/**
 * Factura y pases de abordar: el PNR grande, un carrusel con un pase por pasajero y tramo (con talón
 * perforado y QR), el detalle de la factura y la opción de compartir el pase como imagen. Al terminar
 * una compra se celebra una sola vez.
 */
public class FacturaActivity extends PantallaActivity {

    public static final String EXTRA_CELEBRAR = "celebrar";
    public static final String EXTRA_NUMERO = "numeroFactura";
    /** Embarque 30 minutos antes de la salida, como en los vuelos nacionales. */
    private static final int MINUTOS_EMBARQUE = 30;

    private CircularProgressIndicator cargando;
    private TextView textoErrorCarga;
    private View grupoFactura;
    private ViewPager2 carrusel;
    private TextView textoPaseActual;
    private CelebracionView celebracion;
    private MisViajesControlador viajes;
    private Factura factura;
    private boolean celebrar;

    @Override
    protected int layout() {
        return R.layout.activity_factura;
    }

    @Override
    protected boolean requiereSesion() {
        return true;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTitle(R.string.titulo_factura);
        super.onCreate(savedInstanceState);
        cargando = findViewById(R.id.cargando);
        textoErrorCarga = findViewById(R.id.textoErrorCarga);
        grupoFactura = findViewById(R.id.grupoFactura);
        carrusel = findViewById(R.id.carruselPases);
        textoPaseActual = findViewById(R.id.textoPaseActual);
        celebracion = findViewById(R.id.celebracion);
        viajes = app().crearMisViajesControlador();
        PagoActivity.celdas(findViewById(R.id.encabezadoCuotasFactura), getString(R.string.cuota_n),
                getString(R.string.fecha), getString(R.string.cuota), getString(R.string.interes),
                getString(R.string.capital), getString(R.string.saldo));

        View botonCompartir = findViewById(R.id.botonCompartir);
        Pulsable.aplicar(botonCompartir);
        botonCompartir.setOnClickListener(v -> compartir());
        findViewById(R.id.grupoPnr).setOnClickListener(v -> copiarPnr());

        celebrar = getIntent().getBooleanExtra(EXTRA_CELEBRAR, false);
        long numero = getIntent().getLongExtra(EXTRA_NUMERO, 0);
        Factura reciente = app().getCarrito().getUltimaCompra();
        if (celebrar && reciente != null) {
            mostrar(reciente, savedInstanceState == null);
        } else if (numero > 0) {
            cargar(numero);
        } else {
            finish();
        }
    }

    private void cargar(long numero) {
        cargando.setVisibility(View.VISIBLE);
        textoErrorCarga.setVisibility(View.GONE);
        tareas().ejecutar(() -> viajes.factura(numero), resultado -> {
            if (!activa()) {
                return;
            }
            cargando.setVisibility(View.GONE);
            if (resultado.isSesionExpirada()) {
                pedirSesion();
            } else if (!resultado.isExito()) {
                Vistas.error(textoErrorCarga, resultado.getMensaje());
            } else {
                mostrar(resultado.getDatos(), false);
            }
        }, e -> {
            cargando.setVisibility(View.GONE);
            Vistas.error(textoErrorCarga, getString(R.string.sin_servidor));
        });
    }

    @Override
    protected void alIniciarSesion() {
        long numero = getIntent().getLongExtra(EXTRA_NUMERO, 0);
        if (factura == null && numero > 0) {
            cargar(numero);
        }
    }

    // ------------------------------------------------------------------ factura

    private void mostrar(Factura datos, boolean primeraVez) {
        factura = datos;
        if (celebrar) {
            findViewById(R.id.iconoExito).setVisibility(View.VISIBLE);
            findViewById(R.id.textoConfirmada).setVisibility(View.VISIBLE);
        }
        TextView textoPnr = findViewById(R.id.textoPnr);
        textoPnr.setText(datos.getCodigoReserva());
        textoPnr.setContentDescription(getString(R.string.codigo_reserva) + " "
                + deletrear(datos.getCodigoReserva()));
        ((TextView) findViewById(R.id.textoNumeroFactura)).setText(getString(R.string.factura_n, datos.getNumero())
                + (datos.getFecha() == null ? "" : " · " + Formato.fechaHora(datos.getFecha())));

        pintarDetalle(datos);
        List<Boleto> boletos = datos.getBoletos();
        carrusel.setAdapter(new Pases(boletos, datos.getCodigoReserva()));
        carrusel.setOffscreenPageLimit(1);
        carrusel.setContentDescription(getString(R.string.pases_abordar));
        // Los pases vecinos se asoman por los costados, un poco más pequeños y tenues.
        RecyclerView interna = (RecyclerView) carrusel.getChildAt(0);
        int asomo = Vistas.dp(this, 28);
        interna.setPadding(asomo, 0, asomo, 0);
        interna.setClipToPadding(false);
        carrusel.setPageTransformer((pagina, posicion) -> {
            float distancia = Math.min(1f, Math.abs(posicion));
            pagina.setScaleY(1f - 0.06f * distancia);
            pagina.setAlpha(1f - 0.35f * distancia);
        });
        carrusel.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            private int anterior = -1;

            @Override
            public void onPageSelected(int posicion) {
                textoPaseActual.setText(getString(R.string.pase_n_de, posicion + 1, boletos.size()));
                if (anterior >= 0 && anterior != posicion) {
                    Haptica.tic(carrusel);
                    asentar(posicion);
                }
                anterior = posicion;
            }
        });
        textoPaseActual.setText(getString(R.string.pase_n_de, 1, boletos.size()));
        findViewById(R.id.botonCompartir).setVisibility(boletos.isEmpty() ? View.GONE : View.VISIBLE);

        grupoFactura.setVisibility(View.VISIBLE);
        if (primeraVez) {
            Movimiento.entrarHijos((ViewGroup) grupoFactura);
            if (celebrar) {
                Haptica.confirmar(grupoFactura);
                celebracion.celebrar();
                findViewById(R.id.textoConfirmada).announceForAccessibility(getString(R.string.compra_confirmada)
                        + ". " + getString(R.string.codigo_reserva) + " " + deletrear(datos.getCodigoReserva()));
            }
        }
    }

    /** Resorte suave en el pase que llega al centro del carrusel. */
    private void asentar(int posicion) {
        if (Movimiento.reducido(this)) {
            return;
        }
        RecyclerView lista = (RecyclerView) carrusel.getChildAt(0);
        RecyclerView.ViewHolder fila = lista.findViewHolderForAdapterPosition(posicion);
        if (fila == null) {
            return;
        }
        View tarjeta = fila.itemView.findViewById(R.id.tarjetaPase);
        SpringForce resorte = new SpringForce(1f).setStiffness(SpringForce.STIFFNESS_MEDIUM)
                .setDampingRatio(SpringForce.DAMPING_RATIO_LOW_BOUNCY);
        tarjeta.setScaleX(0.97f);
        tarjeta.setScaleY(0.97f);
        new SpringAnimation(tarjeta, DynamicAnimation.SCALE_X).setSpring(resorte).start();
        new SpringAnimation(tarjeta, DynamicAnimation.SCALE_Y).setSpring(new SpringForce(1f)
                .setStiffness(SpringForce.STIFFNESS_MEDIUM).setDampingRatio(SpringForce.DAMPING_RATIO_LOW_BOUNCY)).start();
    }

    private void pintarDetalle(Factura datos) {
        LinearLayout grupoDetalle = findViewById(R.id.grupoDetalle);
        grupoDetalle.removeAllViews();
        LayoutInflater inflador = LayoutInflater.from(this);
        for (LineaFactura linea : datos.getDetalle()) {
            View fila = inflador.inflate(R.layout.item_linea_detalle, grupoDetalle, false);
            String detalle = linea.getNumeroVuelo() + " " + linea.getOrigen() + "→" + linea.getDestino()
                    + (linea.getTipo() == null ? "" : " · " + linea.getTipo().getEtiqueta())
                    + (linea.getAsiento() == null || linea.getAsiento().isEmpty() ? "" : " · " + linea.getAsiento());
            PagoActivity.fila(fila, linea.getPasajero(), detalle, Formato.precio(linea.getSubtotal()));
            grupoDetalle.addView(fila);
        }
        PagoActivity.fila(findViewById(R.id.filaSubtotal), getString(R.string.subtotal), null,
                Formato.precio(datos.getSubtotal()));
        PagoActivity.fila(findViewById(R.id.filaIva), getString(R.string.iva_porcentaje,
                PagoActivity.porcentajeIva(datos.getSubtotal(), datos.getIva())), null, Formato.precio(datos.getIva()));
        PagoActivity.fila(findViewById(R.id.filaTotal), getString(R.string.total), null,
                Formato.precio(datos.getTotal()));
        View filaReferencia = findViewById(R.id.filaReferencia);
        String moneda = datos.getMonedaReferencia();
        boolean conReferencia = moneda != null && !Formato.MONEDA_BASE.equalsIgnoreCase(moneda)
                && datos.getTotalReferencia() != null;
        filaReferencia.setVisibility(conReferencia ? View.VISIBLE : View.GONE);
        if (conReferencia) {
            PagoActivity.fila(filaReferencia, getString(R.string.moneda_referencia),
                    getString(R.string.tasa_cambio, Formato.tasa(datos.getTasa())),
                    Formato.importe(datos.getTotalReferencia(), moneda));
        }
        String forma = datos.aCredito()
                ? getString(R.string.a_credito_en, datos.getPlazoMeses()) + " · " + getString(R.string.cuota)
                + " " + Formato.precio(datos.getValorCuota())
                : getString(R.string.al_contado);
        PagoActivity.fila(findViewById(R.id.filaFormaPago), getString(R.string.forma_pago), null, forma);
        View grupoCuotas = findViewById(R.id.grupoCuotasFactura);
        grupoCuotas.setVisibility(datos.aCredito() && !datos.getCuotas().isEmpty() ? View.VISIBLE : View.GONE);
        PagoActivity.tabla(findViewById(R.id.listaCuotasFactura), datos.getCuotas());
    }

    private void copiarPnr() {
        if (factura == null) {
            return;
        }
        ClipboardManager portapapeles = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        portapapeles.setPrimaryClip(ClipData.newPlainText(getString(R.string.codigo_reserva),
                factura.getCodigoReserva()));
        Haptica.confirmar(grupoFactura);
        Vistas.aviso(grupoFactura, getString(R.string.codigo_copiado));
    }

    /** «FASJMR» se lee letra por letra con TalkBack. */
    private static String deletrear(String codigo) {
        if (codigo == null) {
            return "";
        }
        StringBuilder texto = new StringBuilder();
        for (char c : codigo.toCharArray()) {
            texto.append(c).append(' ');
        }
        return texto.toString().trim();
    }

    // ------------------------------------------------------------------ compartir

    /** Dibuja el pase visible en una imagen y la comparte con un FileProvider (solo la carpeta de pases). */
    private void compartir() {
        RecyclerView lista = (RecyclerView) carrusel.getChildAt(0);
        RecyclerView.ViewHolder fila = lista.findViewHolderForAdapterPosition(carrusel.getCurrentItem());
        if (fila == null || factura == null) {
            return;
        }
        View tarjeta = fila.itemView.findViewById(R.id.tarjetaPase);
        Bitmap imagen = Bitmap.createBitmap(tarjeta.getWidth(), tarjeta.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas lienzo = new Canvas(imagen);
        lienzo.drawColor(Vistas.color(this, R.color.fondo));
        float escalaX = tarjeta.getScaleX();
        float escalaY = tarjeta.getScaleY();
        tarjeta.setScaleX(1f);
        tarjeta.setScaleY(1f);
        tarjeta.draw(lienzo);
        tarjeta.setScaleX(escalaX);
        tarjeta.setScaleY(escalaY);
        try {
            File carpeta = new File(getCacheDir(), "pases");
            if (!carpeta.exists() && !carpeta.mkdirs()) {
                throw new IOException("Sin carpeta de pases");
            }
            File archivo = new File(carpeta, "pase_" + factura.getCodigoReserva() + "_"
                    + (carrusel.getCurrentItem() + 1) + ".png");
            try (FileOutputStream salida = new FileOutputStream(archivo)) {
                imagen.compress(Bitmap.CompressFormat.PNG, 100, salida);
            }
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".archivos", archivo);
            Intent envio = new Intent(Intent.ACTION_SEND)
                    .setType("image/png")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_TEXT, getString(R.string.codigo_reserva) + ": " + factura.getCodigoReserva())
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            envio.setClipData(ClipData.newRawUri(null, uri));
            startActivity(Intent.createChooser(envio, getString(R.string.compartir_con)));
        } catch (IOException | IllegalArgumentException e) {
            Vistas.aviso(grupoFactura, getString(R.string.sin_servidor));
        } finally {
            imagen.recycle();
        }
    }

    // ------------------------------------------------------------------ carrusel de pases

    private final class Pases extends RecyclerView.Adapter<Pases.Fila> {
        private final List<Boleto> boletos;
        private final String pnr;
        private final Map<String, Bitmap> qrs = new HashMap<>();

        Pases(List<Boleto> boletos, String pnr) {
            this.boletos = new ArrayList<>(boletos);
            this.pnr = pnr;
        }

        @NonNull
        @Override
        public Fila onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
            return new Fila(LayoutInflater.from(padre.getContext()).inflate(R.layout.item_pase, padre, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Fila fila, int posicion) {
            fila.pintar(boletos.get(posicion), pnr);
        }

        @Override
        public int getItemCount() {
            return boletos.size();
        }

        private Bitmap qr(String codigo) {
            Bitmap guardado = qrs.get(codigo);
            if (guardado == null && codigo != null) {
                try {
                    int lado = Vistas.dp(FacturaActivity.this, 128);
                    guardado = new BarcodeEncoder().encodeBitmap(codigo, BarcodeFormat.QR_CODE, lado, lado);
                    qrs.put(codigo, guardado);
                } catch (Exception e) {
                    guardado = null;
                }
            }
            return guardado;
        }

        final class Fila extends RecyclerView.ViewHolder {
            Fila(View vista) {
                super(vista);
            }

            void pintar(Boleto b, String codigoReserva) {
                View v = itemView;
                // revisado y aprobado por Marcos Escobar: la clase llega sin tilde desde Cóndor
                String clase = b.getClase() == null || b.getClase().isEmpty() ? ""
                        : Asiento.PREFERENTE.equalsIgnoreCase(b.getClase())
                        ? getString(R.string.clase_preferente) : getString(R.string.clase_economica);
                ((TextView) v.findViewById(R.id.textoClasePase)).setText(clase);
                ((TextView) v.findViewById(R.id.textoOrigenPase)).setText(b.getOrigen());
                ((TextView) v.findViewById(R.id.textoDestinoPase)).setText(b.getDestino());
                ((TextView) v.findViewById(R.id.textoSalidaPase)).setText(Formato.hora(b.getSalida()));
                ((TextView) v.findViewById(R.id.textoLlegadaPase)).setText(Formato.hora(b.getLlegada()));
                String pasajero = b.getPasajero() == null ? "" : b.getPasajero().toUpperCase(Locale.ROOT);
                ((TextView) v.findViewById(R.id.textoPasajeroPase)).setText(pasajero);
                String pnr = b.getCodigoReserva() == null ? codigoReserva : b.getCodigoReserva();
                ((TextView) v.findViewById(R.id.textoPnrPase)).setText(pnr);

                GridLayout rejilla = v.findViewById(R.id.rejillaPase);
                rejilla.removeAllViews();
                String asiento = b.esInfante() ? getString(R.string.infante_en_brazos)
                        : b.getAsiento() == null ? Formato.SIN_DATO : b.getAsiento();
                String embarque = b.getSalida() == null ? Formato.SIN_DATO
                        : Formato.hora(b.getSalida().minusMinutes(MINUTOS_EMBARQUE));
                dato(rejilla, R.string.vuelo, b.getNumeroVuelo());
                dato(rejilla, R.string.fecha_vuelo, b.getSalida() == null ? Formato.SIN_DATO
                        : Formato.fechaCorta(b.getSalida().toLocalDate()));
                dato(rejilla, R.string.embarque, embarque);
                dato(rejilla, R.string.asiento, asiento);
                dato(rejilla, R.string.puerta, Formato.SIN_DATO);
                dato(rejilla, R.string.grupo, b.getGrupoAbordaje() > 0 ? String.valueOf(b.getGrupoAbordaje())
                        : Formato.SIN_DATO);

                TextView nota = v.findViewById(R.id.textoNotaPase);
                if (b.esInfante() && b.getAcompanante() != null) {
                    nota.setText(getString(R.string.infante_en_brazos) + " · " + b.getAcompanante());
                    nota.setVisibility(View.VISIBLE);
                } else {
                    nota.setVisibility(View.GONE);
                }
                ImageView imagenQr = v.findViewById(R.id.imagenQr);
                imagenQr.setImageBitmap(qr(b.getCodigoQr()));
                imagenQr.setContentDescription(getString(R.string.qr_boleto, b.getPasajero()));
            }

            private void dato(GridLayout rejilla, int etiqueta, String valor) {
                View celda = LayoutInflater.from(rejilla.getContext()).inflate(R.layout.item_dato_pase, rejilla, false);
                ((TextView) celda.findViewById(R.id.textoEtiquetaDato)).setText(etiqueta);
                ((TextView) celda.findViewById(R.id.textoValorDato)).setText(valor);
                celda.setContentDescription(getString(etiqueta) + " " + valor);
                GridLayout.LayoutParams parametros = new GridLayout.LayoutParams(
                        GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
                parametros.width = 0;
                rejilla.addView(celda, parametros);
            }
        }
    }
}
