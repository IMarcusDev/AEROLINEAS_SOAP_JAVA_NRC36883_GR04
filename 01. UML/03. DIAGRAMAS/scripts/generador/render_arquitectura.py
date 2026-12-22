# revisado y aprobado por Marcos Escobar
"""Renderizador del diagrama de arquitectura (EAM) y de su respaldo en OOM.

ARQ_Aerolineas: modelo EAM con un diagrama de arquitectura de aplicaciones (áreas, aplicaciones,
servicios de aplicación, componentes, formularios y enlaces). ARQ_Aerolineas_OOM: diagrama de
componentes de OOM con lo mismo resumido, por si el scripting de EAM falla en PowerDesigner.
"""

import datos_arquitectura as datos
from render_clases import AYUDANTES_BASE
from vbs_comun import apertura, cadena, cierre, script

CARPETA = "05_arquitectura"
NOMBRE_EAM = "ARQ_Aerolineas"
NOMBRE_OOM = "ARQ_Aerolineas_OOM"

# Miembros fuera de L3 que se usan con On Error Resume Next y aviso en Output.
API_EXTRA = {"Comment", "SubAreas", "AttachedObjects", "ComponentDiagrams"}
CONSTANTES_EXTRA = set()

AYUDANTES_EAM = AYUDANTES_BASE + r'''
' ---------------------------------------------------------------
' Ayudantes de arquitectura (EAM)
' ---------------------------------------------------------------
Dim gAvisoAdjuntar
gAvisoAdjuntar = False

' Área de arquitectura. SubAreas no está en L3: si falla, el área se crea en el modelo.
Sub NuevaArea(clave, padre, nombre, comentario)
   Dim col, a
   On Error Resume Next
   Paso "Área «" & nombre & "»"
   Set col = Nothing
   Set a = Nothing
   If padre = "" Then
      Set col = modelo.ArchitectureAreas
      Revisar "leer la colección ArchitectureAreas"
   Else
      Set col = Obj(padre).SubAreas
      If Err.Number <> 0 Then
         Aviso "No se pudo crear «" & nombre & "» dentro de «" & NombreDe(Obj(padre)) & "» (" & Err.Description & "); se crea en el modelo."
         Err.Clear
         Set col = modelo.ArchitectureAreas
         Revisar "leer la colección ArchitectureAreas"
      End If
   End If
   Set a = Crear(col, nombre)
   PonerComentario a, comentario
   Registrar clave, a, Mostrar(diagrama, a)
End Sub

' Pone el objeto dentro del área. AttachedObjects no está en L3: si falla se avisa una vez.
Sub Adjuntar(area, o)
   Dim falta
   On Error Resume Next
   falta = True
   falta = (Obj(area) Is Nothing Or o Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Sub
   End If
   Obj(area).AttachedObjects.Add o
   If Err.Number <> 0 Then
      If gAvisoAdjuntar = False Then
         Aviso "No se pudieron poner los objetos dentro de sus áreas (" & Err.Description & "). Arrástrelos a su área en el diagrama; el comentario de cada objeto indica cuál es."
         gAvisoAdjuntar = True
      End If
      Err.Clear
   End If
End Sub

' Aplicación, servicio de aplicación, componente o formulario dentro de un área.
Sub NuevoElemento(tipo, clave, area, nombre, comentario)
   Dim col, o
   On Error Resume Next
   Paso "Elemento «" & nombre & "» (" & tipo & ")"
   Set col = Nothing
   Set o = Nothing
   Select Case tipo
      Case "aplicacion"
         Set col = modelo.EnterpriseApplications
      Case "servicio"
         Set col = modelo.ApplicationServices
      Case "componente"
         Set col = modelo.Components
      Case "formulario"
         Set col = modelo.Forms
   End Select
   Revisar "leer la colección de «" & tipo & "»"
   Set o = Crear(col, nombre)
   PonerComentario o, comentario
   Registrar clave, o, Mostrar(diagrama, o)
   Adjuntar area, o
End Sub

Sub NuevoEnlace(origen, destino, nombre, cod)
   Dim col, l
   On Error Resume Next
   Paso "Enlace «" & NombreDe(Obj(origen)) & "» -> «" & NombreDe(Obj(destino)) & "» " & nombre
   Set col = Nothing
   Set l = Nothing
   Set col = modelo.ApplicationLinks
   Revisar "leer la colección ApplicationLinks"
   If nombre = "" Then
      Set l = Crear(col, "")
   Else
      Set l = CrearConCodigo(col, nombre, cod)
   End If
   Enlazar diagrama, l, Obj(origen), Obj(destino), Sim(origen), Sim(destino)
End Sub
'''

AYUDANTES_OOM = AYUDANTES_BASE + r'''
' ---------------------------------------------------------------
' Ayudantes del respaldo en OOM (diagrama de componentes)
' ---------------------------------------------------------------
Sub NuevoComponente(clave, nombre, interfaz, comentario)
   Dim col, o
   On Error Resume Next
   Paso "Elemento «" & nombre & "»"
   Set col = Nothing
   Set o = Nothing
   If interfaz = True Then
      Set col = modelo.Interfaces
      Revisar "leer la colección Interfaces"
   Else
      Set col = modelo.Components
      Revisar "leer la colección Components"
   End If
   Set o = Crear(col, nombre)
   PonerComentario o, comentario
   Registrar clave, o, Mostrar(diagrama, o)
End Sub

' Dependencia con el protocolo como estereotipo (SOAP, HTTP, HTTPS, JDBC o implementa).
Sub Depender(origen, destino, estereotipo)
   Dim col, d, hay
   On Error Resume Next
   Paso "«" & estereotipo & "» «" & NombreDe(Obj(origen)) & "» -> «" & NombreDe(Obj(destino)) & "»"
   Set col = Nothing
   Set d = Nothing
   Set col = modelo.Dependencies
   Revisar "leer la colección Dependencies"
   Set d = Crear(col, "")
   hay = False
   hay = Not (d Is Nothing)
   If hay = True And estereotipo <> "" Then
      d.Stereotype = estereotipo
      Revisar "poner el estereotipo «" & estereotipo & "»"
   End If
   Enlazar diagrama, d, Obj(origen), Obj(destino), Sim(origen), Sim(destino)
End Sub
'''

