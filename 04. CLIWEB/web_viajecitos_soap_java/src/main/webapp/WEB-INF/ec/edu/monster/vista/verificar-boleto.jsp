<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Verificar boleto"/>
<%@ include file="partials/cabecera.jspf" %>
<div class="angosto">
<h1>Verificar boleto</h1>
<form class="panel" id="verificar-form" method="post" action="${ctx}/verificar-boleto" data-envio>
    <%@ include file="partials/csrf.jspf" %>
    <label>Código del boleto<input name="codigo" id="codigo" value="${fn:escapeXml(param.codigo)}" maxlength="60" required></label>
    <div class="acciones">
        <button type="submit">Verificar</button>
        <button type="button" class="secundario" id="camara" hidden>Escanear con cámara</button>
    </div>
    <div id="lector" hidden></div>
    <p id="estado-camara" class="alerta error" role="alert" hidden></p>
</form>
<c:if test="${not empty boleto}">
    <section class="panel">
        <h2>Boleto <c:out value="${boleto.estado}"/></h2>
        <dl class="datos">
            <dt>Pasajero</dt><dd><c:out value="${boleto.pasajero}"/></dd>
            <dt>Vuelo</dt><dd><c:out value="${boleto.numeroVuelo}"/></dd>
            <dt>Ruta</dt><dd><c:out value="${boleto.ciudadOrigen} → ${boleto.ciudadDestino}"/></dd>
            <dt>Asiento</dt><dd><c:out value="${boleto.asiento}"/></dd>
            <dt>Salida</dt><dd><c:out value="${fn:replace(boleto.horaSalida, 'T', ' ')}"/></dd>
        </dl>
    </section>
</c:if>
</div>
<script src="https://unpkg.com/html5-qrcode@2.3.8/html5-qrcode.min.js" defer></script>
<script src="${ctx}/js/lector.js" defer></script>
<%@ include file="partials/pie.jspf" %>
