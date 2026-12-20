<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Factura"/>
<%@ include file="partials/cabecera.jspf" %>
<h1>Factura <c:out value="${factura.numero}"/></h1>
<c:if test="${not empty factura}">
    <section class="panel">
        <div class="pase-cabecera">
            <div>
                <span class="ayuda">Código de reserva (PNR)</span><br>
                <span class="pnr-codigo"><c:out value="${pnrEspaciado}"/></span>
            </div>
            <div>
                <span class="ayuda">Total pagado</span><br>
                <strong><c:out value="${totalTexto}"/></strong>
            </div>
        </div>
        <dl class="datos">
            <dt>Titular</dt><dd><c:out value="${factura.pasajero}"/></dd>
            <dt>Vuelo principal</dt><dd><c:out value="${factura.numeroVuelo} · ${factura.origen} → ${factura.destino}"/></dd>
            <dt>Salida</dt><dd><c:out value="${salidaTexto}"/></dd>
            <dt>Fecha de compra</dt><dd><c:out value="${fechaCompraTexto}"/></dd>
            <dt>Subtotal</dt><dd><c:out value="${subtotalTexto}"/></dd>
            <dt>IVA</dt><dd><c:out value="${ivaTexto}"/></dd>
            <dt>Total</dt><dd><strong><c:out value="${totalTexto}"/></strong></dd>
            <dt>Forma de pago</dt><dd><c:out value="${pagoTexto}"/></dd>
            <c:if test="${factura.plazoMeses gt 0}">
                <dt>Cuota</dt><dd><c:out value="${valorCuotaTexto}"/> · ${factura.plazoMeses} meses</dd>
            </c:if>
            <c:if test="${not empty cuotaEquivalenteTexto}">
                <dt>Cuota equivalente</dt><dd><c:out value="${cuotaEquivalenteTexto}"/></dd>
            </c:if>
            <c:if test="${not empty totalReferenciaTexto}">
                <dt>Equivalente</dt><dd><c:out value="${totalReferenciaTexto}"/> (tasa <c:out value="${tasaTexto}"/>)</dd>
            </c:if>
        </dl>
        <span class="codigo" hidden><c:out value="${codigoQrPrincipal}"/></span>
        <div class="acciones no-imprimir">
            <button type="button" id="imprimir">Imprimir o guardar PDF</button>
            <button type="button" id="compartir" class="secundario" hidden>Compartir</button>
            <a href="${ctx}/compras">Mis viajes</a>
        </div>
        <p id="estado-compartir" role="status" class="no-imprimir" hidden></p>
    </section>

    <c:if test="${not empty factura.detalle}">
        <section class="panel">
            <h2>Detalle por pasajero y tramo</h2>
            <div class="tabla"><table>
                <thead><tr><th scope="col">Pasajero</th><th scope="col">Tipo</th><th scope="col">Vuelo</th><th scope="col">Asiento</th><th scope="col">Clase</th><th scope="col">Base</th><th scope="col">Desc.</th><th scope="col">Recargo</th><th scope="col">Subtotal</th></tr></thead>
                <tbody>
                    <c:forEach items="${factura.detalle}" var="l">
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
        </section>
    </c:if>

    <c:if test="${not empty factura.boletos}">
        <section>
            <h2>Pases de abordar (${factura.boletos.size()})</h2>
            <c:forEach items="${factura.boletos}" var="b">
                <article class="pase">
                    <div class="pase-cabecera">
                        <div>
                            <strong><c:out value="${b.numeroVuelo}"/></strong> ·
                            <c:out value="${b.origen} → ${b.destino}"/>
                        </div>
                        <span class="pnr-codigo"><c:out value="${b.codigoReserva}"/></span>
                    </div>
                    <dl class="datos">
                        <dt>Pasajero</dt><dd><c:out value="${b.pasajero}"/> (<c:out value="${tiposPorBoleto[b.id]}"/>)</dd>
                        <dt>Asiento</dt><dd><strong><c:out value="${asientosPorBoleto[b.id]}"/></strong></dd>
                        <dt>Clase</dt><dd><c:out value="${clasesPorBoleto[b.id]}"/></dd>
                        <dt>Salida</dt><dd><c:out value="${salidasPorBoleto[b.id]}"/></dd>
                        <dt>Llegada</dt><dd><c:out value="${llegadasPorBoleto[b.id]}"/></dd>
                        <dt>Embarque</dt><dd><c:out value="${embarquesPorBoleto[b.id]}"/> · Puerta —</dd>
                        <dt>Grupo de abordaje</dt><dd>Grupo ${b.grupoAbordaje}</dd>
                    </dl>
                    <c:set var="qrPng" value="${qrsPorBoleto[b.id]}"/>
                    <c:if test="${not empty qrPng}">
                        <img class="qr" src="data:image/png;base64,${qrPng}" alt="Código QR del boleto de ${fn:escapeXml(b.pasajero)}" width="150" height="150">
                    </c:if>
                    <p class="codigo"><code><c:out value="${b.codigoQr}"/></code></p>
                </article>
            </c:forEach>
        </section>
    </c:if>

    <c:if test="${not empty factura.cuotas}">
        <section class="panel">
            <h2>Tabla de amortización</h2>
            <div class="tabla"><table>
                <thead><tr><th scope="col">Cuota</th><th scope="col">Fecha</th><th scope="col">Pago (USD)</th><th scope="col">Interés</th><th scope="col">Capital</th><th scope="col">Saldo</th></tr></thead>
                <tbody>
                    <c:forEach items="${factura.cuotas}" var="cuota">
                        <tr><td>${cuota.numero}</td><td><c:out value="${cuota.fechaPago}"/></td><td>${cuota.valor}</td><td>${cuota.interes}</td><td>${cuota.capital}</td><td>${cuota.saldo}</td></tr>
                    </c:forEach>
                </tbody>
            </table></div>
        </section>
    </c:if>
</c:if>
<%@ include file="partials/pie.jspf" %>
