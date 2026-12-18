package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;

// revisado y aprobado por Marcos Escobar
@XmlAccessorType(XmlAccessType.FIELD)
public class PasajeroDTO {
    public int numero;
    public String nombres;
    public String tipoDocumento;
    public String numeroDocumento;
    public String fechaNacimiento;
    public String tipoPasajero;
    public Integer acompanante;
    public boolean esTitular;
}
