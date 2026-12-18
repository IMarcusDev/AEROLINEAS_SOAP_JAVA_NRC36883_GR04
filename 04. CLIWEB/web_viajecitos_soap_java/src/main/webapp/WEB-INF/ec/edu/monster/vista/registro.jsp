<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Crear cuenta"/>
<%@ include file="partials/cabecera.jspf" %>
<div class="angosto">
    <h1>Crear cuenta</h1>
    <form class="panel" method="post" action="${ctx}/registro" data-envio>
    <%@ include file="partials/csrf.jspf" %>
        <label>Cédula<input name="cedula" value="${fn:escapeXml(param.cedula)}" inputmode="numeric" pattern="[0-9]{10}" maxlength="10" required></label>
        <label>Nombres completos<input name="nombres" value="${fn:escapeXml(param.nombres)}" autocomplete="name" maxlength="120" required></label>
        <label>Correo<input name="correo" value="${fn:escapeXml(param.correo)}" type="email" autocomplete="email" maxlength="150" required></label>
        <label>Usuario<input name="usuario" value="${fn:escapeXml(param.usuario)}" autocomplete="username" minlength="3" maxlength="50" required></label>
        <label>Clave<input name="clave" type="password" autocomplete="new-password" minlength="8" maxlength="128" required></label>
        <button type="submit">Registrarme</button>
    </form>
</div>
<%@ include file="partials/pie.jspf" %>
