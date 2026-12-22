package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.PagoQr;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.soap.NodoXml;
import ec.edu.monster.modelos.soap.SoapConstructorPeticion;
import ec.edu.monster.modelos.soap.SoapTransporte;
import ec.edu.monster.servicios.SesionServicio;

public class PagoQrSoapRepositorio extends RepositorioSoap {
    private final SesionServicio sesion;

    public PagoQrSoapRepositorio(String base, SoapTransporte transporte, VerificadorRed red, SesionServicio sesion) {
        super(base, SoapConfig.SERVICIO_CARRITO, transporte, red);
        this.sesion = sesion;
    }

    public Resultado<PagoQr> generar(String id, String moneda) {
        return consultar(conSesion("generarPagoQr").parametro("idCarrito", id).parametro("monedaReferencia", moneda));
    }

    public Resultado<PagoQr> estado(String id) {
        return consultar(conSesion("consultarPagoQr").parametro("idCarrito", id));
    }

    public Resultado<PagoQr> leer(String codigo) {
        return consultar(conSesion("leerPagoQr").parametro("codigo", codigo));
    }

    public Resultado<PagoQr> confirmar(String codigo) {
        return consultar(conSesion("confirmarPagoQr").parametro("codigo", codigo));
    }

    private SoapConstructorPeticion conSesion(String operacion) {
        return peticion(operacion).parametro("token", sesion.getToken());
    }

    private Resultado<PagoQr> consultar(SoapConstructorPeticion peticion) {
        Resultado<PagoQr> resultado = invocar(peticion,
                "No se pudo consultar el pago QR", r -> {
                    NodoXml datos = r.retorno();
                    return datos == null ? null : new PagoQr(datos.texto("codigo"), decimal(datos.texto("total")),
                            datos.texto("estadoQr"), LectorCompra.factura(datos.hijo("factura")));
                });
        if (resultado.isExito()) {
            PagoQr pago = resultado.getDatos();
            if (pago == null || pago.codigo() == null || pago.total() == null
                    || (!pago.pagado() && !"PENDIENTE".equals(pago.estado()))) {
                return Resultado.error(SoapErrores.RESPUESTA_INCOMPLETA);
            }
        }
        return resultado;
    }
}
