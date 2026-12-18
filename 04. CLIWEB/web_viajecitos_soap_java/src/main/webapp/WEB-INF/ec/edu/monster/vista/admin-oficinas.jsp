<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Administrar oficinas"/>
<%@ include file="partials/cabecera.jspf" %>
<h1>Administrar oficinas</h1>
<c:if test="${param.guardado eq '1'}"><p class="alerta">Cambios guardados.</p></c:if>
<c:if test="${not empty ciudades}">
    <form class="panel" method="post" action="${ctx}/admin-oficinas" data-envio>
        <%@ include file="partials/csrf.jspf" %>
        <input name="accion" type="hidden" value="guardar">
        <c:set var="idEdicion" value="${conservarFormulario ? param.id : edicion.idOficina}"/>
        <input name="id" type="hidden" value="${fn:escapeXml(idEdicion)}">
        <h2>${empty idEdicion ? 'Nueva oficina' : 'Editar oficina'}</h2>
        <div class="campos">
            <label>Nombre<input name="nombre" value="${fn:escapeXml(conservarFormulario ? param.nombre : edicion.nombre)}" maxlength="120" required></label>
            <label>Dirección<input name="direccion" value="${fn:escapeXml(conservarFormulario ? param.direccion : edicion.direccion)}" maxlength="180" required></label>
            <label>Ciudad<select name="ciudad" required>
                <option value="">Seleccione una ciudad</option>
                <c:forEach var="c" items="${ciudades}">
                    <option value="${fn:escapeXml(c.codigo)}" ${(conservarFormulario ? param.ciudad : edicion.ciudad) eq c.codigo ? 'selected' : ''}><c:out value="${c.codigo} · ${c.nombre}"/></option>
                </c:forEach>
            </select></label>
            <label>Tipo<select name="tipo">
                <option value="OFICINA">Oficina</option>
                <option value="AEROPUERTO" ${(conservarFormulario ? param.tipo : edicion.tipo) eq 'AEROPUERTO' ? 'selected' : ''}>Aeropuerto</option>
            </select></label>
            <label>Latitud<input name="latitud" type="number" step="0.000001" min="-90" max="90" value="${fn:escapeXml(conservarFormulario ? param.latitud : edicion.latitud)}" required></label>
            <label>Longitud<input name="longitud" type="number" step="0.000001" min="-180" max="180" value="${fn:escapeXml(conservarFormulario ? param.longitud : edicion.longitud)}" required></label>
            <label>Horario<input name="horario" value="${fn:escapeXml(conservarFormulario ? param.horario : edicion.horario)}" maxlength="80" required></label>
            <label>Teléfono<input name="telefono" value="${fn:escapeXml(conservarFormulario ? param.telefono : edicion.telefono)}" maxlength="25" type="tel" required></label>
        </div>
        <div class="acciones"><button type="submit">Guardar</button>
            <c:if test="${not empty idEdicion}"><a href="${ctx}/admin-oficinas">Cancelar edición</a></c:if>
        </div>
    </form>
</c:if>
<c:if test="${not empty oficinas}">
    <section class="panel">
        <h2>Oficinas registradas</h2>
        <div class="tabla"><table>
            <thead><tr><th scope="col">Nombre</th><th scope="col">Ciudad</th><th scope="col">Estado</th><th scope="col">Acciones</th></tr></thead>
            <tbody>
                <c:forEach var="o" items="${oficinas}">
                    <tr><td><c:out value="${o.nombre}"/></td><td><c:out value="${o.ciudad}"/></td><td><c:out value="${o.estado}"/></td>
                        <td><form class="acciones" method="post" action="${ctx}/admin-oficinas" data-envio>
                            <%@ include file="partials/csrf.jspf" %>
                            <input type="hidden" name="accion" value="estado">
                            <input type="hidden" name="id" value="${o.idOficina}">
                            <input type="hidden" name="estado" value="${o.estado eq 'ACTIVA' ? 'INACTIVA' : 'ACTIVA'}">
                            <a href="${ctx}/admin-oficinas?editar=${o.idOficina}">Editar</a>
                            <button class="secundario" type="submit">${o.estado eq 'ACTIVA' ? 'Desactivar' : 'Activar'}</button>
                        </form></td>
                    </tr>
                </c:forEach>
            </tbody>
        </table></div>
    </section>
</c:if>
<%@ include file="partials/pie.jspf" %>
