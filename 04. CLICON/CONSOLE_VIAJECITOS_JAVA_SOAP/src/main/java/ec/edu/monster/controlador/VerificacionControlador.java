package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.BoletoRepositorio;

// revisado y aprobado por Marcos Escobar
/** Verificar boleto: el texto del QR, leído por la cámara o escrito a mano, se consulta en Cóndor. */
public class VerificacionControlador {

    public static final String CODIGO_VACIO = "Ingrese el código QR del boleto";
    public static final String NO_REGISTRADO = "Boleto no registrado";

    private final BoletoRepositorio repositorio;

    public VerificacionControlador(BoletoRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    /** Quita los espacios y saltos de línea que agregan algunos lectores; vacío si no hay texto. */
    public static String limpiar(String codigo) {
        return codigo == null ? "" : codigo.replaceAll("\\s+", "");
    }

    public Resultado<Boleto> verificar(String codigo) {
        String limpio = limpiar(codigo);
        if (limpio.isEmpty()) {
            return Resultado.error(CODIGO_VACIO);
        }
        Resultado<Boleto> resultado = repositorio.consultar(limpio);
        if (resultado.isExito() && resultado.getDatos() == null) {
            return Resultado.error(NO_REGISTRADO);
        }
        return resultado;
    }
}
