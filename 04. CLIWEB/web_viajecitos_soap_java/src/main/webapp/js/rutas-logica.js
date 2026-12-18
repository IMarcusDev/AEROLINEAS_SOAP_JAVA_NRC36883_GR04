const RutasLogica = {
    orden(rutas) {
        let corta = 0;
        let rapida = 0;
        for (let i = 1; i < rutas.length; i++) {
            if (rutas[i].distance < rutas[corta].distance) {
                corta = i;
            }
            if (rutas[i].duration < rutas[rapida].duration) {
                rapida = i;
            }
        }
        return { corta, rapida };
    },

    distancia(desde, hasta) {
        const radianes = grados => grados * Math.PI / 180;
        const dLat = radianes(hasta.lat - desde.lat);
        const dLon = radianes(hasta.lon - desde.lon);
        const a = Math.sin(dLat / 2) ** 2
            + Math.cos(radianes(desde.lat)) * Math.cos(radianes(hasta.lat)) * Math.sin(dLon / 2) ** 2;
        return 6371 * 2 * Math.asin(Math.sqrt(Math.min(a, 1)));
    },

    punto(lat, lon) {
        if (lat == null || lon == null || String(lat).trim() === "" || String(lon).trim() === "") {
            return null;
        }
        const punto = { lat: Number(lat), lon: Number(lon) };
        return Number.isFinite(punto.lat) && Number.isFinite(punto.lon)
            && Math.abs(punto.lat) <= 90 && Math.abs(punto.lon) <= 180 ? punto : null;
    },

    url(desde, hasta) {
        return "https://router.project-osrm.org/route/v1/driving/"
            + desde.lon + "," + desde.lat + ";" + hasta.lon + "," + hasta.lat
            + "?alternatives=3&geometries=geojson&overview=full";
    }
};

if (typeof module !== "undefined") {
    module.exports = RutasLogica;
}
