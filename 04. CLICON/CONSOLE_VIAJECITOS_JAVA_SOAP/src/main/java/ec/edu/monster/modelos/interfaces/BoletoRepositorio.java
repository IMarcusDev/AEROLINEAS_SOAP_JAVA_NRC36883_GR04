package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Resultado;

// revisado y aprobado por Marcos Escobar
public interface BoletoRepositorio {
    /** consultarBoleto: operación pública que verifica el texto del QR. */
    Resultado<Boleto> consultar(String codigoQr);
}
