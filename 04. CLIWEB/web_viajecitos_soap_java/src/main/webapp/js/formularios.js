document.querySelectorAll("form[data-envio]").forEach(formulario => {
    formulario.addEventListener("submit", evento => {
        if (formulario.dataset.enviando) {
            evento.preventDefault();
            return;
        }
        formulario.dataset.enviando = "1";
        if (evento.submitter) {
            evento.submitter.dataset.bloqueado = "1";
            evento.submitter.disabled = true;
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

const formaPago = document.getElementById("forma-pago");
if (formaPago) {
    const campo = document.getElementById("campo-plazo");
    const plazo = campo.querySelector("input");
    const actualizar = () => {
        const credito = formaPago.value === "CREDITO";
        campo.hidden = !credito;
        plazo.disabled = !credito;
        plazo.required = credito;
    };
    formaPago.addEventListener("change", actualizar);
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
