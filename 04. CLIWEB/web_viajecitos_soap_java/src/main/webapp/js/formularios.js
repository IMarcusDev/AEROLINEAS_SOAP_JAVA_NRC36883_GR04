document.querySelectorAll("form[data-envio]").forEach(formulario => {
    formulario.addEventListener("submit", evento => {
        if (formulario.dataset.enviando) {
            evento.preventDefault();
            return;
        }
        formulario.dataset.enviando = "1";
        if (evento.submitter) {
            const boton = evento.submitter;
            boton.dataset.bloqueado = "1";
            // revisado y aprobado por Marcos Escobar: pospone disabled para que el navegador envíe name=value del botón
            window.setTimeout(() => { boton.disabled = true; }, 0);
        }
    });
});

window.addEventListener("pageshow", () => {
    document.querySelectorAll("form[data-enviando]").forEach(formulario => delete formulario.dataset.enviando);
    document.querySelectorAll("[data-bloqueado]").forEach(boton => {
        boton.disabled = false;
        delete boton.dataset.bloqueado;
    });
});

const campoRegreso = document.getElementById("campo-regreso");
const radiosTipo = document.querySelectorAll('input[name="tipo"]');
if (campoRegreso && radiosTipo.length > 0) {
    const inputRegreso = campoRegreso.querySelector("input");
    const actualizarTipo = () => {
        const seleccionado = document.querySelector('input[name="tipo"]:checked');
        const idaVuelta = seleccionado && seleccionado.value === "IDA_VUELTA";
        campoRegreso.hidden = !idaVuelta;
        if (inputRegreso) {
            inputRegreso.disabled = !idaVuelta;
        }
    };
    radiosTipo.forEach(radio => radio.addEventListener("change", actualizarTipo));
    actualizarTipo();
}

const formaPago = document.getElementById("forma-pago");
if (formaPago) {
    const campo = document.getElementById("campo-plazo");
    const plazo = campo.querySelector("input");
    const campoMetodo = document.getElementById("campo-metodo-contado");
    const metodo = document.getElementById("metodo-contado");
    const pagar = document.getElementById("boton-pago");
    const actualizar = () => {
        const credito = formaPago.value === "CREDITO";
        campo.hidden = !credito;
        plazo.disabled = !credito;
        plazo.required = credito;
        if (metodo && campoMetodo && pagar) {
            campoMetodo.hidden = credito;
            metodo.disabled = credito;
            pagar.textContent = !credito && metodo.value === "DEUNA"
                ? "Generar QR de pago" : pagar.dataset.etiquetaPagar;
        }
    };
    formaPago.addEventListener("change", actualizar);
    metodo?.addEventListener("change", actualizar);
    actualizar();
}

document.getElementById("imprimir")?.addEventListener("click", () => window.print());

const compartir = document.getElementById("compartir");
if (compartir && navigator.share) {
    compartir.hidden = false;
    compartir.addEventListener("click", async () => {
        try {
            const titulo = document.querySelector("main h1").innerText;
            const datos = document.querySelector(".datos").innerText;
            const codigo = document.querySelector(".codigo").innerText;
            await navigator.share({ title: titulo, text: [titulo, datos, codigo].join("\n") });
        } catch (error) {
            if (error.name !== "AbortError") {
                const estado = document.getElementById("estado-compartir");
                estado.textContent = "No se pudo compartir. Puedes imprimir o guardar el PDF.";
                estado.hidden = false;
            }
        }
    });
}
