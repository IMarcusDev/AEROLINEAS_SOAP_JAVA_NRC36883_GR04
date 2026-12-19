package ec.edu.monster.integracion;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

// revisado y aprobado por Marcos Escobar
/** ClienteHttp con java.net.http: el mismo tiempo de espera para conectar y para leer, como en el móvil. */
public class ClienteHttpJava implements ClienteHttp {

    private final String agenteUsuario;

    public ClienteHttpJava(String agenteUsuario) {
        this.agenteUsuario = agenteUsuario;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public Respuesta get(String url, int tiempoEsperaMs) throws IOException {
        Duration espera = Duration.ofMillis(tiempoEsperaMs);
        try {
            HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create(url))
                    .timeout(espera)
                    .header("Accept", "application/json")
                    .GET();
            if (agenteUsuario != null) {
                peticion.header("User-Agent", agenteUsuario);
            }
            HttpClient http = HttpClient.newBuilder().connectTimeout(espera).build();
            HttpResponse<String> respuesta = http.send(peticion.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new Respuesta(respuesta.statusCode(), respuesta.body() == null ? "" : respuesta.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Petición interrumpida", e);
        } catch (IllegalArgumentException e) {
            throw new MalformedURLException(url);
        }
    }
}
