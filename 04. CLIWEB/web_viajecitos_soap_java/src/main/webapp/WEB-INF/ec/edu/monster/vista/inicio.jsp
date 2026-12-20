<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Inicio"/>
<%@ include file="partials/cabecera.jspf" %>
<script src="${ctx}/js/carrito.js" defer></script>
<c:if test="${param.cancelada eq '1'}">
    <p class="alerta" role="status">Reserva cancelada.</p>
</c:if>
<c:if test="${not empty carritoAbierto}">
    <section class="panel barra-carrito ${enAviso ? 'alerta-tiempo' : ''}"
             <c:if test="${carritoAbierto.retieneAsientos()}">id="cuenta-regresiva" data-segundos="${segundosRestantes}" data-extendido="${carritoAbierto.extendido}"</c:if>>
        <div>
            <c:choose>
                <c:when test="${carritoAbierto.retieneAsientos()}">
                    <h2>Tu reserva vence en <span id="reloj-carrito"><c:out value="${tiempoTexto}"/></span></h2>
                    <span class="ayuda" id="mensaje-vencimiento" hidden>Su reserva venció y los asientos fueron liberados</span>
                </c:when>
                <c:otherwise>
                    <h2>Tienes una reserva abierta</h2>
                    <p class="ayuda">Continúa para registrar pasajeros y retener tus asientos.</p>
                </c:otherwise>
            </c:choose>
        </div>
        <div class="acciones">
            <a class="boton" href="${ctx}${destinoRetomar}">Retomar</a>
            <form method="post" action="${ctx}/carrito" data-envio>
                <%@ include file="partials/csrf.jspf" %>
                <input type="hidden" name="accion" value="cancelar">
                <button type="submit" class="secundario">Cancelar reserva</button>
            </form>
        </div>
    </section>
</c:if>
<section class="panel portada">
    <div>
        <h1>Vuelos nacionales</h1>
        <p>Busca un vuelo de Aerolíneas Cóndor, selecciona tus asientos y compra con Viajecitos SA.</p>
        <div class="acciones">
            <a class="boton" href="${ctx}/vuelos">Buscar vuelos</a>
            <c:if test="${sessionScope.rol eq 'CLIENTE'}"><a class="boton secundario" href="${ctx}/compras">Mis viajes</a></c:if>
            <a class="boton secundario" href="${ctx}/rutas">Comparar rutas por carretera</a>
        </div>
    </div>
    <img src="${ctx}/img/monstruos_bienvenida.png" alt="" width="213" height="225">
</section>
<%@ include file="partials/pie.jspf" %>
