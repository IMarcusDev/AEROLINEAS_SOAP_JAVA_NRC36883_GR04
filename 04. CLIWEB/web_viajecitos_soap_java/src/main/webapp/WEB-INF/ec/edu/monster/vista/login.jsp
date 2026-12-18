<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Iniciar sesión"/>
<%@ include file="partials/cabecera.jspf" %>
<div class="angosto">
    <h1>Iniciar sesión</h1>
    <c:if test="${param.registrado eq '1'}"><p class="alerta">Cuenta creada. Ya puedes ingresar.</p></c:if>
    <c:if test="${param.vencida eq '1'}"><p class="alerta error">Tu sesión venció. Vuelve a ingresar.</p></c:if>
    <form class="panel" method="post" action="${ctx}/login" data-envio>
    <%@ include file="partials/csrf.jspf" %>
        <label>Usuario<input name="usuario" value="${fn:escapeXml(param.usuario)}" autocomplete="username" maxlength="50" required></label>
        <label>Clave<input type="password" name="clave" autocomplete="current-password" maxlength="128" required></label>
        <div class="acciones"><button type="submit">Ingresar</button><a href="${ctx}/registro">Crear cuenta</a></div>
    </form>
</div>
<%@ include file="partials/pie.jspf" %>
