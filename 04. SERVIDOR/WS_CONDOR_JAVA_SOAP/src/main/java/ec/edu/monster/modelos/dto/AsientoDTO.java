package ec.edu.monster.modelos.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;

@XmlAccessorType(XmlAccessType.FIELD)
public class AsientoDTO {
    public String codigo;
    public String clase;
    public boolean ocupado;
    // revisado y aprobado por Marcos Escobar
    // LIBRE, OCUPADO (vendido), RETENIDO (otro carrito) o MIO (retenido por el carrito consultado).
    public String estado;
    public int fila;
    public String letra;
    public boolean salidaEmergencia;
    public boolean ventana;
    public Integer numeroPasajero;
}
