<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titulo" value="Buscar vuelos"/>
<%@ include file="partials/cabecera.jspf" %>
<c:set var="esIdaVuelta" value="${param.tipo eq 'IDA_VUELTA' or tipo eq 'IDA_VUELTA'}"/>
<c:set var="valorAdultos" value="${not empty adultos ? adultos : (not empty param.adultos ? param.adultos : 1)}"/>
<c:set var="valorNinos" value="${not empty ninos ? ninos : (not empty param.ninos ? param.ninos : 0)}"/>
<c:set var="valorInfantes" value="${not empty infantes ? infantes : (not empty param.infantes ? param.infantes : 0)}"/>
<h1>Buscar vuelos</h1>
<form class="panel" method="get" action="${ctx}/vuelos" data-envio>
    <input type="hidden" name="buscar" value="1">
    <fieldset class="opciones-linea">
        <legend>Tipo de viaje</legend>
        <label class="opcion-inline"><input type="radio" name="tipo" value="IDA" ${not esIdaVuelta ? 'checked' : ''}> Solo ida</label>
        <label class="opcion-inline"><input type="radio" name="tipo" value="IDA_VUELTA" ${esIdaVuelta ? 'checked' : ''}> Ida y regreso</label>
    </fieldset>
    <div class="campos">
        <label>Origen
            <select name="origen">
                <option value="">Seleccione origen</option>
                <c:forEach var="ciudad" items="${ciudades}">
                    <option value="${fn:escapeXml(ciudad.codigo)}" ${param.origen eq ciudad.codigo ? 'selected' : ''}><c:out value="${ciudad.codigo} – ${ciudad.nombre}"/></option>
                </c:forEach>
            </select>
        </label>
        <label>Destino
            <select name="destino">
                <option value="">Seleccione destino</option>
                <c:forEach var="ciudad" items="${ciudades}">
                    <option value="${fn:escapeXml(ciudad.codigo)}" ${param.destino eq ciudad.codigo ? 'selected' : ''}><c:out value="${ciudad.codigo} – ${ciudad.nombre}"/></option>
                </c:forEach>
            </select>
        </label>
        <label>Fecha de salida<input type="date" name="fecha" value="${fn:escapeXml(param.fecha)}"></label>
        <label id="campo-regreso" ${esIdaVuelta ? '' : 'hidden'}>Fecha de regreso<input type="date" name="regreso" value="${fn:escapeXml(param.regreso)}" ${esIdaVuelta ? '' : 'disabled'}></label>
    </div>
    <div class="campos">
        <label>Adultos (12+ años)<input type="number" name="adultos" min="1" max="9" value="${fn:escapeXml(valorAdultos)}"></label>
        <label>Niños (2 a 11 años)<input type="number" name="ninos" min="0" max="8" value="${fn:escapeXml(valorNinos)}"></label>
        <label>Infantes (en brazos)<input type="number" name="infantes" min="0" max="9" value="${fn:escapeXml(valorInfantes)}"></label>
    </div>
    <div class="acciones">
        <button type="submit">Buscar</button>
        <c:if test="${not empty param.buscar}"><a href="${ctx}/vuelos">Ver todos los vuelos</a></c:if>
        <c:if test="${not empty param.origen and not empty param.destino and param.origen ne param.destino}">
            <c:url var="rutasUrl" value="/rutas">
                <c:param name="origen" value="${param.origen}"/>
                <c:param name="destino" value="${param.destino}"/>
            </c:url>
            <a href="${fn:escapeXml(rutasUrl)}">Ver ruta por carretera</a>
        </c:if>
    </div>
</form>

