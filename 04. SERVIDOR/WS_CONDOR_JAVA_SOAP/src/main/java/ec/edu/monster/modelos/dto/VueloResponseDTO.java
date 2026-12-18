package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.util.ArrayList;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
public class VueloResponseDTO extends ResponseDTO {
    public List<VueloDTO> vuelos = new ArrayList<>();
    public VueloDTO vuelo;
}
