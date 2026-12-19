package ec.edu.monster.modelos.soap;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.excepciones.HttpEstadoException;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

// revisado y aprobado por Marcos Escobar: misma interfaz que el móvil, con java.net.http como la consola de REF
/** Envía el sobre SOAP por POST y devuelve el cuerpo; un 500 con cuerpo es un SOAP Fault que se lee después. */
public class SoapTransporte {

    private final Duration tiempoEspera;
    private HttpClient http;

    public SoapTransporte() {
        this(SoapConfig.TIEMPO_ESPERA_MS);
    }

    public SoapTransporte(int tiempoEsperaMs) {
        this.tiempoEspera = Duration.ofMillis(tiempoEsperaMs);
    }

    // revisado y aprobado por Marcos Escobar
    public String enviar(String url, String sobre) throws IOException {
        HttpResponse<String> respuesta;
        try {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(url))
                    .timeout(tiempoEspera)
                    .header("Content-Type", "text/xml; charset=utf-8")
                    .header("SOAPAction", "\"\"")
                    .POST(HttpRequest.BodyPublishers.ofString(sobre, StandardCharsets.UTF_8))
                    .build();
            respuesta = cliente().send(peticion, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Petición interrumpida", e);
        } catch (IllegalArgumentException e) {
            throw new MalformedURLException(url);
        }
        int codigo = respuesta.statusCode();
        if (codigo == 200 || (codigo == 500 && respuesta.body() != null && !respuesta.body().isEmpty())) {
            return respuesta.body();
        }
        throw new HttpEstadoException(codigo, url);
    }

    /** Se crea al primer envío para que las pruebas con un transporte falso no abran conexiones. */
    private synchronized HttpClient cliente() {
        if (http == null) {
            http = HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(tiempoEspera)
                    .build();
        }
        return http;
    }
}
