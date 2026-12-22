# revisado y aprobado por Marcos Escobar
"""Renderizador de los diagramas de casos de uso (general y uno por caso)."""

import datos_casos_uso as datos
from vbs_comun import apertura, cadena, cierre, codigo, script

CARPETA = "01_casos_uso"
NOMBRE_GENERAL = "CU_Sistema_General"

AYUDANTES = r'''
' ---------------------------------------------------------------
' Ayudantes de casos de uso
' ---------------------------------------------------------------
Sub NuevoActor(nombre)
   Dim col, o
   Paso "Actor «" & nombre & "»"
   On Error Resume Next
   Set col = Nothing
   Set o = Nothing
   Set col = modelo.Actors
   Revisar "leer la colección Actors"
   Set o = Crear(col, nombre)
   Registrar nombre, o, Mostrar(diagrama, o)
End Sub

Sub NuevoCaso(nombre)
   Dim col, o
   Paso "Caso de uso «" & nombre & "»"
   On Error Resume Next
   Set col = Nothing
   Set o = Nothing
   Set col = modelo.UseCases
   Revisar "leer la colección UseCases"
   Set o = Crear(col, nombre)
   Registrar nombre, o, Mostrar(diagrama, o)
End Sub

' Asociación entre un actor y un caso de uso; la flecha sale del actor.
Sub Asociar(actor, caso)
   Dim col, a
   Paso "Asociación «" & actor & "» - «" & caso & "»"
   On Error Resume Next
   Set col = Nothing
   Set a = Nothing
   Set col = modelo.UseCaseAssociations
   Revisar "leer la colección UseCaseAssociations"
   Set a = Crear(col, "")
   Enlazar diagrama, a, Obj(actor), Obj(caso), Sim(actor), Sim(caso)
End Sub

' Dependencia «include» (base -> incluido) o «extend» (extensión -> base).
Sub Relacionar(estereotipo, origen, destino)
   Dim col, d, hay
   Paso "«" & estereotipo & "» «" & origen & "» -> «" & destino & "»"
   On Error Resume Next
   Set col = Nothing
   Set d = Nothing
   Set col = modelo.Dependencies
   Revisar "leer la colección Dependencies"
   Set d = Crear(col, "")
   hay = False
   hay = Not (d Is Nothing)
   If hay = True Then
      d.Stereotype = estereotipo
      Revisar "poner el estereotipo «" & estereotipo & "»"
   End If
   Enlazar diagrama, d, Obj(origen), Obj(destino), Sim(origen), Sim(destino)
End Sub

' Generalización entre actores (hijo -> padre). La colección Generalizations no está
' verificada en L3: si falla, el diagrama sigue siendo válido y se avisa en Output.
Sub Generalizar(hijo, padre)
   Dim col, g
   Paso "Generalización «" & hijo & "» -> «" & padre & "»"
   On Error Resume Next
   Set col = Nothing
   Set g = Nothing
   Set col = modelo.Generalizations
   If Err.Number <> 0 Then
      Aviso "No se pudo crear la generalización (" & Err.Description & "). Dibújela a mano con la herramienta Generalization."
      Err.Clear
      Exit Sub
   End If
   Set g = Crear(col, "")
   Enlazar diagrama, g, Obj(hijo), Obj(padre), Sim(hijo), Sim(padre)
End Sub
'''


def _nombre_archivo(nombre_caso):
    return "CU_" + codigo(nombre_caso)


def _cuerpo(actores, casos, generalizaciones, asociaciones, relaciones, nombre_archivo):
    cuerpo = apertura("PdOOM.cls_Model", "|Language=Java|Diagram=UseCaseDiagram", "|Language=Java",
                      "UseCaseDiagrams")
    cuerpo += ["NuevoActor " + cadena(a) for a in actores]
    cuerpo += ["NuevoCaso " + cadena(c) for c in casos]
    cuerpo += ["Generalizar {}, {}".format(cadena(h), cadena(p)) for h, p in generalizaciones]
    cuerpo += ["Asociar {}, {}".format(cadena(a.actor), cadena(a.caso)) for a in asociaciones]
    cuerpo += ["Relacionar {}, {}, {}".format(cadena(r.tipo), cadena(r.origen), cadena(r.destino))
               for r in relaciones]
    cuerpo += cierre(nombre_archivo + ".oom")
    return cuerpo


