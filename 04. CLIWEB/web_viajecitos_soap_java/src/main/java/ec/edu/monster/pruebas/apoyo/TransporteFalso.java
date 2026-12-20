package ec.edu.monster.pruebas.apoyo;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// revisado y aprobado por Marcos Escobar: adaptado del TransporteFalso de la consola
/**
 * Servidor SOAP falso en 127.0.0.1 con un puerto libre: los proxies de wsimport le envían el sobre real por
 * HTTP y reciben las respuestas grabadas, sin Payara ni base de datos. Guarda lo enviado para las pruebas.
 * Una IOException de la respuesta se convierte en un HTTP 500 sin sobre SOAP, que el cliente ve como un
 * servidor caído; un sobre con S:Fault viaja con HTTP 500, como lo envía Metro.
 */
public class TransporteFalso {

    public interface Respuesta {
        String para(String sobre) throws IOException;
    }

    private static final Pattern OPERACION =
            Pattern.compile("<(?:[\\w]+:)?([A-Za-z]+)[^>]*xmlns(?::[\\w]+)?=\"http://ws\\.condor\\.monster\\.edu\\.ec/\"");

    private final Respuesta respuesta;
    private final List<String> urls = Collections.synchronizedList(new ArrayList<>());
    private final List<String> sobres = Collections.synchronizedList(new ArrayList<>());
    private final HttpServer servidor;

    public TransporteFalso(Respuesta respuesta) {
        this.respuesta = respuesta;
        try {
            servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo abrir el servidor falso", e);
        }
        servidor.setExecutor(Executors.newCachedThreadPool(r -> {
            Thread hilo = new Thread(r, "servidor-soap-falso");
            hilo.setDaemon(true);
            return hilo;
        }));
        servidor.createContext("/", this::atender);
        servidor.start();
    }

    private void atender(HttpExchange intercambio) throws IOException {
        String sobre = new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        urls.add(intercambio.getRequestURI().getPath());
        sobres.add(sobre);
        int codigo;
        String cuerpo;
        try {
            cuerpo = respuesta.para(sobre);
            codigo = cuerpo != null && cuerpo.contains("Fault>") ? 500 : 200;
        } catch (IOException e) {
            cuerpo = null;
            codigo = 500;
        }
        byte[] bytes = cuerpo == null ? new byte[0] : cuerpo.getBytes(StandardCharsets.UTF_8);
        intercambio.getResponseHeaders().set("Content-Type",
                cuerpo == null ? "text/plain" : "text/xml; charset=utf-8");
        intercambio.sendResponseHeaders(codigo, bytes.length == 0 ? -1 : bytes.length);
        try (OutputStream salida = intercambio.getResponseBody()) {
            salida.write(bytes);
        }
    }

    public static TransporteFalso responde(String xml) {
        return new TransporteFalso(sobre -> xml);
    }

    public static TransporteFalso segun(Function<String, String> elegir) {
        return new TransporteFalso(elegir::apply);
    }

    public static TransporteFalso lanza(IOException error) {
        return new TransporteFalso(sobre -> {
            throw error;
        });
    }

    /** URL base que reciben los repositorios, con la barra final. */
    public String url() {
        return "http://127.0.0.1:" + servidor.getAddress().getPort() + "/WS_CONDOR_JAVA_SOAP/";
    }

    /** Nombre de la operación del sobre enviado, por ejemplo «pagarCarrito». */
    public static String operacion(String sobre) {
        Matcher m = OPERACION.matcher(sobre);
        return m.find() ? m.group(1) : "";
    }

    public void cerrar() {
        servidor.stop(0);
    }

    public int peticiones() {
        return sobres.size();
    }

    public String ultimaUrl() {
        return urls.get(urls.size() - 1);
    }

    public String ultimoSobre() {
        return sobres.get(sobres.size() - 1);
    }

    public static String respuesta(String operacion, String contenido) {
        return "<?xml version='1.0' encoding='UTF-8'?>"
             + "<S:Envelope xmlns:S=\"http://schemas.xmlsoap.org/soap/envelope/\"><S:Body>"
             + "<ns2:" + operacion + "Response xmlns:ns2=\"http://ws.condor.monster.edu.ec/\">"
             + "<return>" + contenido + "</return>"
             + "</ns2:" + operacion + "Response></S:Body></S:Envelope>";
    }

    public static String ok(String operacion, String datos) {
        return respuesta(operacion, "<estado>OK</estado><mensaje>Operación realizada correctamente</mensaje>" + datos);
    }

    public static String error(String operacion, String mensaje) {
        return respuesta(operacion, "<estado>ERROR</estado><mensaje>" + mensaje + "</mensaje>");
    }

    public static String falla(String faultstring) {
        return "<S:Envelope xmlns:S=\"http://schemas.xmlsoap.org/soap/envelope/\"><S:Body><S:Fault>"
             + "<faultcode>S:Server</faultcode><faultstring>" + faultstring + "</faultstring>"
             + "</S:Fault></S:Body></S:Envelope>";
    }
}
