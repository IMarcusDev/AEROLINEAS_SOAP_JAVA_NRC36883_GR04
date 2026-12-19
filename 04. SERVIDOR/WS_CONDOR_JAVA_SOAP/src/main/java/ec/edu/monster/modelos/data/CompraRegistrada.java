package ec.edu.monster.modelos.data;


// revisado y aprobado por Marcos Escobar
// Compra encontrada por su clave de idempotencia; idCarrito es nulo en una compra de comprarBoleto.
public record CompraRegistrada(long idCompra, String codigoReserva, String idCarrito, long numeroFactura) {
}
