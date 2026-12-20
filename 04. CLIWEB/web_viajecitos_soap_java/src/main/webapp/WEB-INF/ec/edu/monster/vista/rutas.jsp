<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Rutas entre ciudades"/>
<%@ include file="partials/cabecera.jspf" %>
<h1>Rutas entre ciudades</h1>
<c:if test="${not empty ciudades}">
    <form class="panel" id="rutas-form">
        <div class="campos">
            <label>Origen<select id="ruta-origen" required>
                <option value="">Seleccione una ciudad</option>
                <c:forEach var="c" items="${ciudades}">
                    <option value="${fn:escapeXml(c.codigo)}" data-lat="${c.latitud}" data-lon="${c.longitud}"
                            ${param.origen eq c.codigo ? 'selected' : ''}><c:out value="${c.codigo} · ${c.nombre}"/></option>
                </c:forEach>
            </select></label>
            <label>Destino<select id="ruta-destino" required>
                <option value="">Seleccione una ciudad</option>
                <c:forEach var="c" items="${ciudades}">
                    <option value="${fn:escapeXml(c.codigo)}" data-lat="${c.latitud}" data-lon="${c.longitud}"
                            ${param.destino eq c.codigo ? 'selected' : ''}><c:out value="${c.codigo} · ${c.nombre}"/></option>
                </c:forEach>
            </select></label>
        </div>
        <button type="submit">Calcular rutas</button>
    </form>
    <div id="duraciones-vuelo" hidden>
        <c:forEach var="entry" items="${duracionesVuelo}">
            <span data-ruta="${fn:escapeXml(entry.key)}" data-duracion="${fn:escapeXml(entry.value)}"></span>
        </c:forEach>
    </div>
    <div id="mapa" class="mapa" aria-label="Mapa de rutas" hidden></div>
    <p id="estado-rutas" class="alerta" role="status" hidden></p>
    <ol id="alternativas" hidden aria-label="Alternativas por carretera"></ol>
    <noscript><p>Activa JavaScript para calcular rutas por carretera.</p></noscript>
    <%@ include file="partials/mapa.jspf" %>
</c:if>
<%@ include file="partials/pie.jspf" %>
