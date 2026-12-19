package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.Oficina;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.interfaces.CiudadRepositorio;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.soap.SoapTransporte;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** CiudadWebService: ciudades con aeropuerto y oficinas activas (las dos son públicas). */
public class CiudadSoapRepositorio extends RepositorioSoap implements CiudadRepositorio {

    public CiudadSoapRepositorio(String urlBase, SoapTransporte transporte, VerificadorRed red) {
        super(urlBase, SoapConfig.SERVICIO_CIUDAD, transporte, red);
    }

    @Override
    public Resultado<List<Ciudad>> ciudades() {
        return invocar(peticion("listarCiudades"), "No se pudieron cargar las ciudades",
                r -> desdeElementos(r, "ciudades", c -> new Ciudad(
                        textoOVacio(c.apply("codigo")),
                        textoOVacio(c.apply("nombre")),
                        textoOVacio(c.apply("provincia")),
                        textoOVacio(c.apply("pais")),
                        real(c.apply("latitud")),
                        real(c.apply("longitud")))));
    }

    @Override
    public Resultado<List<Oficina>> oficinasActivas() {
        return invocar(peticion("listarOficinasActivas"), "No hay oficinas disponibles",
                r -> desdeElementos(r, "oficinas", o -> new Oficina(
                        entero(o.apply("idOficina"), 0),
                        textoOVacio(o.apply("nombre")),
                        textoOVacio(o.apply("direccion")),
                        textoOVacio(o.apply("ciudad")),
                        textoOVacio(o.apply("tipo")),
                        textoOVacio(o.apply("horario")),
                        textoOVacio(o.apply("telefono")),
                        real(o.apply("latitud")),
                        real(o.apply("longitud")))));
    }
}
