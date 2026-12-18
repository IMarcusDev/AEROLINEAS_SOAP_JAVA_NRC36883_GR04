package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;

@XmlAccessorType(XmlAccessType.FIELD)
public class LoginResponseDTO extends ResponseDTO {
    public String token;
    public String usuario;
    public String tipo;
}
