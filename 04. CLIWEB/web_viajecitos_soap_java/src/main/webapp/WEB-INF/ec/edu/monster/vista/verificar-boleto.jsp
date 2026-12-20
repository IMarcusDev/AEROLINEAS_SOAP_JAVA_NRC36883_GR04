<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Verificar boleto"/>
<%@ include file="partials/cabecera.jspf" %>
<div class="angosto">
<h1>Verificar boleto</h1>
<form class="panel" id="verificar-form" method="post" action="${ctx}/verificar-boleto" data-envio novalidate>
    <%@ include file="partials/csrf.jspf" %>
    <label>Código QR del boleto<input name="codigo" id="codigo" value="${fn:escapeXml(param.codigo)}" maxlength="60"></label>
    <div class="acciones">
        <button type="submit">Verificar</button>
        <button type="button" class="secundario" id="camara" hidden>Escanear con cámara</button>
    </div>
    <div id="lector" hidden></div>
    <p id="estado-camara" class="alerta error" role="alert" hidden></p>
</form>
<c:if test="${not empty boleto}">
    <section class="panel destacado">
        <h2><c:out value="${empty mensajeVerificacion ? 'Boleto válido' : mensajeVerificacion}"/></h2>
        <dl class="datos">
            <dt>Estado</dt><dd><c:out value="${boleto.estado}"/></dd>
            <dt>PNR</dt><dd><strong><c:out value="${empty boleto.codigoReserva ? '—' : boleto.codigoReserva}"/></strong></dd>
            <dt>Pasajero</dt><dd><c:out value="${boleto.pasajero}"/> (<c:out value="${tipoTexto}"/>)</dd>
            <dt>Vuelo</dt><dd><c:out value="${boleto.numeroVuelo}"/></dd>
            <dt>Ruta</dt><dd><c:out value="${boleto.origen} → ${boleto.destino}"/></dd>
            <dt>Asiento</dt><dd><strong><c:out value="${asientoTexto}"/></strong></dd>
            <dt>Clase</dt><dd><c:out value="${claseTexto}"/></dd>
            <dt>Grupo de abordaje</dt><dd>Grupo ${boleto.grupoAbordaje}</dd>
            <dt>Salida</dt><dd><c:out value="${salidaTexto}"/></dd>
            <dt>Llegada</dt><dd><c:out value="${llegadaTexto}"/></dd>
        </dl>
    </section>
</c:if>
</div>
<script src="https://unpkg.com/html5-qrcode@2.3.8/html5-qrcode.min.js" defer></script>
<script src="${ctx}/js/lector.js" defer></script>
<%@ include file="partials/pie.jspf" %>
