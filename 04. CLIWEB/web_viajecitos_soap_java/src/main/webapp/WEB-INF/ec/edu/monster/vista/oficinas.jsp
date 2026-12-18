<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Oficinas y aeropuertos"/>
<%@ include file="partials/cabecera.jspf" %>
<h1>Oficinas y aeropuertos</h1>
<c:if test="${empty oficinas and empty error}"><p class="panel">No hay oficinas activas.</p></c:if>
<c:if test="${not empty oficinas}">
<div class="columnas">
    <section class="panel">
        <h2>Ubicaciones</h2>
        <label>Buscar por nombre o ciudad<input type="search" id="buscar-oficina"></label>
        <ul id="lista-oficinas" class="lista">
            <c:forEach var="o" items="${oficinas}">
                <li data-lat="${o.latitud}" data-lon="${o.longitud}"
                    data-nombre="${fn:escapeXml(o.nombre)}" data-busqueda="${fn:escapeXml(o.nombre)} ${fn:escapeXml(o.ciudad)}">
                    <strong><c:out value="${o.nombre}"/></strong>
                    <p><c:out value="${o.ciudad} · ${o.direccion}"/></p>
                    <p><c:out value="${o.horario} · ${o.telefono}"/></p>
                    <p class="distancia" hidden></p>
                    <button type="button" class="secundario elegir-oficina" hidden>Cómo llegar</button>
                </li>
            </c:forEach>
        </ul>
    </section>
    <section class="panel">
        <h2>Punto de partida</h2>
        <p>Usa tu ubicación, marca un punto en el mapa o escribe las coordenadas.</p>
        <button type="button" id="ubicacion" class="secundario">Usar mi ubicación</button>
        <div class="campos">
            <label>Latitud<input id="latitud" type="number" min="-90" max="90" step="any" inputmode="decimal"></label>
            <label>Longitud<input id="longitud" type="number" min="-180" max="180" step="any" inputmode="decimal"></label>
        </div>
        <div id="mapa" class="mapa" aria-label="Mapa de oficinas" hidden></div>
        <p id="estado-rutas" class="alerta" role="status" hidden></p>
        <ol id="alternativas" hidden aria-label="Alternativas por carretera"></ol>
    </section>
</div>
<%@ include file="partials/mapa.jspf" %>
</c:if>
<%@ include file="partials/pie.jspf" %>