<c:if test="${not empty busquedaValida}">
    <c:set var="tramoTitulo" value="${solicitud.idaYRegreso() ? 'Vuelo de ida' : 'Resultados de búsqueda'}"/>
    <c:set var="tramoOrigen" value="${solicitud.origen}"/>
    <c:set var="tramoDestino" value="${solicitud.destino}"/>
    <c:set var="tramoFecha" value="${solicitud.ida}"/>
    <c:set var="tramoRes" value="${resultadoIda}"/>
    <c:set var="tramoMotivos" value="${motivosIda}"/>
    <c:set var="tramoSalidas" value="${salidasIda}"/>
    <c:set var="tramoLlegadas" value="${llegadasIda}"/>
    <c:set var="tramoPrecios" value="${preciosIda}"/>
    <c:set var="tramoEtiquetas" value="${etiquetasFechasIda}"/>
    <c:set var="paramFechaSugerida" value="fecha"/>

    <form method="get" action="${ctx}/carrito" id="form-carrito-seleccion">
    <section class="panel" id="tramo-ida">
        <h2><c:out value="${tramoTitulo}"/>: <c:out value="${tramoOrigen} → ${tramoDestino}"/> (<c:out value="${tramoFecha}"/>)</h2>
        <c:choose>
            <c:when test="${tramoRes.sinVuelos()}">
                <p class="alerta">Vuelo no Disponible</p>
                <c:if test="${not empty tramoRes.fechasConVuelos}">
                    <p>Fechas con vuelos disponibles en esta ruta:</p>
                    <div class="acciones">
                        <c:forEach items="${tramoRes.fechasConVuelos}" var="f">
                            <c:url var="sugeridaUrl" value="/vuelos">
                                <c:param name="buscar" value="1"/>
                                <c:param name="tipo" value="${tipo}"/>
                                <c:param name="origen" value="${solicitud.origen}"/>
                                <c:param name="destino" value="${solicitud.destino}"/>
                                <c:param name="fecha" value="${f}"/>
                                <c:if test="${solicitud.idaYRegreso()}"><c:param name="regreso" value="${solicitud.regreso}"/></c:if>
                                <c:param name="adultos" value="${solicitud.pasajeros.adultos}"/>
                                <c:param name="ninos" value="${solicitud.pasajeros.ninos}"/>
                                <c:param name="infantes" value="${solicitud.pasajeros.infantes}"/>
                            </c:url>
                            <a class="boton secundario" href="${fn:escapeXml(sugeridaUrl)}"><c:out value="${tramoEtiquetas[f.toString()]}"/></a>
                        </c:forEach>
                    </div>
                </c:if>
            </c:when>
            <c:otherwise>
                <c:if test="${not empty tramoRes.mayorValor}">
                    <c:set var="mayor" value="${tramoRes.mayorValor}"/>
                    <c:set var="motivoMayor" value="${tramoMotivos[mayor.id]}"/>
                    <article class="panel destacado">
                        <h3>Vuelo de mayor valor</h3>
                        <p>
                            <strong><c:out value="${mayor.numero}"/></strong> ·
                            <c:out value="${mayor.origen} → ${mayor.destino}"/> ·
                            <c:out value="${tramoSalidas[mayor.id]}"/> – <c:out value="${tramoLlegadas[mayor.id]}"/> ·
                            <c:out value="${mayor.asientosLibres}"/> libres ·
                            <strong><c:out value="${tramoPrecios[mayor.id]}"/></strong> por persona
                        </p>
                        <div class="acciones">
                            <c:choose>
                                <c:when test="${empty motivoMayor}">
                                    <label class="opcion-inline"><input type="radio" name="ida" value="${mayor.id}" checked> Elegir para carrito</label>
                                    <c:url var="mejorCompra" value="/compra">
                                        <c:param name="vuelo" value="${mayor.id}"/>
                                        <c:param name="origen" value="${mayor.origen}"/>
                                        <c:param name="destino" value="${mayor.destino}"/>
                                    </c:url>
                                    <a class="boton" href="${fn:escapeXml(mejorCompra)}">Reservar (1 asiento)</a>
                                </c:when>
                                <c:otherwise><span class="alerta error"><c:out value="${motivoMayor}"/></span></c:otherwise>
                            </c:choose>
                            <a href="${ctx}/conversion?importe=${mayor.valor}">Convertir</a>
                        </div>
                    </article>
                </c:if>
                <c:if test="${not empty tramoRes.otros}">
                    <div class="tabla"><table>
                        <thead><tr><th scope="col">Vuelo</th><th scope="col">Ruta</th><th scope="col">Salida</th><th scope="col">Llegada</th><th scope="col">Libres</th><th scope="col">Valor (USD)</th><th scope="col">Estado</th><th scope="col">Acción</th></tr></thead>
                        <tbody>
                        <c:forEach items="${tramoRes.otros}" var="vuelo">
                            <c:set var="motivo" value="${tramoMotivos[vuelo.id]}"/>
                            <c:url var="enlace" value="/compra">
                                <c:param name="vuelo" value="${vuelo.id}"/>
                                <c:param name="origen" value="${vuelo.origen}"/>
                                <c:param name="destino" value="${vuelo.destino}"/>
                            </c:url>
                            <tr>
                                <td><c:out value="${vuelo.numero}"/></td>
                                <td><c:out value="${nombresCiudades[vuelo.origen]} (${vuelo.origen}) → ${nombresCiudades[vuelo.destino]} (${vuelo.destino})"/></td>
                                <td><c:out value="${tramoSalidas[vuelo.id]}"/></td>
                                <td><c:out value="${tramoLlegadas[vuelo.id]}"/></td>
                                <td><c:out value="${vuelo.asientosLibres}"/></td>
                                <td><c:out value="${tramoPrecios[vuelo.id]}"/> <a href="${ctx}/conversion?importe=${vuelo.valor}">Convertir</a></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${vuelo.agotado()}">Agotado</c:when>
                                        <c:when test="${not empty motivo}"><c:out value="${motivo}"/></c:when>
                                        <c:otherwise><strong>Disponible</strong></c:otherwise>
                                    </c:choose>
                                </td>
                                <td>
                                    <c:choose>
                                        <c:when test="${empty motivo}">
                                            <label class="opcion-inline"><input type="radio" name="ida" value="${vuelo.id}" ${empty tramoRes.mayorValor ? 'checked' : ''}> Carrito</label>
                                            <a href="${fn:escapeXml(enlace)}">1 asiento</a>
                                        </c:when>
                                        <c:otherwise>—</c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table></div>
                </c:if>
            </c:otherwise>
        </c:choose>
    </section>

    <c:if test="${solicitud.idaYRegreso() and not empty resultadoRegreso}">
        <section class="panel" id="tramo-regreso">
            <h2>Vuelo de regreso: <c:out value="${solicitud.destino} → ${solicitud.origen}"/> (<c:out value="${solicitud.regreso}"/>)</h2>
            <c:choose>
                <c:when test="${resultadoRegreso.sinVuelos()}">
                    <p class="alerta">Vuelo no Disponible</p>
                    <c:if test="${not empty resultadoRegreso.fechasConVuelos}">
                        <p>Fechas con vuelos disponibles en esta ruta:</p>
                        <div class="acciones">
                            <c:forEach items="${resultadoRegreso.fechasConVuelos}" var="f">
                                <c:url var="sugeridaRegUrl" value="/vuelos">
                                    <c:param name="buscar" value="1"/>
                                    <c:param name="tipo" value="IDA_VUELTA"/>
                                    <c:param name="origen" value="${solicitud.origen}"/>
                                    <c:param name="destino" value="${solicitud.destino}"/>
                                    <c:param name="fecha" value="${solicitud.ida}"/>
                                    <c:param name="regreso" value="${f}"/>
                                    <c:param name="adultos" value="${solicitud.pasajeros.adultos}"/>
                                    <c:param name="ninos" value="${solicitud.pasajeros.ninos}"/>
                                    <c:param name="infantes" value="${solicitud.pasajeros.infantes}"/>
                                </c:url>
                                <a class="boton secundario" href="${fn:escapeXml(sugeridaRegUrl)}"><c:out value="${etiquetasFechasRegreso[f.toString()]}"/></a>
                            </c:forEach>
                        </div>
                    </c:if>
                </c:when>
                <c:otherwise>
                    <c:if test="${not empty resultadoRegreso.mayorValor}">
                        <c:set var="mayorReg" value="${resultadoRegreso.mayorValor}"/>
                        <c:set var="motivoMayorReg" value="${motivosRegreso[mayorReg.id]}"/>
                        <article class="panel destacado">
                            <h3>Vuelo de mayor valor</h3>
                            <p>
                                <strong><c:out value="${mayorReg.numero}"/></strong> ·
                                <c:out value="${mayorReg.origen} → ${mayorReg.destino}"/> ·
                                <c:out value="${salidasRegreso[mayorReg.id]}"/> – <c:out value="${llegadasRegreso[mayorReg.id]}"/> ·
                                <c:out value="${mayorReg.asientosLibres}"/> libres ·
                                <strong><c:out value="${preciosRegreso[mayorReg.id]}"/></strong> por persona
                            </p>
                            <div class="acciones">
                                <c:choose>
                                    <c:when test="${empty motivoMayorReg}">
                                        <label class="opcion-inline"><input type="radio" name="regreso" value="${mayorReg.id}" checked> Elegir para carrito</label>
                                        <c:url var="mejorRegCompra" value="/compra">
                                            <c:param name="vuelo" value="${mayorReg.id}"/>
                                            <c:param name="origen" value="${mayorReg.origen}"/>
                                            <c:param name="destino" value="${mayorReg.destino}"/>
                                        </c:url>
                                        <a class="boton" href="${fn:escapeXml(mejorRegCompra)}">Reservar (1 asiento)</a>
                                    </c:when>
                                    <c:otherwise><span class="alerta error"><c:out value="${motivoMayorReg}"/></span></c:otherwise>
                                </c:choose>
                                <a href="${ctx}/conversion?importe=${mayorReg.valor}">Convertir</a>
                            </div>
                        </article>
                    </c:if>
                    <c:if test="${not empty resultadoRegreso.otros}">
                        <div class="tabla"><table>
                            <thead><tr><th scope="col">Vuelo</th><th scope="col">Ruta</th><th scope="col">Salida</th><th scope="col">Llegada</th><th scope="col">Libres</th><th scope="col">Valor (USD)</th><th scope="col">Estado</th><th scope="col">Acción</th></tr></thead>
                            <tbody>
                            <c:forEach items="${resultadoRegreso.otros}" var="vuelo">
                                <c:set var="motivo" value="${motivosRegreso[vuelo.id]}"/>
                                <c:url var="enlace" value="/compra">
                                    <c:param name="vuelo" value="${vuelo.id}"/>
                                    <c:param name="origen" value="${vuelo.origen}"/>
                                    <c:param name="destino" value="${vuelo.destino}"/>
                                </c:url>
                                <tr>
                                    <td><c:out value="${vuelo.numero}"/></td>
                                    <td><c:out value="${nombresCiudades[vuelo.origen]} (${vuelo.origen}) → ${nombresCiudades[vuelo.destino]} (${vuelo.destino})"/></td>
                                    <td><c:out value="${salidasRegreso[vuelo.id]}"/></td>
                                    <td><c:out value="${llegadasRegreso[vuelo.id]}"/></td>
                                    <td><c:out value="${vuelo.asientosLibres}"/></td>
                                    <td><c:out value="${preciosRegreso[vuelo.id]}"/> <a href="${ctx}/conversion?importe=${vuelo.valor}">Convertir</a></td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${vuelo.agotado()}">Agotado</c:when>
                                            <c:when test="${not empty motivo}"><c:out value="${motivo}"/></c:when>
                                            <c:otherwise><strong>Disponible</strong></c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${empty motivo}">
                                                <label class="opcion-inline"><input type="radio" name="regreso" value="${vuelo.id}" ${empty resultadoRegreso.mayorValor ? 'checked' : ''}> Carrito</label>
                                                <a href="${fn:escapeXml(enlace)}">1 asiento</a>
                                            </c:when>
                                            <c:otherwise>—</c:otherwise>
                                        </c:choose>
                                    </td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table></div>
                    </c:if>
                </c:otherwise>
            </c:choose>
        </section>
    </c:if>
    <c:if test="${not empty resultadoIda and not resultadoIda.sinVuelos() and (not solicitud.idaYRegreso() or (not empty resultadoRegreso and not resultadoRegreso.sinVuelos()))}">
        <div class="panel acciones">
            <button type="submit">Continuar con el carrito (${solicitud.pasajeros.total()} ${solicitud.pasajeros.total() eq 1 ? 'pasajero' : 'pasajeros'})</button>
        </div>
    </c:if>
    </form>
