package ec.edu.monster.servicios;

import ec.edu.monster.modelos.data.Avion;
import ec.edu.monster.modelos.data.PasajeroCarrito;
import ec.edu.monster.modelos.dto.AsientoDTO;
import ec.edu.monster.modelos.dto.AsignacionAsientoDTO;
import ec.edu.monster.modelos.dto.SugerenciaDTO;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

// revisado y aprobado por Marcos Escobar
// Sugiere asientos para los pasajeros de un carrito en un vuelo. Busca primero un bloque continuo en
// una fila, luego bloques continuos en dos o tres filas seguidas y, si no hay, reparte al grupo en los
// mejores asientos libres con un aviso. Dentro de cada etapa gana la opción de menor puntaje:
// 10 por fila de distancia al centro de las alas, 1000 por fila saltada, 300 por asiento vacío entre
// el grupo, 40 por pareja separada por el pasillo, 200 por niño sin un adulto al lado y -5 si el
// primer niño va en ventana. Un niño o un adulto con infante no se sienta en fila de emergencia.
// Los empates se resuelven por la lista de asientos en orden de fila y letra.
public final class SugerenciaService {
    private static final Comparator<Puesto> POR_FILA_Y_LETRA =
            Comparator.comparingInt(Puesto::fila).thenComparingInt(Puesto::columna);

    private SugerenciaService() {
    }

    // revisado y aprobado por Marcos Escobar
    public static SugerenciaDTO sugerir(Avion avion, List<AsientoDTO> mapa, List<PasajeroCarrito> pasajeros,
            boolean incluirPreferente) {
        List<PasajeroCarrito> sentados = pasajeros.stream().filter(PasajeroCarrito::llevaAsiento)
                .sorted(Comparator.comparingInt(PasajeroCarrito::numero)).toList();
        if (sentados.isEmpty()) {
            throw new ErrorNegocio("Registre los pasajeros del carrito");
        }
        Set<Integer> conInfante = new HashSet<>();
        for (PasajeroCarrito pasajero : pasajeros) {
            if (pasajero.acompanante() != null) {
                conInfante.add(pasajero.acompanante());
            }
        }
        Grupo grupo = new Grupo(sentados.size(),
                (int) sentados.stream().filter(p -> "NINO".equals(p.tipoPasajero())).count(),
                (int) sentados.stream().filter(p -> conInfante.contains(p.numero())).count());

        List<Puesto> libres = new ArrayList<>();
        for (AsientoDTO asiento : mapa) {
            if ("LIBRE".equals(asiento.estado) || "MIO".equals(asiento.estado)) {
                char letra = asiento.letra.charAt(0);
                libres.add(new Puesto(asiento.codigo, asiento.fila, avion.columna(letra), asiento.salidaEmergencia,
                        "PREFERENTE".equals(asiento.clase), avion.ventana(letra)));
            }
        }

        // Los asientos preferentes solo se sugieren si el cliente los pide o si sin ellos no alcanza.
        Opcion opcion = null;
        if (!incluirPreferente) {
            opcion = buscar(avion, libres.stream().filter(p -> !p.preferente()).toList(), grupo);
        }
        if (opcion == null) {
            opcion = buscar(avion, libres, grupo);
        }
        if (opcion == null) {
            throw new ErrorNegocio("No hay asientos suficientes en este vuelo");
        }
        return armar(opcion, sentados, conInfante);
    }

    // revisado y aprobado por Marcos Escobar
    private static Opcion buscar(Avion avion, List<Puesto> libres, Grupo grupo) {
        if (libres.size() < grupo.total()) {
            return null;
        }
        TreeMap<Integer, List<Puesto>> porFila = new TreeMap<>();
        for (Puesto puesto : libres) {
            porFila.computeIfAbsent(puesto.fila(), f -> new ArrayList<>()).add(puesto);
        }
        porFila.values().forEach(fila -> fila.sort(POR_FILA_Y_LETRA));

        Evaluador evaluador = new Evaluador(avion, grupo);
        for (int cantidadFilas = 1; cantidadFilas <= 3; cantidadFilas++) {
            for (int inicio : porFila.keySet()) {
                List<List<Puesto>> filas = new ArrayList<>();
                for (int fila = inicio; fila < inicio + cantidadFilas && porFila.containsKey(fila); fila++) {
                    filas.add(porFila.get(fila));
                }
                if (filas.size() == cantidadFilas) {
                    combinar(filas, 0, grupo.total(), new ArrayList<>(), evaluador);
                }
            }
            if (evaluador.mejor != null) {
                return evaluador.mejor.juntos(true);
            }
        }
        return disperso(libres, evaluador, grupo);
    }

