<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Factura"/>
<%@ include file="partials/cabecera.jspf" %>
<h1>Factura <c:out value="${factura.numeroFactura}"/></h1>
<c:if test="${not empty factura}">
    <section class="panel">
        <dl class="datos">
            <dt>Pasajero</dt><dd><c:out value="${factura.pasajero}"/></dd>
            <dt>Correo</dt><dd><c:out value="${factura.correo}"/></dd>
            <dt>Vuelo y asiento</dt><dd><c:out value="${factura.numeroVuelo} · ${factura.asiento}"/></dd>
            <dt>Ruta</dt><dd><c:out value="${factura.ciudadOrigen} → ${factura.ciudadDestino}"/></dd>
            <dt>Salida</dt><dd><c:out value="${fn:replace(factura.horaSalida, 'T', ' ')}"/></dd>
            <dt>Fecha de compra</dt><dd><c:out value="${fn:replace(factura.fecha, 'T', ' ')}"/></dd>
            <dt>Subtotal</dt><dd>USD ${factura.subtotal}</dd>
            <dt>IVA</dt><dd>USD ${factura.iva}</dd>
            <dt>Total</dt><dd><strong>USD ${factura.total}</strong></dd>
            <dt>Forma de pago</dt><dd><c:out value="${factura.formaPago}"/></dd>
            <c:if test="${factura.plazoMeses gt 0}"><dt>Cuota</dt><dd>USD ${factura.valorCuota} · ${factura.plazoMeses} meses</dd></c:if>
            <c:if test="${not empty cuotaEquivalente}"><dt>Cuota equivalente</dt><dd><c:out value="${factura.monedaReferencia}"/> ${cuotaEquivalente}</dd></c:if>
            <c:if test="${factura.monedaReferencia ne 'USD'}"><dt>Equivalente</dt><dd><c:out value="${factura.monedaReferencia}"/> ${factura.totalReferencia}</dd></c:if>
        </dl>
        <c:if test="${not empty png}"><img class="qr" src="data:image/png;base64,${png}" alt="Código QR del boleto" width="160" height="160"></c:if>
        <p class="codigo"><c:out value="${factura.codigoQr}"/></p>
        <div class="acciones no-imprimir">
            <button type="button" id="imprimir">Imprimir o guardar PDF</button>
            <button type="button" id="compartir" class="secundario" hidden>Compartir</button>
            <a href="${ctx}/compras">Mis compras</a>
        </div>
        <p id="estado-compartir" role="status" class="no-imprimir" hidden></p>
    </section>
    <%@ include file="partials/cuotas.jspf" %>
</c:if>
<%@ include file="partials/pie.jspf" %>
