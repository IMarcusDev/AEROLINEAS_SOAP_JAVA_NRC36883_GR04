<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Asientos del carrito"/>
<%@ include file="partials/cabecera.jspf" %>
<script src="${ctx}/js/carrito.js" defer></script>
<h1>Seleccionar asientos</h1>
<%@ include file="partials/carrito-barra.jspf" %>

<c:if test="${not empty carrito and not empty tramoActual and not empty mapa}">
    <nav class="pestanas" aria-label="Tramos del carrito">
        <c:forEach items="${carrito.tramos}" var="t">
            <c:set var="completado" value="${t.asignaciones.size() >= pasajerosConAsiento.size()}"/>
            <a class="boton ${t.vuelo.id eq tramoActual.vuelo.id ? '' : 'secundario'}"
               href="${ctx}/carrito?paso=asientos&vuelo=${t.vuelo.id}">
                <c:out value="${t.vuelo.numero}: ${t.vuelo.origen} → ${t.vuelo.destino}"/>
                (<c:out value="${t.asignaciones.size()}/${pasajerosConAsiento.size()}"/>)
                <c:if test="${completado}"> ✓</c:if>
            </a>
        </c:forEach>
    </nav>

    <section class="panel">
        <h2><c:out value="${tramoActual.vuelo.numero}"/> · <c:out value="${mapa.modelo}"/> · <c:out value="${salidasTramos[tramoActual.vuelo.id]}"/></h2>
        <div class="acciones">
            <form method="post" action="${ctx}/carrito" data-envio>
                <%@ include file="partials/csrf.jspf" %>
                <input type="hidden" name="accion" value="sugerir">
                <input type="hidden" name="vuelo" value="${tramoActual.vuelo.id}">
                <button type="submit" class="secundario">Sugerir asientos juntos</button>
            </form>
            <form method="post" action="${ctx}/carrito" data-envio>
                <%@ include file="partials/csrf.jspf" %>
                <input type="hidden" name="accion" value="sugerir">
                <input type="hidden" name="vuelo" value="${tramoActual.vuelo.id}">
                <input type="hidden" name="preferente" value="1">
                <button type="submit" class="secundario">Sugerir con preferente</button>
            </form>
            <a class="boton secundario" href="${ctx}/carrito?paso=pasajeros">Editar pasajeros</a>
            <c:if test="${carrito.listoParaPagar}">
                <a class="boton" href="${ctx}/carrito?paso=pago">Continuar al pago (<c:out value="${totalTexto}"/>)</a>
            </c:if>
        </div>
    </section>

    <section class="panel" id="selector-asientos">
        <h2>Pasajeros con asiento</h2>
        <p class="ayuda">Elija un pasajero y haga clic en un asiento libre del mapa. Los niños y los adultos con infante no pueden ubicarse en la salida de emergencia.</p>
        <div class="chips-pasajeros" role="group" aria-label="Pasajeros">
            <c:forEach items="${pasajerosConAsiento}" var="p" varStatus="st">
                <c:set var="asientoActual" value="${asignacionesActuales[p.numero]}"/>
                <button type="button" class="chip-pasajero ${st.first ? 'activo' : ''}"
                        data-chip-pasajero="${p.numero}" data-iniciales="${fn:escapeXml(p.iniciales())}">
                    <span class="chip-num">${p.numero}</span>
                    <span>
                        <c:out value="${p.nombres}"/>
                        (<c:out value="${p.tipo}"/>)
                        — <strong data-etiqueta-asiento="${p.numero}"><c:out value="${empty asientoActual ? 'Sin asignar' : asientoActual}"/></strong>
                    </span>
                </button>
            </c:forEach>
        </div>

        <form method="post" action="${ctx}/carrito" data-envio id="form-asignar">
            <%@ include file="partials/csrf.jspf" %>
            <input type="hidden" name="accion" value="asignar">
            <input type="hidden" name="vuelo" value="${tramoActual.vuelo.id}">
            <div class="campos asignaciones-manuales">
                <c:forEach items="${pasajerosConAsiento}" var="p">
                    <c:set var="asientoActual" value="${asignacionesActuales[p.numero]}"/>
                    <label>Asiento pasajero ${p.numero} (<c:out value="${p.iniciales()}"/>)
                        <input name="asiento_${p.numero}" id="input-asiento-${p.numero}"
                               value="${fn:escapeXml(asientoActual)}" maxlength="4"
                               data-input-pasajero="${p.numero}" placeholder="Ej. 7A">
                    </label>
                </c:forEach>
            </div>
            <div class="acciones">
                <button type="submit">Retener asientos de este vuelo</button>
            </div>
        </form>
    </section>

    <section class="panel">
        <div class="leyenda-mapa">
            <span><i class="muestra libre"></i> Libre</span>
            <span><i class="muestra preferente"></i> Preferente (+<c:out value="${recargoPorcentaje}"/>%)</span>
            <span><i class="muestra seleccionado"></i> Tu selección</span>
            <span><i class="muestra ocupado"></i> Ocupado</span>
            <span><i class="muestra retenido"></i> Retenido</span>
            <span><i class="muestra ala"></i> Zona de alas</span>
            <span class="badge-salida">SALIDA</span>
        </div>

        <div class="cabina">
            <div class="nariz-avion">Frente del avión</div>
            <div class="fila-mapa fila-letras">
                <span class="marca-lateral"></span>
                <div class="grupo-asientos">
                    <c:forEach items="${letrasIzq}" var="letra"><span class="letra-col"><c:out value="${letra}"/></span></c:forEach>
                </div>
                <span class="pasillo"></span>
                <div class="grupo-asientos">
                    <c:forEach items="${letrasDer}" var="letra"><span class="letra-col"><c:out value="${letra}"/></span></c:forEach>
                </div>
                <span class="marca-lateral"></span>
            </div>

            <c:forEach items="${filasMapa}" var="fila">
                <div class="fila-mapa ${fila.ala ? 'fila-ala' : ''} ${fila.emergencia ? 'fila-salida' : ''}">
                    <span class="marca-lateral">
                        <c:choose>
                            <c:when test="${fila.emergencia}"><span class="badge-salida">SALIDA</span></c:when>
                            <c:when test="${fila.ala}">≡</c:when>
                        </c:choose>
                    </span>
                    <div class="grupo-asientos">
                        <c:forEach items="${fila.izquierda}" var="a">
                            <c:set var="esMio" value="${a.numeroPasajero != null}"/>
                            <c:set var="claseEstado" value="${a.estado eq 'OCUPADO' ? 'ocupado' : (a.estado eq 'RETENIDO' ? 'retenido' : (esMio ? 'seleccionado' : (a.preferente() ? 'preferente' : 'libre')))}"/>
                            <button type="button" class="butaca ${claseEstado}"
                                    data-asiento="${fn:escapeXml(a.codigo)}"
                                    data-preferente="${a.preferente()}"
                                    data-salida="${a.salidaEmergencia}"
                                    data-mio="${esMio ? a.numeroPasajero : ''}"
                                    ${a.deOtro() ? 'disabled' : ''}
                                    aria-label="Asiento ${fn:escapeXml(a.codigo)} ${a.preferente() ? 'preferente' : 'económica'} ${fn:escapeXml(a.estado)}">
                                <span><c:out value="${a.codigo}"/></span>
                                <small class="butaca-pasajero">${esMio ? a.numeroPasajero : ''}</small>
                            </button>
                        </c:forEach>
                    </div>
                    <span class="pasillo"><c:out value="${fila.numero}"/></span>
                    <div class="grupo-asientos">
                        <c:forEach items="${fila.derecha}" var="a">
                            <c:set var="esMio" value="${a.numeroPasajero != null}"/>
                            <c:set var="claseEstado" value="${a.estado eq 'OCUPADO' ? 'ocupado' : (a.estado eq 'RETENIDO' ? 'retenido' : (esMio ? 'seleccionado' : (a.preferente() ? 'preferente' : 'libre')))}"/>
                            <button type="button" class="butaca ${claseEstado}"
                                    data-asiento="${fn:escapeXml(a.codigo)}"
                                    data-preferente="${a.preferente()}"
                                    data-salida="${a.salidaEmergencia}"
                                    data-mio="${esMio ? a.numeroPasajero : ''}"
                                    ${a.deOtro() ? 'disabled' : ''}
                                    aria-label="Asiento ${fn:escapeXml(a.codigo)} ${a.preferente() ? 'preferente' : 'económica'} ${fn:escapeXml(a.estado)}">
                                <span><c:out value="${a.codigo}"/></span>
                                <small class="butaca-pasajero">${esMio ? a.numeroPasajero : ''}</small>
                            </button>
                        </c:forEach>
                    </div>
                    <span class="marca-lateral">
                        <c:choose>
                            <c:when test="${fila.emergencia}"><span class="badge-salida">SALIDA</span></c:when>
                            <c:when test="${fila.ala}">≡</c:when>
                        </c:choose>
                    </span>
                </div>
            </c:forEach>
        </div>
    </section>
</c:if>
<%@ include file="partials/pie.jspf" %>
