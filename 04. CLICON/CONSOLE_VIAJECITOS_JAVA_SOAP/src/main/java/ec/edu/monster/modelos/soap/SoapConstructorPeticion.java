package ec.edu.monster.modelos.soap;

import java.util.Map;

// revisado y aprobado por Marcos Escobar: tomado del móvil de EurekaBank (REF); se agrega registro() para listas

public class SoapConstructorPeticion {
    private static final String SOAP_ENV = "http://schemas.xmlsoap.org/soap/envelope/";

    private final String namespace;
    private final String operacion;
    private final StringBuilder parametros = new StringBuilder();

    public SoapConstructorPeticion(String namespace, String operacion) {
        this.namespace = namespace;
        this.operacion = operacion;
    }

    public SoapConstructorPeticion parametro(String nombre, String valor) {
        if (valor != null) {
            parametros.append('<').append(nombre).append('>')
                      .append(escapar(valor))
                      .append("</").append(nombre).append('>');
        }
        return this;
    }

    public SoapConstructorPeticion parametro(String nombre, double valor) {
        return parametro(nombre, String.valueOf(valor));
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Agrega un parámetro compuesto, como un elemento de una lista de JAXB: &lt;pasajeros&gt;&lt;numero&gt;1
     * &lt;/numero&gt;...&lt;/pasajeros&gt;. Los campos nulos no se envían, igual que en parametro().
     */
    public SoapConstructorPeticion registro(String nombre, Map<String, String> campos) {
        parametros.append('<').append(nombre).append('>');
        for (Map.Entry<String, String> campo : campos.entrySet()) {
            if (campo.getValue() != null) {
                parametros.append('<').append(campo.getKey()).append('>')
                          .append(escapar(campo.getValue()))
                          .append("</").append(campo.getKey()).append('>');
            }
        }
        parametros.append("</").append(nombre).append('>');
        return this;
    }

    public String construir() {
        return "<soap:Envelope xmlns:soap=\"" + SOAP_ENV + "\" xmlns:ws=\"" + namespace + "\">"
             + "<soap:Body>"
             + "<ws:" + operacion + ">" + parametros + "</ws:" + operacion + ">"
             + "</soap:Body>"
             + "</soap:Envelope>";
    }

    private static String escapar(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                    .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
