<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Pasajeros del carrito"/>
<%@ include file="partials/cabecera.jspf" %>
<script src="${ctx}/js/carrito.js" defer></script>
<h1>Pasajeros</h1>
<%@ include file="partials/carrito-barra.jspf" %>

<c:if test="${not empty carrito}">
    <section class="panel">
        <h2>Itinerario seleccionado</h2>
        <ul class="lista">
            <c:forEach items="${carrito.tramos}" var="t">
                <li>
                    <strong><c:out value="${t.vuelo.numero}"/></strong> ·
                    <c:out value="${t.vuelo.origen} → ${t.vuelo.destino}"/> ·
                    <c:out value="${salidasTramos[t.vuelo.id]}"/>
                </li>
            </c:forEach>
        </ul>
        <p class="ayuda">
            El tipo de pasajero se calcula con la fecha del primer vuelo (<c:out value="${primerVuelo}"/>):
            adulto desde 12 años, niño de 2 a 11 años e infante menor de 2 años (en brazos, con un adulto distinto).
        </p>
        <div class="acciones">
            <span>Cantidad de pasajeros: <strong><c:out value="${cantidad}"/></strong></span>
            <c:if test="${cantidad < 9}">
                <a class="boton secundario" href="${ctx}/carrito?paso=pasajeros&cantidad=${cantidad + 1}">Agregar pasajero</a>
            </c:if>
            <c:if test="${cantidad > 1}">
                <a class="boton secundario" href="${ctx}/carrito?paso=pasajeros&cantidad=${cantidad - 1}">Quitar último</a>
            </c:if>
        </div>
    </section>

    <form class="panel" method="post" action="${ctx}/carrito" data-envio novalidate>
        <%@ include file="partials/csrf.jspf" %>
        <input type="hidden" name="accion" value="pasajeros">
        <input type="hidden" name="cantidad" value="${cantidad}">

        <c:forEach items="${formularios}" var="f" varStatus="st">
            <c:set var="i" value="${st.index}"/>
            <fieldset class="tarjeta-pasajero" data-pasajero-idx="${i}">
                <legend>Pasajero ${i + 1}</legend>
                <c:if test="${i == 0}">
                    <label class="opcion-inline">
                        <input type="checkbox" name="titular_0" value="1" id="check-titular-0" ${f.esTitular() ? 'checked' : ''}>
                        Yo también viajo (titular de la cuenta)
                    </label>
                    <p class="ayuda" id="nota-titular-0">
                        Si su cuenta no tiene fecha de nacimiento registrada, ingrésela aquí para evitar el error «Fecha de nacimiento no válida».
                    </p>
                </c:if>
                <div class="campos" data-campos-pasajero="${i}">
                    <label>Nombres completos
                        <input name="nombres_${i}" value="${fn:escapeXml(f.nombres)}" maxlength="120" ${i == 0 ? 'data-titular-opcional="1"' : ''}>
                    </label>
                    <label>Tipo de documento
                        <select name="tipoDoc_${i}" ${i == 0 ? 'data-titular-opcional="1"' : ''}>
                            <option value="CEDULA" ${empty f.tipoDocumento or f.tipoDocumento eq 'CEDULA' ? 'selected' : ''}>Cédula</option>
                            <option value="PASAPORTE" ${f.tipoDocumento eq 'PASAPORTE' ? 'selected' : ''}>Pasaporte</option>
                        </select>
                    </label>
                    <label>Número de documento
                        <input name="documento_${i}" value="${fn:escapeXml(f.numeroDocumento)}" maxlength="20" ${i == 0 ? 'data-titular-opcional="1"' : ''}>
                    </label>
                    <label>Fecha de nacimiento
                        <input type="date" name="nacimiento_${i}" value="${f.fechaNacimiento != null ? f.fechaNacimiento : ''}">
                    </label>
                    <c:if test="${cantidad > 1}">
                        <label>Adulto acompañante (solo infantes)
                            <select name="acompanante_${i}">
                                <option value="">— No aplica —</option>
                                <c:forEach begin="1" end="${cantidad}" var="num">
                                    <c:if test="${num != i + 1}">
                                        <option value="${num}" ${f.acompanante eq num ? 'selected' : ''}>Pasajero ${num}</option>
                                    </c:if>
                                </c:forEach>
                            </select>
                        </label>
                    </c:if>
                </div>
            </fieldset>
        </c:forEach>

        <div class="acciones">
            <button type="submit">Guardar pasajeros y elegir asientos</button>
            <c:if test="${not empty carrito.pasajeros}">
                <a class="boton secundario" href="${ctx}/carrito?paso=asientos">Volver a asientos</a>
            </c:if>
            <a href="${ctx}/vuelos">Buscar otros vuelos</a>
        </div>
    </form>
</c:if>
<%@ include file="partials/pie.jspf" %>
