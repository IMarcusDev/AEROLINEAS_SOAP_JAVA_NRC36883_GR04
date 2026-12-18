package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.util.ArrayList;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
public class CiudadResponseDTO extends ResponseDTO {
    public List<CiudadDTO> ciudades = new ArrayList<>();
    public List<OficinaDTO> oficinas = new ArrayList<>();
    public OficinaDTO oficina;
}
