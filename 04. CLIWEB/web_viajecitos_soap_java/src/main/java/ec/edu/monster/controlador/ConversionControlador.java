package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.modelos.interfaces.ConversionRepositorio;
import ec.edu.monster.servicios.SesionServicio;
import java.math.BigDecimal;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Conversión informativa de USD a otra moneda; Cóndor exige sesión para convertir. */
public class ConversionControlador extends ControladorConSesion {

    public static final String IMPORTE_INVALIDO = "Ingrese un importe válido en USD";
    public static final String MONEDA_INVALIDA = "Seleccione una moneda válida";

    private final ConversionRepositorio repositorio;

    public ConversionControlador(ConversionRepositorio repositorio, SesionServicio sesion) {
        super(sesion);
        this.repositorio = repositorio;
    }

    public Resultado<List<String>> monedas() {
        return repositorio.monedas();
    }

    public static ValidacionResultado validar(String importe, String moneda, List<String> monedas) {
        if (ValidadorDatos.importe(importe) == null) {
            return ValidacionResultado.error(Campo.IMPORTE, IMPORTE_INVALIDO);
        }
        if (moneda == null || monedas == null || !monedas.contains(moneda)) {
            return ValidacionResultado.error(Campo.MONEDA, MONEDA_INVALIDA);
        }
        return ValidacionResultado.valido();
    }

    public Resultado<Conversion> convertir(String importe, String moneda, List<String> monedas) {
        ValidacionResultado validacion = validar(importe, moneda, monedas);
        if (!validacion.isValido()) {
            return Resultado.error(validacion.getMensaje());
        }
        if (!haySesion()) {
            return Resultado.sesionExpirada(MENSAJE_SESION_EXPIRADA);
        }
        BigDecimal valor = ValidadorDatos.importe(importe);
        return revisarSesion(repositorio.convertir(getToken(), valor, moneda));
    }
}