    // revisado y aprobado por Marcos Escobar
    // Cada fila del rango aporta un bloque continuo de al menos un asiento.
    private static void combinar(List<List<Puesto>> filas, int indice, int restantes, List<Puesto> elegidos,
            Evaluador evaluador) {
        if (indice == filas.size()) {
            if (restantes == 0) {
                evaluador.evaluar(elegidos);
            }
            return;
        }
        int filasDespues = filas.size() - indice - 1;
        List<Puesto> fila = filas.get(indice);
        for (int tamano = 1; tamano <= Math.min(fila.size(), restantes - filasDespues); tamano++) {
            if (filasDespues == 0 && tamano != restantes) {
                continue;
            }
            for (int inicio = 0; inicio + tamano <= fila.size(); inicio++) {
                if (fila.get(inicio + tamano - 1).columna() - fila.get(inicio).columna() != tamano - 1) {
                    continue;
                }
                int antes = elegidos.size();
                elegidos.addAll(fila.subList(inicio, inicio + tamano));
                combinar(filas, indice + 1, restantes - tamano, elegidos, evaluador);
                elegidos.subList(antes, elegidos.size()).clear();
            }
        }
    }

    // revisado y aprobado por Marcos Escobar
    // Sin bloques juntos: toma los asientos más cercanos al centro y cambia los de emergencia por otros
    // cuando hacen falta asientos para niños o adultos con infante.
    private static Opcion disperso(List<Puesto> libres, Evaluador evaluador, Grupo grupo) {
        int centro = evaluador.dobleCentro;
        List<Puesto> orden = new ArrayList<>(libres);
        orden.sort(Comparator.comparingInt((Puesto p) -> Math.abs(2 * p.fila() - centro)).thenComparing(POR_FILA_Y_LETRA));

        List<Puesto> elegidos = new ArrayList<>(orden.subList(0, grupo.total()));
        int necesarios = grupo.ninos() + grupo.adultosConInfante();
        int siguiente = grupo.total();
        while (elegidos.stream().filter(p -> !p.emergencia()).count() < necesarios) {
            while (siguiente < orden.size() && orden.get(siguiente).emergencia()) {
                siguiente++;
            }
            if (siguiente == orden.size()) {
                return null;
            }
            for (int i = elegidos.size() - 1; i >= 0; i--) {
                if (elegidos.get(i).emergencia()) {
                    elegidos.remove(i);
                    break;
                }
            }
            elegidos.add(orden.get(siguiente++));
        }
        evaluador.evaluar(elegidos);
        return evaluador.mejor;
    }

    // revisado y aprobado por Marcos Escobar
    // El primer niño va en la ventana si su bloque la tiene, los adultos con infante en asientos que no
    // son de emergencia y los demás adultos en el resto, en orden de número de pasajero.
    private static SugerenciaDTO armar(Opcion opcion, List<PasajeroCarrito> sentados, Set<Integer> conInfante) {
        List<Puesto> asientos = opcion.asientos();
        List<Integer> indicesNinos = new ArrayList<>(opcion.ninos());
        indicesNinos.sort(null);
        for (int i = 0; i < indicesNinos.size(); i++) {
            if (asientos.get(indicesNinos.get(i)).ventana()) {
                indicesNinos.add(0, indicesNinos.remove(i));
                break;
            }
        }
        List<Integer> resto = new ArrayList<>();
        for (int i = 0; i < asientos.size(); i++) {
            if (!opcion.ninos().contains(i)) {
                resto.add(i);
            }
        }

        String[] codigos = new String[sentados.size()];
        int nino = 0;
        for (int i = 0; i < sentados.size(); i++) {
            if ("NINO".equals(sentados.get(i).tipoPasajero())) {
                codigos[i] = asientos.get(indicesNinos.get(nino++)).codigo();
            }
        }
        for (int i = 0; i < sentados.size(); i++) {
            if (codigos[i] == null && conInfante.contains(sentados.get(i).numero())) {
                Integer indice = resto.stream().filter(r -> !asientos.get(r).emergencia()).findFirst().orElseThrow();
                resto.remove(indice);
                codigos[i] = asientos.get(indice).codigo();
            }
        }
        for (int i = 0; i < sentados.size(); i++) {
            if (codigos[i] == null) {
                codigos[i] = asientos.get(resto.remove(0)).codigo();
            }
        }

        SugerenciaDTO sugerencia = new SugerenciaDTO();
        for (int i = 0; i < sentados.size(); i++) {
            AsignacionAsientoDTO asignacion = new AsignacionAsientoDTO();
            asignacion.numeroPasajero = sentados.get(i).numero();
            asignacion.codigoAsiento = codigos[i];
            sugerencia.asignaciones.add(asignacion);
        }
        sugerencia.juntos = opcion.juntos();
        if (!opcion.juntos()) {
            sugerencia.aviso = "No hay " + sentados.size() + " asientos juntos; le sugerimos la mejor ubicación disponible";
        }
        return sugerencia;
    }

    private record Grupo(int total, int ninos, int adultosConInfante) {
    }

