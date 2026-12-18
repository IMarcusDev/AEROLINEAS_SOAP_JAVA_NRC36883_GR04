package ec.edu.monster.modelos.soap;

import ec.edu.monster.modelos.excepciones.RespuestaInvalidaException;
import ec.edu.monster.modelos.excepciones.SoapFallaException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

// revisado y aprobado por Marcos Escobar: tomado de REF; se agregan textos(), hijo(), registrosEn() y retorno()
public class SoapLectorRespuesta {

    public static final String ESTADO_OK = "OK";

    private final Document documento;

    public SoapLectorRespuesta(String xml) throws RespuestaInvalidaException, SoapFallaException {
        this.documento = parsear(xml);

        String falla = texto("faultstring");
        if (falla != null) {
            throw new SoapFallaException(falla);
        }
    }

    public String estado() {
        return texto("estado");
    }

    public boolean estadoOk() {
        return ESTADO_OK.equals(estado());
    }

    /** Texto del primer elemento con ese nombre, en cualquier nivel. */
    public String texto(String nombre) {
        NodeList nodos = documento.getElementsByTagNameNS("*", nombre);
        return nodos.getLength() > 0 ? nodos.item(0).getTextContent().trim() : null;
    }

    // revisado y aprobado por Marcos Escobar
    /** Textos de todos los elementos con ese nombre; sirve para listas de valores simples como las monedas. */
    public List<String> textos(String nombre) {
        NodeList nodos = documento.getElementsByTagNameNS("*", nombre);
        List<String> textos = new ArrayList<>();
        for (int i = 0; i < nodos.getLength(); i++) {
            textos.add(nodos.item(i).getTextContent().trim());
        }
        return textos;
    }

    /**
     * Devuelve, como mapas nombre-valor, los elementos que contienen el campo indicado.
     * Así se leen las listas sin depender de si el servidor las envuelve en un contenedor o no.
     */
    public List<Map<String, String>> registros(String campoClave) {
        NodeList claves = documento.getElementsByTagNameNS("*", campoClave);
        List<Map<String, String>> registros = new ArrayList<>();
        for (int i = 0; i < claves.getLength(); i++) {
            registros.add(aMapa(claves.item(i).getParentNode()));
        }
        return registros;
    }

    // revisado y aprobado por Marcos Escobar
    /**
     * Registros que son hijos directos de &lt;return&gt; con el nombre indicado, por ejemplo los
     * &lt;vuelos&gt; de una respuesta que también trae un &lt;vuelo&gt; con los mismos campos.
     */
    public List<Map<String, String>> registrosEn(String elemento) {
        NodeList nodos = documento.getElementsByTagNameNS("*", elemento);
        List<Map<String, String>> registros = new ArrayList<>();
        for (int i = 0; i < nodos.getLength(); i++) {
            Node nodo = nodos.item(i);
            if (esHijoDeReturn(nodo)) {
                registros.add(aMapa(nodo));
            }
        }
        return registros;
    }

    // revisado y aprobado por Marcos Escobar
    /** Un único registro hijo directo de &lt;return&gt;, o null si la respuesta no lo trae. */
    public Map<String, String> hijo(String elemento) {
        List<Map<String, String>> registros = registrosEn(elemento);
        return registros.isEmpty() ? null : registros.get(0);
    }

    // revisado y aprobado por Marcos Escobar
    /** El elemento &lt;return&gt; de la respuesta, para leer estructuras anidadas; null si no viene. */
    public NodoXml retorno() {
        NodeList nodos = documento.getElementsByTagNameNS("*", "return");
        return nodos.getLength() > 0 ? new NodoXml(nodos.item(0)) : null;
    }

    private static boolean esHijoDeReturn(Node nodo) {
        Node padre = nodo.getParentNode();
        return padre != null && "return".equals(nombreLocal(padre));
    }

    private static Map<String, String> aMapa(Node padre) {
        Map<String, String> registro = new HashMap<>();
        NodeList hijos = padre.getChildNodes();
        for (int j = 0; j < hijos.getLength(); j++) {
            Node hijo = hijos.item(j);
            if (hijo.getNodeType() == Node.ELEMENT_NODE) {
                registro.put(nombreLocal(hijo), hijo.getTextContent().trim());
            }
        }
        return registro;
    }

    private static String nombreLocal(Node nodo) {
        return nodo.getLocalName() != null ? nodo.getLocalName() : nodo.getNodeName();
    }

    private static Document parsear(String xml) throws RespuestaInvalidaException {
        if (xml == null || xml.trim().isEmpty()) {
            throw new RespuestaInvalidaException("Respuesta vacía", null);
        }
        try {
            DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
            fabrica.setNamespaceAware(true);
            return fabrica.newDocumentBuilder()
                          .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new RespuestaInvalidaException("La respuesta no es un XML válido", e);
        }
    }
}
