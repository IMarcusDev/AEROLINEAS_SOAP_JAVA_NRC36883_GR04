# revisado y aprobado por Marcos Escobar
"""Genera los scripts VBScript de PowerDesigner 16.5 de Viajecitos SA - Aerolíneas Cóndor.

Uso, desde la carpeta scripts/:
    python3 generador/generar.py                  # UTF-16 LE con BOM (por omisión)
    python3 generador/generar.py --codificacion cp1252
    python3 generador/generar.py --destino /otra/carpeta

Punto de extensión: cada renderizador es un módulo con una función generar() que devuelve
{ruta relativa a scripts/: texto VBScript}. Para agregar un tipo de diagrama se escribe un
módulo de datos (por ejemplo datos_actividad.py), un renderizador (render_actividad.py) que use
vbs_comun.script(), vbs_comun.apertura() y vbs_comun.cierre(), y se registra en RENDERIZADORES.
"""

import argparse
import sys
from pathlib import Path

CARPETA_GENERADOR = Path(__file__).resolve().parent
sys.path.insert(0, str(CARPETA_GENERADOR))

import importlib  # noqa: E402
from vbs_comun import escribir_vbs  # noqa: E402

CARPETA_SCRIPTS = CARPETA_GENERADOR.parent

# Cada tipo de diagrama vive en su propio módulo render_<tipo>.py con generar() -> {ruta: texto}.
# Se descubren solos por nombre, así que agregar un tipo no exige tocar este archivo. El sondeo va primero.
# Si un módulo usa API extra de PowerDesigner, la declara en API_EXTRA y CONSTANTES_EXTRA (conjuntos).
MODULOS = sorted((p.stem for p in CARPETA_GENERADOR.glob("render_*.py")),
                 key=lambda nombre: (nombre != "render_sondeo", nombre))
RENDERIZADORES = [importlib.import_module(nombre).generar for nombre in MODULOS]


def api_extra():
    """Miembros y constantes de PowerDesigner que declaran los módulos render_*.py además de L3."""
    miembros, constantes = set(), set()
    for nombre in MODULOS:
        modulo = importlib.import_module(nombre)
        miembros |= set(getattr(modulo, "API_EXTRA", set()))
        constantes |= set(getattr(modulo, "CONSTANTES_EXTRA", set()))
    return miembros, constantes



def generar_todo():
    """Devuelve {ruta relativa: texto} de todos los renderizadores, sin escribir nada."""
    archivos = {}
    for renderizador in RENDERIZADORES:
        for ruta, texto in renderizador().items():
            if ruta in archivos:
                raise ValueError("Dos renderizadores generan el mismo archivo: " + ruta)
            archivos[ruta] = texto
    return archivos


def escribir(destino, codificacion="utf-16"):
    archivos = generar_todo()
    for ruta, texto in archivos.items():
        escribir_vbs(Path(destino) / ruta, texto, codificacion)
    return sorted(archivos)


def main(argumentos=None):
    parser = argparse.ArgumentParser(description="Genera los scripts .vbs de PowerDesigner.")
    parser.add_argument("--destino", default=str(CARPETA_SCRIPTS),
                        help="carpeta donde se escriben los .vbs (por omisión, scripts/)")
    parser.add_argument("--codificacion", choices=["utf-16", "cp1252"], default="utf-16",
                        help="utf-16 (LE con BOM, por omisión) o cp1252 (ANSI de Windows)")
    opciones = parser.parse_args(argumentos)
    escritos = escribir(opciones.destino, opciones.codificacion)
    for ruta in escritos:
        print(ruta)
    print("{} scripts generados en {}".format(len(escritos), opciones.destino))
    return 0


if __name__ == "__main__":
    sys.exit(main())
