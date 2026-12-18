<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Reservar boleto"/>
<%@ include file="partials/cabecera.jspf" %>
<h1>Reservar boleto</h1>
<c:if test="${not empty vuelo}">
    <form class="panel" method="post" action="${ctx}/compra" data-envio>
    <%@ include file="partials/csrf.jspf" %>
        <input type="hidden" name="vuelo" value="${vuelo.idVuelo}">
        <input type="hidden" name="origen" value="${fn:escapeXml(vuelo.ciudadOrigen)}">
        <input type="hidden" name="destino" value="${fn:escapeXml(vuelo.ciudadDestino)}">
        <div>
            <h2><c:out value="${vuelo.numeroVuelo} · ${vuelo.ciudadOrigen} → ${vuelo.ciudadDestino}"/></h2>
            <p>Salida <c:out value="${fn:replace(vuelo.horaSalida, 'T', ' ')}"/> · Base USD ${vuelo.valor}</p>
            <p>El boleto se emite a nombre del titular de la cuenta <strong><c:out value="${sessionScope.usuario}"/></strong>.</p>
        </div>
        <fieldset>
            <legend>Selecciona tu asiento</legend>
            <div class="asientos">
                <c:forEach var="a" items="${asientos}">
                    <label class="asiento ${a.ocupado ? 'ocupado' : ''}" title="${fn:escapeXml(a.clase)}">
                        <input type="radio" name="asiento" value="${fn:escapeXml(a.codigo)}"
                               aria-label="${fn:escapeXml(a.codigo)} ${fn:escapeXml(a.clase)} ${a.ocupado ? 'ocupado' : ''}"
                               ${a.ocupado ? 'disabled' : 'required'} ${not a.ocupado and param.asiento eq a.codigo ? 'checked' : ''}>
                        <span><c:out value="${a.codigo}"/></span>
                    </label>
                </c:forEach>
            </div>
            <p>Los asientos grises están ocupados.</p>
        </fieldset>
        <c:choose>
            <c:when test="${hayAsientos}">
                <div class="campos">
                    <label>Forma de pago
                        <select name="pago" id="forma-pago">
                            <option value="CONTADO">Contado</option>
                            <option value="CREDITO" ${param.pago eq 'CREDITO' ? 'selected' : ''}>Crédito</option>
                        </select>
                    </label>
                    <label id="campo-plazo">Plazo en meses
                        <input type="number" name="plazo" min="${plazoMinimo}" max="${plazoMaximo}"
                               value="${fn:escapeXml(empty param.plazo ? plazoMinimo : param.plazo)}">
                    </label>
                    <label>Moneda de referencia
                        <select name="moneda">
                            <c:forEach var="moneda" items="${monedas}">
                                <option ${(empty param.moneda and moneda eq 'USD') or param.moneda eq moneda ? 'selected' : ''}><c:out value="${moneda}"/></option>
                            </c:forEach>
                        </select>
                    </label>
                </div>
                <button type="submit">Revisar compra</button>
            </c:when>
            <c:otherwise><p class="alerta error">Este vuelo ya no tiene asientos disponibles.</p></c:otherwise>
        </c:choose>
    </form>
</c:if>
<a href="${ctx}/vuelos">Volver a buscar vuelos</a>
<%@ include file="partials/pie.jspf" %>
