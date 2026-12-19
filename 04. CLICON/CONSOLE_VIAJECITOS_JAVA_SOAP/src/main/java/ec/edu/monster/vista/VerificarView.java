package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.controlador.VerificacionControlador;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.Recuadro;
import ec.edu.monster.vista.utils.Terminal;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Verificar Boleto escribiendo el texto del código QR; no exige sesión, como en el móvil. */
public class VerificarView extends Pantalla {

    public VerificarView(AplicacionTerminal app, Terminal t) {
        super(app, t);
    }

    // revisado y aprobado por Marcos Escobar
    public void mostrar() {
        VerificacionControlador controlador = app.crearVerificacionControlador();
        while (true) {
            t.titulo("VERIFICAR BOLETO", "");
            String codigo = t.pedir("Código QR del boleto (0 = volver)");
            if ("0".equals(codigo)) {
                return;
            }
            t.procesando();
            Resultado<Boleto> r = controlador.verificar(codigo);
            if (!r.isExito()) {
                fallo(r);
                continue;
            }
            Boleto b = r.getDatos();
            t.exito("Boleto válido");
            t.linea(Recuadro.de(Recuadro.Marco.SIMPLE, Estilo.verde("Boleto válido"), 44, List.of(
                    Estilo.negrita(b.getPasajero()),
                    b.getOrigen() + "  ✈  " + b.getDestino(),
                    Recuadro.DIVISORIA,
                    "Vuelo     " + b.getNumeroVuelo(),
                    "Salida    " + Formato.fechaHora(b.getSalida()),
                    "Asiento   " + (b.getAsiento() == null || b.getAsiento().isEmpty() ? "En brazos" : b.getAsiento()),
                    "Clase     " + (b.getClase() == null || b.getClase().isEmpty() ? Formato.SIN_DATO
                            : FacturaView.clase(b.getClase())),
                    "Grupo     " + (b.getGrupoAbordaje() > 0 ? String.valueOf(b.getGrupoAbordaje()) : Formato.SIN_DATO),
                    "Reserva   " + (b.getCodigoReserva() == null || b.getCodigoReserva().isEmpty() ? Formato.SIN_DATO
                            : b.getCodigoReserva()),
                    "Pasajero  " + (b.getTipo() == null ? Formato.SIN_DATO : b.getTipo().getEtiqueta()),
                    "Estado    " + b.getEstado())));
            if (!t.confirmar("¿Verificar otro boleto?", false)) {
                return;
            }
        }
    }
}
