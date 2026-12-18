const botonCamara = document.getElementById("camara");
if (botonCamara && typeof Html5QrcodeScanner !== "undefined" && navigator.mediaDevices?.getUserMedia) {
    const lector = document.getElementById("lector");
    const estado = document.getElementById("estado-camara");
    const codigo = document.getElementById("codigo");
    const formulario = document.getElementById("verificar-form");
    let escaner;
    let leido = false;
    botonCamara.hidden = false;
    botonCamara.addEventListener("click", async () => {
        if (escaner) {
            await escaner.clear();
            escaner = undefined;
            lector.hidden = true;
            botonCamara.textContent = "Escanear con cámara";
            return;
        }
        estado.hidden = true;
        lector.hidden = false;
        botonCamara.textContent = "Cerrar lector";
        escaner = new Html5QrcodeScanner("lector", { fps: 8, qrbox: 200, rememberLastUsedCamera: false }, false);
        escaner.render(async texto => {
            if (leido) {
                return;
            }
            if (!/^VIAJECITOS\|BOLETO\|[0-9a-f-]{36}$/.test(texto)) {
                estado.textContent = "El QR no corresponde a un boleto de Viajecitos.";
                estado.hidden = false;
                return;
            }
            leido = true;
            codigo.value = texto;
            try {
                await escaner.clear();
            } finally {
                formulario.requestSubmit();
            }
        });
    });
}
