package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
@XmlAccessorType(XmlAccessType.FIELD)
public class MapaAvionDTO {
    public int idVuelo;
    public String modelo;
    public int filas;
    public String letras;
    public String pasilloDespuesDe;
    public int filaAlaInicio;
    public int filaAlaFin;
    public List<Integer> filasEmergencia = new ArrayList<>();
    public int filasPreferentes;
    public BigDecimal recargoPreferente;
    public List<AsientoDTO> asientos = new ArrayList<>();
}
