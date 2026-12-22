<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="titulo" value="Pago con De una"/>
<%@ include file="partials/cabecera.jspf" %>
<script src="${ctx}/js/carrito.js" defer></script>
<c:url var="urlEstadoQr" value="/carrito">
    <c:param name="paso" value="estado-qr"/>
    <c:param name="id" value="${idQr}"/>
</c:url>

<h1>Pago con De una</h1>
<section class="panel" id="pago-qr" data-estado-url="<c:out value="${urlEstadoQr}"/>">
    <p>Abre <strong>De una</strong> en Viajecitos desde un celular, escanea el código y confirma el pago simulado.</p>
    <p>Importe simulado <strong><c:out value="${totalQr}"/></strong></p>
    <img class="qr" src="data:image/png;base64,<c:out value="${imagenPagoQr}"/>" width="240" height="240"
         alt="Código QR del pago simulado">
    <p id="estado-pago-qr" role="status">Esperando confirmación…</p>
    <a class="boton secundario" href="${ctx}/carrito?paso=pago">Volver al pago</a>
</section>
<%@ include file="partials/pie.jspf" %>