    private record Puesto(String codigo, int fila, int columna, boolean emergencia, boolean preferente,
            boolean ventana) {
    }

    private record Opcion(List<Puesto> asientos, Set<Integer> ninos, int puntaje, boolean juntos) {
        Opcion juntos(boolean valor) {
            return new Opcion(asientos, ninos, puntaje, valor);
        }
    }

    // revisado y aprobado por Marcos Escobar
    private static final class Evaluador {
        private final Grupo grupo;
        private final int dobleCentro;
        private final int pasillo;
        private Opcion mejor;

        Evaluador(Avion avion, Grupo grupo) {
            this.grupo = grupo;
            this.dobleCentro = avion.filaAlaInicio() + avion.filaAlaFin();
            this.pasillo = avion.letras().length() / 2 - 1;
        }

        void evaluar(List<Puesto> elegidos) {
            List<Puesto> asientos = new ArrayList<>(elegidos);
            asientos.sort(POR_FILA_Y_LETRA);

            int puntaje = 0;
            int filasDistintas = 0;
            for (int i = 0; i < asientos.size(); i++) {
                Puesto actual = asientos.get(i);
                puntaje += 5 * Math.abs(2 * actual.fila() - dobleCentro);
                if (i == 0 || asientos.get(i - 1).fila() != actual.fila()) {
                    filasDistintas++;
                    int fin = i;
                    while (fin + 1 < asientos.size() && asientos.get(fin + 1).fila() == actual.fila()) {
                        fin++;
                    }
                    int ancho = asientos.get(fin).columna() - actual.columna() + 1;
                    puntaje += 300 * (ancho - (fin - i + 1));
                } else if (cruzaPasillo(asientos.get(i - 1), actual)) {
                    puntaje += 40;
                }
            }
            int filasCubiertas = asientos.get(asientos.size() - 1).fila() - asientos.get(0).fila() + 1;
            puntaje += 1000 * (filasCubiertas - filasDistintas);
            if (mejor != null && puntaje - 5 > mejor.puntaje()) {
                return;
            }

            int sinEmergencia = (int) asientos.stream().filter(p -> !p.emergencia()).count();
            if (grupo.ninos() == 0) {
                if (sinEmergencia >= grupo.adultosConInfante()) {
                    considerar(new Opcion(asientos, Set.of(), puntaje, false));
                }
                return;
            }
            if (sinEmergencia < grupo.ninos() + grupo.adultosConInfante()) {
                return;
            }
            elegirNinos(asientos, 0, new ArrayList<>(), puntaje);
        }

        private void elegirNinos(List<Puesto> asientos, int desde, List<Integer> ninos, int base) {
            if (ninos.size() == grupo.ninos()) {
                Set<Integer> conjunto = Set.copyOf(ninos);
                int puntaje = base;
                boolean ventana = false;
                for (int indice : ninos) {
                    if (!tieneAdultoAlLado(asientos, indice, conjunto)) {
                        puntaje += 200;
                    }
                    ventana |= asientos.get(indice).ventana();
                }
                considerar(new Opcion(asientos, conjunto, ventana ? puntaje - 5 : puntaje, false));
                return;
            }
            for (int i = desde; i <= asientos.size() - (grupo.ninos() - ninos.size()); i++) {
                if (!asientos.get(i).emergencia()) {
                    ninos.add(i);
                    elegirNinos(asientos, i + 1, ninos, base);
                    ninos.remove(ninos.size() - 1);
                }
            }
        }

        private boolean tieneAdultoAlLado(List<Puesto> asientos, int indice, Set<Integer> ninos) {
            Puesto nino = asientos.get(indice);
            for (int i = 0; i < asientos.size(); i++) {
                Puesto otro = asientos.get(i);
                if (!ninos.contains(i) && otro.fila() == nino.fila() && Math.abs(otro.columna() - nino.columna()) == 1) {
                    Puesto izquierda = otro.columna() < nino.columna() ? otro : nino;
                    if (!cruzaPasillo(izquierda, izquierda == otro ? nino : otro)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private boolean cruzaPasillo(Puesto izquierda, Puesto derecha) {
            return izquierda.columna() == pasillo && derecha.columna() == pasillo + 1;
        }

        private void considerar(Opcion opcion) {
            if (mejor == null || opcion.puntaje() < mejor.puntaje()
                    || opcion.puntaje() == mejor.puntaje() && comparar(opcion.asientos(), mejor.asientos()) < 0) {
                mejor = opcion;
            }
        }

        private static int comparar(List<Puesto> uno, List<Puesto> otro) {
            for (int i = 0; i < Math.min(uno.size(), otro.size()); i++) {
                int diferencia = POR_FILA_Y_LETRA.compare(uno.get(i), otro.get(i));
                if (diferencia != 0) {
                    return diferencia;
                }
            }
            return Integer.compare(uno.size(), otro.size());
        }
    }
}