</c:if>

<c:if test="${empty param.buscar}">
    <c:if test="${empty vuelos and empty error}">
        <p class="panel">No hay vuelos registrados</p>
    </c:if>
    <c:if test="${not empty vuelos}">
        <section class="panel">
            <h2>Todos los vuelos</h2>
            <div class="tabla"><table>
                <thead><tr><th scope="col">Vuelo</th><th scope="col">Ruta</th><th scope="col">Salida</th><th scope="col">Llegada</th><th scope="col">Valor (USD)</th><th scope="col">Estado</th><th scope="col">Reserva</th></tr></thead>
                <tbody>
                <c:forEach items="${vuelos}" var="vuelo">
                    <c:url var="enlace" value="/compra">
                        <c:param name="vuelo" value="${vuelo.idVuelo}"/>
                        <c:param name="origen" value="${vuelo.ciudadOrigen}"/>
                        <c:param name="destino" value="${vuelo.ciudadDestino}"/>
                    </c:url>
                    <tr>
                        <td><c:out value="${vuelo.numeroVuelo}"/></td>
                        <td><c:out value="${nombresCiudades[vuelo.ciudadOrigen]} (${vuelo.ciudadOrigen}) → ${nombresCiudades[vuelo.ciudadDestino]} (${vuelo.ciudadDestino})"/></td>
                        <td><c:out value="${fn:replace(vuelo.horaSalida, 'T', ' ')}"/></td>
                        <td><c:out value="${fn:replace(vuelo.horaLlegada, 'T', ' ')}"/></td>
                        <td>${vuelo.valor} <a href="${ctx}/conversion?importe=${vuelo.valor}">Convertir</a></td>
                        <td>
                            <c:choose>
                                <c:when test="${vuelo.situacion eq 'DISPONIBLE'}"><strong>Disponible</strong></c:when>
                                <c:when test="${vuelo.situacion eq 'VENCIDO'}">Vencido</c:when>
                                <c:when test="${vuelo.situacion eq 'AGOTADO'}">Agotado</c:when>
                                <c:otherwise>No disponible</c:otherwise>
                            </c:choose>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${vuelo.situacion eq 'DISPONIBLE'}"><a href="${fn:escapeXml(enlace)}">Reservar</a></c:when>
                                <c:otherwise>—</c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table></div>
        </section>
    </c:if>
</c:if>
<%@ include file="partials/pie.jspf" %>