def vecindario(nombre_caso):
    """Qué muestra el diagrama individual de un caso, al estilo de los .oom de referencia.

    El caso, sus actores, los casos que incluye, los que lo incluyen, los que lo extienden, los
    que él extiende, los casos secundarios de su diagrama y los actores externos de todos ellos.
    """
    secundarios = {c.nombre for c in datos.CASOS_SECUNDARIOS if c.ver_en == nombre_caso}
    relaciones = []
    for r in datos.RELACIONES:
        if nombre_caso in (r.origen, r.destino):
            relaciones.append(r)
        elif r.origen in secundarios or r.destino in secundarios:
            if {r.origen, r.destino} <= secundarios | {nombre_caso}:
                relaciones.append(r)
    casos = [nombre_caso]
    for r in relaciones:
        for n in (r.origen, r.destino):
            if n not in casos:
                casos.append(n)
    for n in sorted(secundarios):
        if n not in casos:
            casos.append(n)
    asociaciones = [a for a in datos.ASOCIACIONES
                    if a.caso == nombre_caso or (a.caso in casos and datos.actor(a.actor).externo)]
    actores = []
    for a in asociaciones:
        if a.actor not in actores:
            actores.append(a.actor)
    generalizaciones = [(h, p) for h, p in datos.GENERALIZACIONES if h in actores and p in actores]
    return actores, casos, generalizaciones, asociaciones, relaciones


def script_general():
    principales = [c.nombre for c in datos.casos_principales()]
    relaciones = [r for r in datos.RELACIONES if r.origen in principales and r.destino in principales]
    cuerpo = _cuerpo([a.nombre for a in datos.ACTORES], principales, datos.GENERALIZACIONES,
                     datos.ASOCIACIONES, relaciones, NOMBRE_GENERAL)
    return script(
        "Diagrama general de casos de uso de Viajecitos SA - Aerolíneas Cóndor",
        ["Actores, los 17 casos del ECUD y los 7 del carrito, con sus asociaciones, include y extend."],
        CARPETA + "\\", NOMBRE_GENERAL, AYUDANTES, cuerpo)


def script_caso(nombre_caso):
    c = datos.caso(nombre_caso)
    nombre = _nombre_archivo(nombre_caso)
    origen = "{} ({})".format(c.identificador, c.rqf) if c.identificador else "carrito, tomado del código y de CLAUDE.md"
    explosion = datos.EXPLOSIONES_ERS.get(nombre_caso)
    if explosion:
        # revisado y aprobado por Marcos Escobar
        # Nivel 1 del ERS: se dibuja igual que su ilustración.
        partes = (explosion["actores"], explosion["casos"], [], explosion["asociaciones"],
                  explosion["relaciones"])
        origen += "; explosión de nivel 1 según el ERS"
    else:
        partes = vecindario(nombre_caso)
    cuerpo = _cuerpo(*partes, nombre)
    return script(
        "Caso de uso «{}»".format(nombre_caso),
        ["Origen: " + origen + "."],
        CARPETA + "\\", nombre, AYUDANTES, cuerpo)


def generar():
    """Devuelve {ruta relativa a scripts/: texto VBScript} de todos los casos de uso."""
    archivos = {CARPETA + "/" + NOMBRE_GENERAL + ".vbs": script_general()}
    for c in datos.casos_principales():
        archivos[CARPETA + "/" + _nombre_archivo(c.nombre) + ".vbs"] = script_caso(c.nombre)
    return archivos
