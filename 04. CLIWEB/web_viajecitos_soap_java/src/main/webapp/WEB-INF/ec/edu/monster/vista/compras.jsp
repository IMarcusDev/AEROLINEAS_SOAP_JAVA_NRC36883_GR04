<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Mis compras"/>
<%@ include file="partials/cabecera.jspf" %>
<h1>Mis compras</h1>
<c:if test="${empty facturas and empty error}"><p class="panel">Aún no tienes compras.</p></c:if>
<c:if test="${not empty facturas}">
    <section class="panel tabla">
        <table>
            <thead><tr><th scope="col">Factura</th><th scope="col">Vuelo y asiento</th><th scope="col">Fecha</th><th scope="col">Total (USD)</th></tr></thead>
            <tbody>
                <c:forEach var="f" items="${facturas}">
                    <tr>
                        <td><a href="${ctx}/factura?numero=${f.numeroFactura}">${f.numeroFactura}</a></td>
                        <td><c:out value="${f.numeroVuelo} · ${f.asiento}"/></td>
                        <td><c:out value="${fn:replace(f.fecha, 'T', ' ')}"/></td>
                        <td>${f.total}</td>
                    </tr>
                </c:forEach>
            </tbody>
        </table>
    </section>
</c:if>
<%@ include file="partials/pie.jspf" %>
