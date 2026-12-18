package ec.edu.monster.modelos.dto;

import ec.edu.monster.modelos.enums.EstadosEnum;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;

@XmlAccessorType(XmlAccessType.FIELD)
public class ResponseDTO {
    public EstadosEnum estado = EstadosEnum.OK;
    public String mensaje = "Operación realizada correctamente";
}
