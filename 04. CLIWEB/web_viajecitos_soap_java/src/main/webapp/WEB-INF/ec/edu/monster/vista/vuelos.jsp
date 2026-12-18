<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Buscar vuelos"/>
<%@ include file="partials/cabecera.jspf" %>
<h1>Buscar vuelos</h1>
<form class="panel" method="get" action="${ctx}/vuelos" data-envio>
    <input type="hidden" name="buscar" value="1">
    <div class="campos">
        <label>Origen
            <select name="origen">
                <option value="">Todos los orígenes</option>
                <c:forEach var="ciudad" items="${ciudades}">
                    <option value="${fn:escapeXml(ciudad.codigo)}" ${param.origen eq ciudad.codigo ? 'selected' : ''}><c:out value="${ciudad.codigo} · ${ciudad.nombre}"/></option>
                </c:forEach>
            </select>
        </label>
        <label>Destino
            <select name="destino">
                <option value="">Todos los destinos</option>
                <c:forEach var="ciudad" items="${ciudades}">
                    <option value="${fn:escapeXml(ciudad.codigo)}" ${param.destino eq ciudad.codigo ? 'selected' : ''}><c:out value="${ciudad.codigo} · ${ciudad.nombre}"/></option>
                </c:forEach>
            </select>
        </label>
        <label>Fecha de salida (opcional)<input type="date" name="fecha" value="${fn:escapeXml(param.fecha)}"></label>
    </div>
    <div class="acciones">
        <button type="submit">Buscar</button>
        <c:if test="${not empty param.buscar}"><a href="${ctx}/vuelos">Ver todos los vuelos</a></c:if>
    </div>
</form>
<c:if test="${not empty mayor}">
    <section class="panel destacado">
        <h2>Vuelo de mayor valor</h2>
        <p><strong><c:out value="${mayor.numeroVuelo}"/></strong> · <c:out value="${mayor.ciudadOrigen} → ${mayor.ciudadDestino}"/> · USD ${mayor.valor}</p>
        <c:url var="mejor" value="/compra">
            <c:param name="vuelo" value="${mayor.idVuelo}"/>
            <c:param name="origen" value="${mayor.ciudadOrigen}"/>
            <c:param name="destino" value="${mayor.ciudadDestino}"/>
        </c:url>
        <a class="boton" href="${fn:escapeXml(mejor)}">Reservar este vuelo</a>
    </section>
</c:if>
<c:if test="${empty vuelos and empty error}">
    <p class="panel">${empty param.buscar ? 'No hay vuelos registrados' : 'Vuelo no Disponible'}</p>
</c:if>
<c:if test="${not empty vuelos}">
    <section class="panel">
        <h2>${empty param.buscar ? 'Todos los vuelos' : 'Resultados de búsqueda'}</h2>
        <div class="tabla"><table>
            <thead><tr><th scope="col">Vuelo</th><th scope="col">Ruta</th><th scope="col">Salida</th><th scope="col">Llegada</th><th scope="col">Valor (USD)</th><th scope="col">Estado</th><th scope="col">Reserva</th></tr></thead>
            <tbody>
            <c:forEach items="${vuelos}" var="vuelo">
                <c:url var="enlace" value="/compra">
                    <c:param name="vuelo" value="${vuelo.idVuelo}"/>
                    <c:param name="origen" value="${vuelo.ciudadOrigen}"/>
                    <c:param name="destino" value="${vuelo.ciudadDestino}"/>
                </c:url>
                <tr>
                    <td><c:out value="${vuelo.numeroVuelo}"/></td>
                    <td><c:out value="${nombresCiudades[vuelo.ciudadOrigen]} (${vuelo.ciudadOrigen}) → ${nombresCiudades[vuelo.ciudadDestino]} (${vuelo.ciudadDestino})"/></td>
                    <td><c:out value="${fn:replace(vuelo.horaSalida, 'T', ' ')}"/></td>
                    <td><c:out value="${fn:replace(vuelo.horaLlegada, 'T', ' ')}"/></td>
                    <td>${vuelo.valor} <a href="${ctx}/conversion?importe=${vuelo.valor}">Convertir</a></td>
                    <td>
                        <c:choose>
                            <c:when test="${vuelo.situacion eq 'DISPONIBLE'}"><strong>Disponible</strong></c:when>
                            <c:when test="${vuelo.situacion eq 'VENCIDO'}">Vencido</c:when>
                            <c:when test="${vuelo.situacion eq 'AGOTADO'}">Agotado</c:when>
                            <c:otherwise>No disponible</c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <c:choose>
                            <c:when test="${vuelo.situacion eq 'DISPONIBLE'}"><a href="${fn:escapeXml(enlace)}">Reservar</a></c:when>
                            <c:otherwise>—</c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table></div>
        <c:url var="rutas" value="/rutas">
            <c:param name="origen" value="${param.origen}"/>
            <c:param name="destino" value="${param.destino}"/>
        </c:url>
        <c:if test="${not empty param.origen and not empty param.destino}">
            <a href="${fn:escapeXml(rutas)}">Ver ruta por carretera</a>
        </c:if>
    </section>
</c:if>
<%@ include file="partials/pie.jspf" %>