AVISO_RESPALDO = ('Output "Si el diagrama EAM no se pudo generar, ejecute ARQ_Aerolineas_OOM.vbs de la misma carpeta: '
                  'genera la arquitectura como diagrama de componentes de OOM."')


def _sub(nombre, lineas):
    return "\n".join(["Sub " + nombre + "()", "   On Error Resume Next"] + ["   " + l for l in lineas] + ["End Sub"])


def _con_aviso_de_respaldo(cuerpo):
    """Agrega el aviso del respaldo OOM cuando no se puede crear el modelo o el diagrama EAM."""
    resultado = []
    for linea in cuerpo:
        if linea.strip().startswith("Exit Sub"):
            resultado.append("   " + AVISO_RESPALDO)
        resultado.append(linea)
    return resultado


def script_eam():
    areas, elementos, enlaces = datos.construir()
    subs = [
        _sub("Areas", ["NuevaArea {}, {}, {}, {}".format(cadena(a.clave), cadena(a.padre), cadena(a.nombre),
                                                          cadena(a.comentario)) for a in areas]),
        _sub("Elementos", ["NuevoElemento {}, {}, {}, {}, {}".format(
            cadena(e.tipo), cadena(e.clave), cadena(e.area), cadena(e.nombre),
            cadena((e.comentario + " " if e.comentario else "") + "Área: " + datos.ruta_de_area(e.area) + "."))
            for e in elementos]),
        _sub("Enlaces", ["NuevoEnlace {}, {}, {}, {}".format(
            cadena(l.origen), cadena(l.destino), cadena(l.nombre), cadena("ENLACE_{}".format(i)))
            for i, l in enumerate(enlaces, 1)]),
    ]
    cuerpo = _con_aviso_de_respaldo(apertura("PdEAM.cls_Model", "|Diagram=ApplicationArchitectureDiagram", "",
                                             "ApplicationArchitectureDiagrams"))
    cuerpo += ["Areas", "Elementos", "Enlaces"]
    cuerpo += cierre(NOMBRE_EAM + ".eam")
    cuerpo += ["If gFallas > 0 Then", "   " + AVISO_RESPALDO, "End If"]
    return script(
        "Arquitectura de aplicaciones de Viajecitos SA y Aerolíneas Cóndor (EAM)",
        ["Áreas Viajecitos SA, Aerolíneas Cóndor y servicios externos, los 7 servicios SOAP, las capas del",
         "servidor, la base CONDOR, Frankfurter y OSRM, con enlaces SOAP, HTTP, HTTPS y JDBC.",
         "Si falla, use ARQ_Aerolineas_OOM.vbs (la misma arquitectura como diagrama de componentes de OOM)."],
        CARPETA + "\\", NOMBRE_EAM, AYUDANTES_EAM.strip("\n") + "\n\n" + "\n\n".join(subs), cuerpo)


def script_oom():
    elementos, enlaces = datos.respaldo()
    subs = [
        _sub("Elementos", ["NuevoComponente {}, {}, {}, {}".format(
            cadena(e.clave), cadena(e.nombre), "True" if e.tipo == "servicio" else "False",
            cadena((e.comentario + " " if e.comentario else "") + "Área: " + datos.ruta_de_area(e.area) + "."))
            for e in elementos]),
        _sub("Enlaces", ["Depender {}, {}, {}".format(cadena(l.origen), cadena(l.destino), cadena(l.nombre))
                         for l in enlaces]),
    ]
    cuerpo = apertura("PdOOM.cls_Model", "|Language=Java|Diagram=ComponentDiagram", "|Language=Java",
                      "ComponentDiagrams")
    cuerpo += ["Elementos", "Enlaces"]
    cuerpo += cierre(NOMBRE_OOM + ".oom")
    return script(
        "Arquitectura de Viajecitos SA y Aerolíneas Cóndor (respaldo en OOM, diagrama de componentes)",
        ["Úselo si ARQ_Aerolineas.vbs (EAM) falla: clientes, WS_CONDOR_JAVA_SOAP, los 7 servicios SOAP como",
         "interfaces, la base CONDOR, Frankfurter y OSRM, con dependencias SOAP, HTTP, HTTPS y JDBC.",
         "El área de cada elemento queda en su comentario."],
        CARPETA + "\\", NOMBRE_OOM, AYUDANTES_OOM.strip("\n") + "\n\n" + "\n\n".join(subs), cuerpo)


def generar():
    """Devuelve {ruta relativa a scripts/: texto VBScript} de la arquitectura y su respaldo."""
    return {
        CARPETA + "/" + NOMBRE_EAM + ".vbs": script_eam(),
        CARPETA + "/" + NOMBRE_OOM + ".vbs": script_oom(),
    }
