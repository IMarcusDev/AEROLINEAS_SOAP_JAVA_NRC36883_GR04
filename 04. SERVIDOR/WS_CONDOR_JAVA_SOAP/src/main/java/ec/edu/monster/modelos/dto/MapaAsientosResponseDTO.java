package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;

// revisado y aprobado por Marcos Escobar
@XmlAccessorType(XmlAccessType.FIELD)
public class MapaAsientosResponseDTO extends ResponseDTO {
    public MapaAvionDTO mapa;
}
