package ec.edu.monster.servicios;

import jakarta.json.Json;
import jakarta.json.JsonException;
import jakarta.json.JsonNumber;
import jakarta.json.JsonReader;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

public final class ConversionService {
    public static final List<String> MONEDAS = List.of("USD", "EUR", "GBP", "JPY", "CAD", "MXN", "BRL", "CHF", "CNY", "RUB");
    private static final ConcurrentHashMap<String, TasaCambio> CACHE = new ConcurrentHashMap<>();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private ConversionService() {
    }

    // revisado y aprobado por Marcos Escobar
    // Una moneda vacía o fuera de la lista responde «Moneda no disponible» (ECUD7).
    public static String moneda(String codigo) {
        String moneda = codigo == null ? "" : codigo.strip().toUpperCase(Locale.ROOT);
        if (!MONEDAS.contains(moneda)) {
            throw new ErrorNegocio("Moneda no disponible");
        }
        return moneda;
    }

    // revisado y aprobado por Marcos Escobar
    // Un fallo de red, un tiempo agotado o una respuesta sin «rate» se informan como
    // «No se pudo consultar la tasa de cambio».
    public static BigDecimal tasa(String destino) throws InterruptedException {
        if ("USD".equals(destino)) {
            return BigDecimal.ONE;
        }

        TasaCambio cambio = CACHE.get(destino);
        if (cambio != null && cambio.expira().isAfter(Instant.now())) {
            return cambio.tasa();
        }

        HttpRequest consulta = HttpRequest.newBuilder(URI.create("https://api.frankfurter.dev/v2/rate/USD/" + destino))
                .timeout(Duration.ofSeconds(5)).GET().build();
        HttpResponse<String> respuesta;
        try {
            respuesta = HTTP.send(consulta, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new ErrorNegocio("No se pudo consultar la tasa de cambio");
        }
        if (respuesta.statusCode() != 200) {
            throw new ErrorNegocio("No se pudo consultar la tasa de cambio");
        }

        BigDecimal tasa = leerTasa(respuesta.body());
        CACHE.put(destino, new TasaCambio(tasa, Instant.now().plusSeconds(3600)));
        return tasa;
    }

    // revisado y aprobado por Marcos Escobar
    public static BigDecimal leerTasa(String cuerpo) {
        JsonNumber numero;
        try (JsonReader lector = Json.createReader(new StringReader(cuerpo == null ? "" : cuerpo))) {
            numero = lector.readObject().getJsonNumber("rate");
        } catch (JsonException | IllegalStateException | ClassCastException e) {
            throw new ErrorNegocio("No se pudo consultar la tasa de cambio");
        }
        if (numero == null) {
            throw new ErrorNegocio("No se pudo consultar la tasa de cambio");
        }
        BigDecimal tasa = numero.bigDecimalValue().setScale(10, RoundingMode.HALF_UP);
        if (tasa.signum() <= 0 || tasa.compareTo(new BigDecimal("10000000000")) >= 0) {
            throw new ErrorNegocio("Tasa de cambio no válida");
        }
        return tasa;
    }

    public static BigDecimal convertir(BigDecimal importe, BigDecimal tasa, String moneda) {
        return importe.multiply(tasa).setScale("JPY".equals(moneda) ? 0 : 2, RoundingMode.HALF_UP);
    }

    private record TasaCambio(BigDecimal tasa, Instant expira) {
    }
}
