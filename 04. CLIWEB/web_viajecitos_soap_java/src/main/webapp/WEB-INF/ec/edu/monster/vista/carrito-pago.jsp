<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Pago del carrito"/>
<%@ include file="partials/cabecera.jspf" %>
<script src="${ctx}/js/carrito.js" defer></script>
<h1>Pago de la reserva</h1>
<%@ include file="partials/carrito-barra.jspf" %>

<c:if test="${not empty carrito}">
    <section class="panel">
        <h2>Desglose por pasajero y tramo</h2>
        <div class="tabla"><table>
            <thead>
                <tr>
                    <th scope="col">Pasajero</th>
                    <th scope="col">Tipo</th>
                    <th scope="col">Vuelo</th>
                    <th scope="col">Asiento</th>
                    <th scope="col">Clase</th>
                    <th scope="col">Tarifa base</th>
                    <th scope="col">Descuento</th>
                    <th scope="col">Recargo</th>
                    <th scope="col">Subtotal</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach items="${carrito.lineas}" var="l">
                    <tr>
                        <td><c:out value="${l.pasajero}"/></td>
                        <td><c:out value="${tiposLineas[l.linea]}"/></td>
                        <td><c:out value="${l.numeroVuelo} (${l.origen} → ${l.destino})"/></td>
                        <td><c:out value="${empty l.asiento ? 'En brazos' : l.asiento}"/></td>
                        <td><c:out value="${clasesLineas[l.linea]}"/></td>
                        <td><c:out value="${basesLineas[l.linea]}"/></td>
                        <td><c:out value="${descuentosLineas[l.linea]}"/></td>
                        <td><c:out value="${recargosLineas[l.linea]}"/></td>
                        <td><strong><c:out value="${subtotalesLineas[l.linea]}"/></strong></td>
                    </tr>
                </c:forEach>
            </tbody>
        </table></div>
        <dl class="datos">
            <dt>Subtotal</dt><dd><c:out value="${subtotalTexto}"/></dd>
            <dt>IVA</dt><dd><c:out value="${ivaTexto}"/></dd>
            <dt>Total (USD)</dt><dd><strong><c:out value="${totalTexto}"/></strong></dd>
            <c:if test="${not empty totalReferenciaTexto}">
                <dt>Referencia (<c:out value="${moneda}"/>)</dt>
                <dd><strong><c:out value="${totalReferenciaTexto}"/></strong> (tasa <c:out value="${tasaTexto}"/> · el cobro se realiza en USD)</dd>
            </c:if>
        </dl>
    </section>

    <form class="panel" method="post" action="${ctx}/carrito" data-envio>
        <%@ include file="partials/csrf.jspf" %>
        <div class="campos">
            <label>Forma de pago
                <select name="formaPago" id="forma-pago">
                    <option value="CONTADO" ${formaPago ne 'CREDITO' ? 'selected' : ''}>Contado</option>
                    <option value="CREDITO" ${formaPago eq 'CREDITO' ? 'selected' : ''}>Crédito</option>
                </select>
            </label>
            <label id="campo-metodo-contado" ${formaPago eq 'CREDITO' ? 'hidden' : ''}>Método de contado
                <select name="metodoContado" id="metodo-contado" required ${formaPago eq 'CREDITO' ? 'disabled' : ''}>
                    <option value="">Elige un método de pago</option>
                    <option value="EFECTIVO" ${metodoContado eq 'EFECTIVO' ? 'selected' : ''}>Efectivo</option>
                    <option value="DEUNA" ${metodoContado eq 'DEUNA' ? 'selected' : ''}>De una</option>
                </select>
            </label>
            <label id="campo-plazo" ${formaPago eq 'CREDITO' ? '' : 'hidden'}>Plazo en meses (${plazoMinimo}–${plazoMaximo})
                <input type="number" name="plazo" min="${plazoMinimo}" max="${plazoMaximo}" value="${plazo}" ${formaPago eq 'CREDITO' ? 'required' : 'disabled'}>
            </label>
            <label>Moneda de referencia
                <select name="moneda">
                    <c:forEach items="${monedas}" var="m">
                        <option value="${fn:escapeXml(m)}" ${moneda eq m ? 'selected' : ''}><c:out value="${m}"/></option>
                    </c:forEach>
                </select>
            </label>
        </div>
        <div class="acciones">
            <button type="submit" name="accion" value="simular" class="secundario" formnovalidate>Actualizar vista previa</button>
            <button type="submit" name="accion" value="pagar" id="boton-pago"
                    data-etiqueta-pagar="Confirmar y pagar (${fn:escapeXml(totalTexto)})">Confirmar y pagar (<c:out value="${totalTexto}"/>)</button>
            <a class="boton secundario" href="${ctx}/carrito?paso=asientos">Volver a asientos</a>
        </div>
    </form>

    <c:if test="${not empty amortizacion}">
        <section class="panel">
            <h2>Tabla de amortización (${amortizacion.plazoMeses} meses)</h2>
            <p>
                Cuota estimada: <strong><c:out value="${valorCuotaTexto}"/></strong>
                <c:if test="${not empty cuotaEquivalenteTexto}"> (<c:out value="${cuotaEquivalenteTexto}"/>)</c:if>
                · Interés total: <c:out value="${totalInteresTexto}"/>
                · Total financiado: <c:out value="${totalPagadoTexto}"/>
            </p>
            <div class="tabla"><table>
                <thead><tr><th scope="col">Cuota</th><th scope="col">Fecha</th><th scope="col">Pago (USD)</th><th scope="col">Interés</th><th scope="col">Capital</th><th scope="col">Saldo</th></tr></thead>
                <tbody>
                    <c:forEach items="${amortizacion.cuotas}" var="c">
                        <tr>
                            <td>${c.numero}</td>
                            <td><c:out value="${c.fechaPago}"/></td>
                            <td>${c.valor}</td>
                            <td>${c.interes}</td>
                            <td>${c.capital}</td>
                            <td>${c.saldo}</td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table></div>
        </section>
    </c:if>
</c:if>
<%@ include file="partials/pie.jspf" %>
