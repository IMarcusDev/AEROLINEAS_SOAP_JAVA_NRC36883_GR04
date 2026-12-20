<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Crear cuenta"/>
<%@ include file="partials/cabecera.jspf" %>
<div class="angosto">
    <h1>Crear cuenta</h1>
    <p class="panel">Complete sus datos. Al terminar, su sesión se inicia sola. Si viaja usted, su fecha de nacimiento se solicitará al registrar los pasajeros.</p>
    <form class="panel" method="post" action="${ctx}/registro" data-envio novalidate>
    <%@ include file="partials/csrf.jspf" %>
        <label>Cédula<input name="cedula" value="${fn:escapeXml(param.cedula)}" inputmode="numeric" maxlength="10"></label>
        <label>Nombres completos<input name="nombres" value="${fn:escapeXml(param.nombres)}" autocomplete="name" maxlength="120"></label>
        <label>Correo<input name="correo" value="${fn:escapeXml(param.correo)}" type="email" autocomplete="email" maxlength="150"></label>
        <label>Usuario<input name="usuario" value="${fn:escapeXml(param.usuario)}" autocomplete="username" maxlength="50"></label>
        <label>Clave<input name="clave" type="password" autocomplete="new-password" maxlength="128"></label>
        <label>Confirmar clave<input name="confirmacion" type="password" autocomplete="new-password" maxlength="128"></label>
        <div class="acciones"><button type="submit">Registrarme</button><a href="${ctx}/login">Ya tengo cuenta</a></div>
    </form>
</div>
<%@ include file="partials/pie.jspf" %>
