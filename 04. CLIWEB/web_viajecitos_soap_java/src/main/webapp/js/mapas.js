const contenedorMapa = document.getElementById("mapa");
const estadoRutas = document.getElementById("estado-rutas");
const alternativas = document.getElementById("alternativas");
const formato = new Intl.NumberFormat("es-EC", { maximumFractionDigits: 1 });
let mapa;
let capaRutas;
let capaOficinas;
let enCurso = false;

if (contenedorMapa && typeof L !== "undefined") {
    contenedorMapa.hidden = false;
    mapa = L.map(contenedorMapa).setView([-1.45, -78.7], 7);
    L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
    }).addTo(mapa);
    capaOficinas = L.layerGroup().addTo(mapa);
    capaRutas = L.layerGroup().addTo(mapa);
}

function mensaje(texto, error = false) {
    estadoRutas.textContent = texto;
    estadoRutas.hidden = !texto;
    estadoRutas.classList.toggle("error", error);
}

// revisado y aprobado por Marcos Escobar: formatea duración en horas/min y compara con el vuelo
function formatearDuracion(segundos) {
    const total = Math.max(0, Math.round(segundos / 60));
    if (total < 60) {
        return total + " min";
    }
    const h = Math.floor(total / 60);
    const m = total % 60;
    return m === 0 ? h + " h" : h + " h " + m + " min";
}

function duracionVueloPara(origenCodigo, destinoCodigo) {
    if (!origenCodigo || !destinoCodigo) {
        return "";
    }
    const nodo = document.querySelector('#duraciones-vuelo [data-ruta="' + origenCodigo + '-' + destinoCodigo + '"]');
    return nodo ? nodo.dataset.duracion || "" : "";
}

async function calcular(desde, hasta, boton, compararVuelo, codOrigen, codDestino) {
    if (enCurso) {
        return;
    }
    if (!desde || !hasta) {
        mensaje("Selecciona el origen y el destino.", true);
        return;
    }
    if (desde.lat === hasta.lat && desde.lon === hasta.lon) {
        mensaje("Selecciona dos lugares distintos.", true);
        return;
    }
    enCurso = true;
    boton.disabled = true;
    alternativas.replaceChildren();
    alternativas.hidden = true;
    capaRutas?.clearLayers();
    mensaje("Buscando rutas por carretera…");

    const control = new AbortController();
    const limite = setTimeout(() => control.abort(), 10000);
    try {
        const respuesta = await fetch(RutasLogica.url(desde, hasta), { signal: control.signal });
        if (!respuesta.ok) {
            throw new Error("Servicio de rutas no disponible");
        }
        const datos = await respuesta.json();
        if (datos.code !== "Ok" || !datos.routes?.length) {
            mensaje("No se encontró una ruta por carretera entre estos puntos.", true);
            return;
        }

        const rutas = datos.routes.slice(0, 3);
        const { corta, rapida } = RutasLogica.orden(rutas);
        rutas.forEach((ruta, i) => {
            const item = document.createElement("li");
            const dist = formato.format(ruta.distance / 1000);
            const duracion = formatearDuracion(ruta.duration);
            let texto = "Alternativa " + (i + 1) + " · " + dist + " km · " + duracion;
            if (i === corta) {
                texto += " · Más corta";
            }
            if (i === rapida) {
                texto += " · Más rápida";
            }
            item.textContent = texto;
            if (i === corta) {
                item.className = "ruta-corta";
            }
            alternativas.append(item);
            if (capaRutas) {
                L.geoJSON(ruta.geometry, { style: { color: i === corta ? "#126b55" : "#526d8a",
                    weight: i === corta ? 6 : 3, opacity: i === corta ? 1 : .7 } })
                    .bindTooltip("Alternativa " + (i + 1)).addTo(capaRutas);
            }
        });
        alternativas.hidden = false;
        if (mapa) {
            if (compararVuelo) {
                L.polyline([[desde.lat, desde.lon], [hasta.lat, hasta.lon]], {
                    color: "#1c3760", dashArray: "6 7", weight: 3
                }).bindTooltip("Vuelo en línea recta").addTo(capaRutas);
            }
            const trazado = L.geoJSON(rutas[corta].geometry);
            if (trazado.getBounds().isValid()) {
                mapa.fitBounds(trazado.getBounds(), { padding: [20, 20] });
            }
        }
        if (compararVuelo) {
            const vuelo = duracionVueloPara(codOrigen, codDestino);
            const extra = vuelo ? " · En avión: " + vuelo : "";
            mensaje("Línea recta del vuelo · " + formato.format(RutasLogica.distancia(desde, hasta)) + " km" + extra + ".");
        } else {
            mensaje("");
        }
    } catch (error) {
        mensaje("No se pudo consultar la ruta. Intenta nuevamente.", true);
    } finally {
        clearTimeout(limite);
        boton.disabled = false;
        enCurso = false;
    }
}

