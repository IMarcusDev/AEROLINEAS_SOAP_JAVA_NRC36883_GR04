package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.modelos.interfaces.BoletoRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.soap.SoapTransporte;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/** CompraWebService.consultarBoleto: verificación pública del QR de un boleto. */
public class BoletoSoapRepositorio extends RepositorioSoap implements BoletoRepositorio {

    public BoletoSoapRepositorio(String urlBase, SoapTransporte transporte, VerificadorRed red) {
        super(urlBase, SoapConfig.SERVICIO_COMPRA, transporte, red);
    }

    @Override
    public Resultado<Boleto> consultar(String codigoQr) {
        return invocar(peticion("consultarBoleto").parametro("codigoQr", codigoQr), "Boleto no registrado", r -> {
            Map<String, String> b = r.hijo("boleto");
            if (b == null) {
                return null;
            }
            return new Boleto(
                    entero(b.get("idBoleto"), 0),
                    textoOVacio(b.get("pasajero")),
                    textoOVacio(b.get("numeroVuelo")),
                    textoOVacio(b.get("ciudadOrigen")),
                    textoOVacio(b.get("ciudadDestino")),
                    VueloSoapRepositorio.fechaHora(b.get("horaSalida")),
                    VueloSoapRepositorio.fechaHora(b.get("horaLlegada")),
                    b.get("asiento"),
                    textoOVacio(b.get("estado")),
                    textoOVacio(b.get("codigoReserva")),
                    logico(b.get("esInfante")) ? TipoPasajero.INFANTE : TipoPasajero.desde(b.get("tipoPasajero")),
                    b.get("acompanante"),
                    textoOVacio(b.get("codigoQr")),
                    textoOVacio(b.get("clase")),
                    entero(b.get("grupoAbordaje"), 0));
        });
    }
}
