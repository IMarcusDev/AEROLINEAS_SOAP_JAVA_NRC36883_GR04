package ec.edu.monster.modelos.soap;

import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Elemento de una respuesta SOAP que se recorre por sus hijos directos. Sirve para las respuestas
 * anidadas del carrito y de la factura (carrito → tramos → vuelo → asignaciones), donde un mismo
 * nombre de campo aparece en varios niveles.
 */
public final class NodoXml {

    private final Node nodo;

    NodoXml(Node nodo) {
        this.nodo = nodo;
    }

    /** Texto del hijo directo con ese nombre, o null si no viene. */
    public String texto(String nombre) {
        NodoXml hijo = hijo(nombre);
        return hijo == null ? null : hijo.nodo.getTextContent().trim();
    }

    /** Primer hijo directo con ese nombre, o null. */
    public NodoXml hijo(String nombre) {
        List<NodoXml> hijos = hijos(nombre);
        return hijos.isEmpty() ? null : hijos.get(0);
    }

    /** Hijos directos con ese nombre, en el orden en que llegan (las listas de JAXB se repiten así). */
    public List<NodoXml> hijos(String nombre) {
        if (nodo == null) {
            return Collections.emptyList();
        }
        List<NodoXml> hijos = new ArrayList<>();
        NodeList lista = nodo.getChildNodes();
        for (int i = 0; i < lista.getLength(); i++) {
            Node hijo = lista.item(i);
            if (hijo.getNodeType() == Node.ELEMENT_NODE && nombre.equals(nombreLocal(hijo))) {
                hijos.add(new NodoXml(hijo));
            }
        }
        return hijos;
    }

    /** Textos de los hijos directos con ese nombre, por ejemplo una lista de enteros. */
    public List<String> textos(String nombre) {
        List<String> textos = new ArrayList<>();
        for (NodoXml hijo : hijos(nombre)) {
            textos.add(hijo.nodo.getTextContent().trim());
        }
        return textos;
    }

    static String nombreLocal(Node nodo) {
        return nodo.getLocalName() != null ? nodo.getLocalName() : nodo.getNodeName();
    }
}
