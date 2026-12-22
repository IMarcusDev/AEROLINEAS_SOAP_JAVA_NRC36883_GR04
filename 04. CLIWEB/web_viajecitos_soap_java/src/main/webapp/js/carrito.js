// revisado y aprobado por Marcos Escobar
// Cuenta regresiva de la reserva, revelación de «Extender» en los últimos 3 min y selección en el mapa de cabina.
(() => {
    const pagoQr = document.getElementById("pago-qr");
    if (pagoQr) {
        const estado = document.getElementById("estado-pago-qr");
        const consultar = async () => {
            try {
                const respuesta = await fetch(pagoQr.dataset.estadoUrl, { cache: "no-store" });
                if (respuesta.redirected) {
                    window.location.assign(respuesta.url);
                    return;
                }
                if (respuesta.status === 204) {
                    estado.textContent = "Esperando confirmación…";
                } else if (respuesta.ok) {
                    window.location.assign(await respuesta.text());
                    return;
                } else if (respuesta.status === 401) {
                    estado.textContent = "Inicia sesión nuevamente para consultar el pago.";
                    return;
                } else {
                    estado.textContent = await respuesta.text();
                    if (respuesta.status === 409) {
                        return;
                    }
                }
            } catch {
                estado.textContent = "No se pudo consultar el pago. Reintentando…";
            }
            window.setTimeout(consultar, 2500);
        };
        consultar();
    }

    const barra = document.getElementById("cuenta-regresiva");
    if (barra) {
        let segundos = Number(barra.dataset.segundos || "0");
        const extendido = barra.dataset.extendido === "true";
        const reloj = document.getElementById("reloj-carrito");
        const formExtender = document.getElementById("form-extender");
        const mensajeVencido = document.getElementById("mensaje-vencimiento");

        const formatear = s => {
            const limpio = Math.max(0, s);
            const m = String(Math.floor(limpio / 60)).padStart(2, "0");
            const r = String(limpio % 60).padStart(2, "0");
            return `${m}:${r}`;
        };

        const pintar = () => {
            if (reloj) {
                reloj.textContent = formatear(segundos);
            }
            barra.classList.toggle("alerta-tiempo", segundos > 0 && segundos <= 60);
            if (formExtender && !extendido && segundos > 0 && segundos <= 180) {
                formExtender.hidden = false;
            }
            if (segundos <= 0) {
                if (formExtender) {
                    formExtender.hidden = true;
                }
                if (mensajeVencido) {
                    mensajeVencido.hidden = false;
                }
            }
        };

        pintar();
        const intervalo = window.setInterval(() => {
            segundos -= 1;
            pintar();
            if (segundos <= 0) {
                window.clearInterval(intervalo);
            }
        }, 1000);
    }

    const checkTitular = document.getElementById("check-titular-0");
    if (checkTitular) {
        const campos = document.querySelectorAll('[data-titular-opcional="1"]');
        const actualizarTitular = () => {
            const activo = checkTitular.checked;
            campos.forEach(campo => {
                campo.disabled = activo;
            });
        };
        checkTitular.addEventListener("change", actualizarTitular);
        actualizarTitular();
    }

    const chips = Array.from(document.querySelectorAll("[data-chip-pasajero]"));
    const butacas = Array.from(document.querySelectorAll("button.butaca[data-asiento]"));
    if (chips.length > 0 && butacas.length > 0) {
        let activo = chips[0].dataset.chipPasajero;

        const seleccionarChip = numero => {
            activo = numero;
            chips.forEach(chip => chip.classList.toggle("activo", chip.dataset.chipPasajero === numero));
        };

        const refrescarMapa = () => {
            const asignados = new Map();
            chips.forEach(chip => {
                const num = chip.dataset.chipPasajero;
                const input = document.getElementById(`input-asiento-${num}`);
                const etiqueta = document.querySelector(`[data-etiqueta-asiento="${num}"]`);
                const codigo = input ? input.value.trim().toUpperCase() : "";
                if (codigo) {
                    asignados.set(codigo, num);
                }
                if (etiqueta) {
                    etiqueta.textContent = codigo || "Sin asignar";
                }
            });

            butacas.forEach(btn => {
                if (btn.disabled) {
                    return;
                }
                const codigo = btn.dataset.asiento;
                const num = asignados.get(codigo) || "";
                const marca = btn.querySelector(".butaca-pasajero");
                if (marca) {
                    marca.textContent = num;
                }
                btn.classList.toggle("seleccionado", Boolean(num));
                if (num) {
                    btn.classList.remove("libre", "preferente");
                } else {
                    const pref = btn.dataset.preferente === "true";
                    btn.classList.toggle("preferente", pref);
                    btn.classList.toggle("libre", !pref);
                }
            });
        };

        chips.forEach(chip => {
            chip.addEventListener("click", () => seleccionarChip(chip.dataset.chipPasajero));
            const input = document.getElementById(`input-asiento-${chip.dataset.chipPasajero}`);
            if (input) {
                input.addEventListener("input", refrescarMapa);
            }
        });

        butacas.forEach(btn => {
            if (btn.disabled) {
                return;
            }
            btn.addEventListener("click", () => {
                const codigo = btn.dataset.asiento;
                // Si el asiento ya lo tenía otro pasajero del carrito, se libera para reasignarlo.
                chips.forEach(chip => {
                    const num = chip.dataset.chipPasajero;
                    const input = document.getElementById(`input-asiento-${num}`);
                    if (input && input.value.trim().toUpperCase() === codigo && num !== activo) {
                        input.value = "";
                    }
                });
                const inputActivo = document.getElementById(`input-asiento-${activo}`);
                if (inputActivo) {
                    inputActivo.value = codigo;
                }
                refrescarMapa();
                const siguiente = chips.find(chip => {
                    const input = document.getElementById(`input-asiento-${chip.dataset.chipPasajero}`);
                    return !input || !input.value.trim();
                });
                if (siguiente) {
                    seleccionarChip(siguiente.dataset.chipPasajero);
                }
            });
        });

        refrescarMapa();
    }
})();
