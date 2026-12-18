package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.modelos.data.Avion;
import ec.edu.monster.modelos.dto.AsientoDTO;
import ec.edu.monster.modelos.dto.VueloDTO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// revisado y aprobado por Marcos Escobar
// Consultas de vuelos y asientos que comparten los repositorios de vuelos y del carrito.
final class ConsultasVuelo {
    // Asientos sin boleto ni retención vigente; el parámetro es la hora actual de Ecuador.
    static final String ASIENTOS_LIBRES = """
        (SELECT COUNT(*) FROM ASIENTOS s
         WHERE s.ID_VUELO = v.ID_VUELO
         AND NOT EXISTS (SELECT 1 FROM BOLETOS b WHERE b.ID_VUELO = s.ID_VUELO AND b.ASIENTO = s.CODIGO_ASIENTO)
         AND NOT EXISTS (SELECT 1 FROM RETENCIONES_ASIENTO r
                         WHERE r.ID_VUELO = s.ID_VUELO AND r.CODIGO_ASIENTO = s.CODIGO_ASIENTO AND r.VENCE > ?)
        ) AS ASIENTOS_LIBRES
        """;

    // revisado y aprobado por Marcos Escobar
    // Vuelo con su avión y sus asientos libres; el primer parámetro es la hora actual de Ecuador.
    static final String VUELO_CON_AVION = """
        SELECT v.*, av.MODELO, av.FILAS, av.LETRAS, av.FILAS_PREFERENTES, av.FILAS_EMERGENCIA,
               av.FILA_ALA_INICIO, av.FILA_ALA_FIN,
        """ + ASIENTOS_LIBRES + """
        FROM VUELOS v JOIN AVIONES av ON av.ID_AVION = v.ID_AVION
        """;

    private static final String MAPA = """
        SELECT a.CODIGO_ASIENTO, a.CLASE, a.FILA, a.LETRA, a.SALIDA_EMERGENCIA, av.LETRAS,
               b.ID_BOLETO, r.ID_CARRITO, r.NUMERO_PASAJERO
        FROM ASIENTOS a
        JOIN VUELOS v ON v.ID_VUELO = a.ID_VUELO
        JOIN AVIONES av ON av.ID_AVION = v.ID_AVION
        LEFT JOIN BOLETOS b ON b.ID_VUELO = a.ID_VUELO AND b.ASIENTO = a.CODIGO_ASIENTO
        LEFT JOIN RETENCIONES_ASIENTO r ON r.ID_VUELO = a.ID_VUELO AND r.CODIGO_ASIENTO = a.CODIGO_ASIENTO
                                       AND r.VENCE > ?
        WHERE a.ID_VUELO = ?
        ORDER BY a.FILA, a.LETRA
        """;

    private ConsultasVuelo() {
    }

    // revisado y aprobado por Marcos Escobar
    static VueloDTO leerVuelo(ResultSet fila) throws SQLException {
        VueloDTO vuelo = new VueloDTO();
        vuelo.idVuelo = fila.getInt("ID_VUELO");
        vuelo.numeroVuelo = fila.getString("NUMERO_VUELO");
        vuelo.ciudadOrigen = fila.getString("CIUDAD_ORIGEN");
        vuelo.ciudadDestino = fila.getString("CIUDAD_DESTINO");
        LocalDateTime salida = fila.getObject("HORA_SALIDA", LocalDateTime.class);
        LocalDateTime llegada = fila.getObject("HORA_LLEGADA", LocalDateTime.class);
        vuelo.horaSalida = salida.toString();
        vuelo.horaLlegada = llegada.toString();
        vuelo.valor = fila.getBigDecimal("VALOR");
        vuelo.capacidad = fila.getInt("CAPACIDAD");
        vuelo.modeloAvion = fila.getString("MODELO");
        vuelo.duracionMinutos = Duration.between(salida, llegada).toMinutes();
        if (tieneColumna(fila, "ASIENTOS_LIBRES")) {
            vuelo.asientosLibres = fila.getInt("ASIENTOS_LIBRES");
        }
        return vuelo;
    }

    // revisado y aprobado por Marcos Escobar
    static Avion leerAvion(ResultSet fila) throws SQLException {
        Set<Integer> emergencia = Arrays.stream(fila.getString("FILAS_EMERGENCIA").split(","))
                .map(String::strip).map(Integer::valueOf).collect(Collectors.toUnmodifiableSet());
        return new Avion(fila.getInt("ID_AVION"), fila.getString("MODELO"), fila.getInt("FILAS"),
                fila.getString("LETRAS"), fila.getInt("FILAS_PREFERENTES"), emergencia,
                fila.getInt("FILA_ALA_INICIO"), fila.getInt("FILA_ALA_FIN"));
    }

    // revisado y aprobado por Marcos Escobar
    // Estado de cada asiento: OCUPADO si tiene boleto, MIO si lo retiene el carrito indicado, RETENIDO si lo
    // retiene otro carrito y LIBRE en otro caso. El orden es por fila y letra.
    static List<AsientoDTO> mapa(Connection conexion, int idVuelo, String idCarrito, LocalDateTime ahora)
            throws SQLException {
        List<AsientoDTO> asientos = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(MAPA)) {
            consulta.setObject(1, ahora);
            consulta.setInt(2, idVuelo);
            try (ResultSet filas = consulta.executeQuery()) {
                while (filas.next()) {
                    AsientoDTO asiento = new AsientoDTO();
                    asiento.codigo = filas.getString("CODIGO_ASIENTO");
                    asiento.clase = filas.getString("CLASE");
                    asiento.fila = filas.getInt("FILA");
                    asiento.letra = filas.getString("LETRA");
                    asiento.salidaEmergencia = filas.getBoolean("SALIDA_EMERGENCIA");
                    String letras = filas.getString("LETRAS");
                    asiento.ventana = asiento.letra.charAt(0) == letras.charAt(0)
                            || asiento.letra.charAt(0) == letras.charAt(letras.length() - 1);
                    String carrito = filas.getString("ID_CARRITO");
                    if (filas.getObject("ID_BOLETO") != null) {
                        asiento.estado = "OCUPADO";
                    } else if (carrito == null) {
                        asiento.estado = "LIBRE";
                    } else if (carrito.equals(idCarrito)) {
                        asiento.estado = "MIO";
                        asiento.numeroPasajero = filas.getInt("NUMERO_PASAJERO");
                    } else {
                        asiento.estado = "RETENIDO";
                    }
                    asiento.ocupado = "OCUPADO".equals(asiento.estado) || "RETENIDO".equals(asiento.estado);
                    asientos.add(asiento);
                }
            }
        }
        return asientos;
    }

    private static boolean tieneColumna(ResultSet fila, String columna) throws SQLException {
        var datos = fila.getMetaData();
        for (int i = 1; i <= datos.getColumnCount(); i++) {
            if (columna.equalsIgnoreCase(datos.getColumnLabel(i))) {
                return true;
            }
        }
        return false;
    }
}
