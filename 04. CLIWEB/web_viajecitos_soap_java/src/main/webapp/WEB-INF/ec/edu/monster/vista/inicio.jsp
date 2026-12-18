<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Inicio"/>
<%@ include file="partials/cabecera.jspf" %>
<section class="panel portada">
    <div>
        <h1>Vuelos nacionales</h1>
        <p>Busca un vuelo de Aerolíneas Cóndor, selecciona tu asiento y compra con Viajecitos SA.</p>
        <div class="acciones">
            <a class="boton" href="${ctx}/vuelos">Buscar vuelos</a>
            <a class="boton secundario" href="${ctx}/rutas">Comparar rutas por carretera</a>
        </div>
    </div>
    <img src="${ctx}/img/monstruos_bienvenida.png" alt="" width="213" height="225">
</section>
<%@ include file="partials/pie.jspf" %>
