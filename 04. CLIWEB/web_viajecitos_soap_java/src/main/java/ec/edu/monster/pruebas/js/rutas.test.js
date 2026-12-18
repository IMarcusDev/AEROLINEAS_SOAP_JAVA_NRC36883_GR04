const { test } = require("node:test");
const assert = require("node:assert/strict");
const rutas = require("../../../../../../webapp/js/rutas-logica.js");

test("distingue la ruta más corta de la más rápida", () => {
    const opciones = [{ distance: 300, duration: 120 }, { distance: 250, duration: 135 }];
    assert.deepEqual(rutas.orden(opciones), { corta: 1, rapida: 0 });
});

test("los puntos vacíos y fuera de rango se rechazan", () => {
    assert.equal(rutas.punto("", -78.4), null);
    assert.equal(rutas.punto(-91, 180), null);
    assert.deepEqual(rutas.punto("0", "0"), { lat: 0, lon: 0 });
});

test("usa longitud y latitud en OSRM y solicita rutas alternativas", () => {
    const desde = rutas.punto(-0.18, -78.47);
    const hasta = rutas.punto(-2.17, -79.92);
    assert.match(rutas.url(desde, hasta), /-78\.47,-0\.18;-79\.92,-2\.17\?alternatives=3/);
    assert.ok(rutas.distancia(desde, hasta) > 250);
    assert.equal(rutas.distancia(desde, desde), 0);
});