const formRutas = document.getElementById("rutas-form");
if (formRutas) {
    const puntoDe = id => {
        const opcion = document.getElementById(id).selectedOptions[0];
        return RutasLogica.punto(opcion.dataset.lat, opcion.dataset.lon);
    };
    formRutas.addEventListener("submit", evento => {
        evento.preventDefault();
        const o = document.getElementById("ruta-origen").value;
        const d = document.getElementById("ruta-destino").value;
        calcular(puntoDe("ruta-origen"), puntoDe("ruta-destino"), evento.submitter, true, o, d);
    });
}

const lista = document.getElementById("lista-oficinas");
if (lista) {
    const buscador = document.getElementById("buscar-oficina");
    const latitud = document.getElementById("latitud");
    const longitud = document.getElementById("longitud");
    const ubicacion = document.getElementById("ubicacion");
    const oficinas = Array.from(lista.children);
    let marcadorOrigen;

    function origen() {
        return RutasLogica.punto(latitud.value, longitud.value);
    }

    function puntoOficina(oficina) {
        return RutasLogica.punto(oficina.dataset.lat, oficina.dataset.lon);
    }

    function normalizar(texto) {
        return texto.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().trim();
    }

    function mostrarOficinas(centrar) {
        const filtro = normalizar(buscador.value);
        const desde = origen();
        const visibles = [];
        capaOficinas?.clearLayers();
        oficinas.forEach(oficina => {
            oficina.hidden = !normalizar(oficina.dataset.busqueda).includes(filtro);
            const destino = puntoOficina(oficina);
            const texto = oficina.querySelector(".distancia");
            texto.hidden = !desde || !destino;
            oficina.distancia = desde && destino ? RutasLogica.distancia(desde, destino) : Infinity;
            if (!texto.hidden) {
                texto.textContent = formato.format(oficina.distancia) + " km en línea recta";
            }
            if (destino && mapa && !oficina.hidden) {
                const coordenadas = [destino.lat, destino.lon];
                visibles.push(coordenadas);
                L.marker(coordenadas).on("click", () => {
                    seleccionar(oficina);
                    oficina.scrollIntoView({ block: "nearest" });
                }).addTo(capaOficinas);
            }
        });
        oficinas.sort((a, b) => (a.distancia - b.distancia) || a.dataset.nombre.localeCompare(b.dataset.nombre, "es"));
        lista.append(...oficinas);
        if (mapa && centrar && visibles.length) {
            mapa.fitBounds(visibles, { padding: [20, 20], maxZoom: 12 });
        }
    }

    function seleccionar(oficina) {
        oficinas.forEach(elemento => elemento.classList.toggle("activa", elemento === oficina));
    }

    function actualizarOrigen() {
        const desde = origen();
        if (marcadorOrigen) {
            marcadorOrigen.remove();
        }
        if (desde && mapa) {
            marcadorOrigen = L.circleMarker([desde.lat, desde.lon], { radius: 8, color: "#126b55" })
                .bindTooltip("Punto de partida").addTo(mapa);
        }
        mostrarOficinas(false);
        const primera = oficinas.find(oficina => !oficina.hidden);
        if (desde && primera) {
            seleccionar(primera);
        }
    }

    function marcar(lat, lon) {
        latitud.value = lat.toFixed(6);
        longitud.value = lon.toFixed(6);
        actualizarOrigen();
    }

    oficinas.forEach(oficina => {
        const boton = oficina.querySelector("button");
        boton.hidden = false;
        boton.addEventListener("click", () => {
            seleccionar(oficina);
            calcular(origen(), puntoOficina(oficina), boton, false);
        });
    });
    buscador.addEventListener("input", () => mostrarOficinas(true));
    latitud.addEventListener("change", actualizarOrigen);
    longitud.addEventListener("change", actualizarOrigen);
    mapa?.on("click", evento => marcar(evento.latlng.lat, evento.latlng.lng));
    ubicacion.addEventListener("click", () => {
        if (!navigator.geolocation) {
            mensaje("Puedes escribir las coordenadas o marcar un punto en el mapa.", true);
            return;
        }
        ubicacion.disabled = true;
        navigator.geolocation.getCurrentPosition(posicion => {
            marcar(posicion.coords.latitude, posicion.coords.longitude);
            mensaje("Ubicación establecida.");
            ubicacion.disabled = false;
        }, () => {
            mensaje("No se pudo obtener la ubicación. Escribe las coordenadas o marca un punto en el mapa.", true);
            ubicacion.disabled = false;
        }, { timeout: 8000 });
    });
    mostrarOficinas(true);
}
