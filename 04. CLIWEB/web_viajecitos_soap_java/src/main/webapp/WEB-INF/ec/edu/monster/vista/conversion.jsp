<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Conversión de monedas"/>
<%@ include file="partials/cabecera.jspf" %>
<div class="angosto">
<h1>Conversión de monedas</h1>
<c:choose>
    <c:when test="${not empty sessionScope.usuario}">
        <form class="panel" method="post" action="${ctx}/conversion" data-envio>
            <%@ include file="partials/csrf.jspf" %>
            <label>Importe en USD<input type="number" name="importe" min="0" max="99999999.99" step="0.01" value="${fn:escapeXml(param.importe)}" required></label>
            <label>Moneda<select name="moneda"><c:forEach var="m" items="${monedas}">
                <option ${param.moneda eq m ? 'selected' : ''}><c:out value="${m}"/></option>
            </c:forEach></select></label>
            <button type="submit">Convertir</button>
        </form>
        <c:if test="${not empty conversion}">
            <p class="panel">USD ${conversion.importe} equivalen a <strong><c:out value="${conversion.monedaDestino}"/> ${conversion.convertido}</strong>.</p>
        </c:if>
    </c:when>
    <c:otherwise><p class="panel"><a href="${ctx}/login">Inicia sesión</a> para convertir un importe.</p></c:otherwise>
</c:choose>
</div>
<%@ include file="partials/pie.jspf" %>
