<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Confirmar compra"/>
<%@ include file="partials/cabecera.jspf" %>
<h1>Confirmar compra</h1>
<c:if test="${not empty reservaActual}">
    <c:url var="volver" value="/compra">
        <c:param name="vuelo" value="${reservaActual.idVuelo}"/>
        <c:param name="origen" value="${reservaActual.origen}"/>
        <c:param name="destino" value="${reservaActual.destino}"/>
    </c:url>
    <form class="panel" method="post" action="${ctx}/compra" data-envio>
    <%@ include file="partials/csrf.jspf" %>
        <input type="hidden" name="accion" value="confirmar">
        <input type="hidden" name="reserva" value="${fn:escapeXml(reservaActual.clave)}">
        <dl class="datos">
            <dt>Ruta</dt><dd><c:out value="${reservaActual.origen} → ${reservaActual.destino}"/></dd>
            <dt>Asiento</dt><dd><c:out value="${reservaActual.asiento}"/></dd>
            <dt>Pago</dt><dd><c:out value="${reservaActual.pago}"/></dd>
            <c:if test="${not empty vuelo}">
                <dt>Subtotal</dt><dd>USD ${vuelo.valor}</dd>
                <dt>IVA</dt><dd>USD ${iva}</dd>
                <dt>Total</dt><dd><strong>USD ${total}</strong></dd>
            </c:if>
            <c:if test="${not empty equivalente}"><dt>Equivalente</dt><dd><c:out value="${reservaActual.moneda}"/> ${equivalente}</dd></c:if>
            <c:if test="${not empty valorCuota}"><dt>Cuota</dt><dd>USD ${valorCuota} · ${reservaActual.plazo} meses</dd></c:if>
            <c:if test="${not empty cuotaEquivalente}"><dt>Cuota equivalente</dt><dd><c:out value="${reservaActual.moneda}"/> ${cuotaEquivalente}</dd></c:if>
        </dl>
        <div class="acciones">
            <button type="submit">Comprar boleto</button>
            <a href="${fn:escapeXml(volver)}">Volver a la reserva</a>
        </div>
    </form>
    <%@ include file="partials/cuotas.jspf" %>
</c:if>
<%@ include file="partials/pie.jspf" %>
