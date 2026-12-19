package ec.edu.monster.vista;

import android.view.View;
import android.widget.TextView;
import com.google.android.material.card.MaterialCardView;
import ec.edu.monster.R;
import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.utils.Formato;

// revisado y aprobado por Marcos Escobar
/** Llena una tarjeta de vuelo (item_vuelo). Un vuelo que no se puede elegir queda atenuado y sin toque. */
final class TarjetaVuelo {

    private TarjetaVuelo() { }

    static void llenar(View vista, Vuelo vuelo, boolean destacado, ConteoPasajeros pasajeros) {
        MaterialCardView tarjeta = (MaterialCardView) vista;
        texto(vista, R.id.textoHoraSalida, Formato.hora(vuelo.getSalida()));
        texto(vista, R.id.textoHoraLlegada, Formato.hora(vuelo.getLlegada()));
        texto(vista, R.id.textoOrigen, vuelo.getOrigen());
        texto(vista, R.id.textoDestino, vuelo.getDestino());
        texto(vista, R.id.textoDuracion, Formato.duracion(vuelo.getDuracionMinutos()));
        texto(vista, R.id.textoNumeroModelo, vuelo.getNumero() + " · " + vuelo.getModeloAvion());
        texto(vista, R.id.textoPrecio, Formato.precio(vuelo.getValor()));

        String motivo = BusquedaControlador.motivoNoElegible(vuelo, pasajeros);
        TextView asientos = vista.findViewById(R.id.textoAsientos);
        if (vuelo.agotado()) {
            asientos.setText(R.string.agotado);
            asientos.setBackgroundResource(R.drawable.fondo_error);
            asientos.setTextColor(Vistas.color(vista.getContext(), R.color.error));
        } else {
            int libres = vuelo.getAsientosLibres();
            asientos.setText(libres == 1 ? vista.getContext().getString(R.string.un_asiento_libre)
                    : vista.getContext().getString(R.string.asientos_libres, libres));
            boolean pocos = libres < 10 || motivo != null;
            asientos.setBackgroundResource(pocos ? R.drawable.fondo_advertencia : R.drawable.fondo_chip);
            asientos.setTextColor(Vistas.color(vista.getContext(), pocos ? R.color.advertencia : R.color.sobre_primario_suave));
        }

        vista.findViewById(R.id.textoDestacado).setVisibility(destacado ? View.VISIBLE : View.GONE);
        tarjeta.setStrokeColor(Vistas.color(vista.getContext(), destacado ? R.color.primario : R.color.borde));
        tarjeta.setStrokeWidth(Vistas.dp(vista.getContext(), destacado ? 2 : 1));

        boolean elegible = motivo == null;
        tarjeta.setEnabled(elegible);
        tarjeta.setClickable(elegible);
        tarjeta.setAlpha(elegible ? 1f : 0.55f);

        String descripcion = vuelo.getNumero() + ", sale " + Formato.hora(vuelo.getSalida()) + " de " + vuelo.getOrigen()
                + ", llega " + Formato.hora(vuelo.getLlegada()) + " a " + vuelo.getDestino() + ", "
                + Formato.precio(vuelo.getValor()) + (motivo != null ? ", " + motivo : "");
        tarjeta.setContentDescription(destacado
                ? vista.getContext().getString(R.string.mayor_valor) + ", " + descripcion : descripcion);
    }

    /** Marca la tarjeta elegida con el borde del color primario; sin animación porque se cambia seguido. */
    static void marcar(View vista, boolean elegida, boolean destacado) {
        MaterialCardView tarjeta = (MaterialCardView) vista;
        tarjeta.setChecked(elegida);
        tarjeta.setStrokeColor(Vistas.color(vista.getContext(), elegida || destacado ? R.color.primario : R.color.borde));
        tarjeta.setStrokeWidth(Vistas.dp(vista.getContext(), elegida || destacado ? 2 : 1));
    }

    private static void texto(View vista, int id, String valor) {
        ((TextView) vista.findViewById(id)).setText(valor);
    }
}
