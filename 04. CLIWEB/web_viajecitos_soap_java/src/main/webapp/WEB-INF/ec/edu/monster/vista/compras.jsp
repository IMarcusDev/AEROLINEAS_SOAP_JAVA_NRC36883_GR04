<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Mis viajes"/>
<%@ include file="partials/cabecera.jspf" %>
<h1>Mis viajes</h1>
<c:if test="${(empty viajes or viajes.vacio()) and empty error}">
    <p class="panel">Aún no tienes compras.</p>
</c:if>
<c:if test="${not empty viajes and not empty viajes.proximos}">
    <section class="panel">
        <h2>Próximos viajes</h2>
        <div class="tabla"><table>
            <thead><tr><th scope="col">PNR</th><th scope="col">Factura</th><th scope="col">Vuelo y ruta</th><th scope="col">Salida</th><th scope="col">Pago</th><th scope="col">Total</th></tr></thead>
            <tbody>
                <c:forEach var="f" items="${viajes.proximos}">
                    <tr>
                        <td><strong><c:out value="${empty f.codigoReserva ? '—' : f.codigoReserva}"/></strong></td>
                        <td><a href="${ctx}/factura?numero=${f.numero}">${f.numero}</a></td>
                        <td><c:out value="${f.numeroVuelo} · ${f.origen} → ${f.destino}"/></td>
                        <td><c:out value="${salidasFacturas[f.numero]}"/></td>
                        <td><c:out value="${pagosFacturas[f.numero]}"/></td>
                        <td><c:out value="${totalesFacturas[f.numero]}"/></td>
                    </tr>
                </c:forEach>
            </tbody>
        </table></div>
    </section>
</c:if>
<c:if test="${not empty viajes and not empty viajes.pasados}">
    <section class="panel">
        <h2>Viajes pasados</h2>
        <div class="tabla"><table>
            <thead><tr><th scope="col">PNR</th><th scope="col">Factura</th><th scope="col">Vuelo y ruta</th><th scope="col">Salida</th><th scope="col">Pago</th><th scope="col">Total</th></tr></thead>
            <tbody>
                <c:forEach var="f" items="${viajes.pasados}">
                    <tr>
                        <td><strong><c:out value="${empty f.codigoReserva ? '—' : f.codigoReserva}"/></strong></td>
                        <td><a href="${ctx}/factura?numero=${f.numero}">${f.numero}</a></td>
                        <td><c:out value="${f.numeroVuelo} · ${f.origen} → ${f.destino}"/></td>
                        <td><c:out value="${salidasFacturas[f.numero]}"/></td>
                        <td><c:out value="${pagosFacturas[f.numero]}"/></td>
                        <td><c:out value="${totalesFacturas[f.numero]}"/></td>
                    </tr>
                </c:forEach>
            </tbody>
        </table></div>
    </section>
</c:if>
<%@ include file="partials/pie.jspf" %>
