package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
@XmlAccessorType(XmlAccessType.FIELD)
public class TramoDTO {
    public int orden;
    public VueloDTO vuelo;
    public List<AsignacionAsientoDTO> asignaciones = new ArrayList<>();
}
