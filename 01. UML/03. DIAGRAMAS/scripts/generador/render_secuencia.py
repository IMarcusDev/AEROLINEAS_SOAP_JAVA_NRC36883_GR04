# revisado y aprobado por Marcos Escobar
"""Renderizador de los diagramas de secuencia (uno por cada uno de los 24 casos).

El orden vertical de los mensajes y la creación de fragmentos por script no están verificados
(nota L3). Por eso:
- los mensajes se crean en el orden en que ocurren, numerados en Output;
- a cada línea de vida y a cada mensaje se le pone una posición (NewPoint) con la Y
  decreciente, dentro de On Error Resume Next; si falla, se avisa y se sigue;
- cada fragmento alt u opt se crea después de sus mensajes; si PowerDesigner no lo acepta,
  Output dice «Agregue el fragmento alt a mano: <condición> (mensajes N a M)».
"""

import datos_casos_uso
import datos_secuencia as datos
from vbs_comun import apertura, cadena, cierre, codigo, script

CARPETA = "03_secuencia"

# Miembros fuera de L3. Size es la altura del fragmento (a:Size en el XML de los .oom); se usa
# solo si HasAttribute("Size") responde True y siempre con On Error Resume Next.
API_EXTRA = {"Size"}
CONSTANTES_EXTRA = set()

AYUDANTES = r'''
' ---------------------------------------------------------------
' Ayudantes de secuencia
' ---------------------------------------------------------------
Const X_INICIAL = 2400
Const ANCHO_COLUMNA = 13000
Const Y_CABECERA = 19700
Const Y_PRIMER_MENSAJE = 15300
Const ALTO_FILA = 2000

Dim gSinPosicion, gSinAltura, gFragmento
gSinPosicion = 0
gSinAltura = 0
Set gFragmento = Nothing

' Pone el símbolo en (x, y). Devuelve False si PowerDesigner no lo permite.
Function Ubicar(sym, x, y)
   Dim p, falta
   Ubicar = False
   On Error Resume Next
   falta = True
   falta = (sym Is Nothing)
   If falta = True Then
      Err.Clear
      Exit Function
   End If
   Set p = Nothing
   Set p = NewPoint(x, y)
   If Err.Number <> 0 Then
      Err.Clear
      Exit Function
   End If
   Set sym.Position = p
   If Err.Number <> 0 Then
      Err.Clear
      sym.Position = p
   End If
   If Err.Number <> 0 Then
      Err.Clear
      Exit Function
   End If
   Ubicar = True
End Function

' Línea de vida: un actor o un objeto (UMLObject), en la columna indicada.
Sub NuevoParticipante(tipo, nombre, columna)
   Dim col, o, s, listo
   Paso "Línea de vida «" & nombre & "»"
   On Error Resume Next
   Set col = Nothing
   Set o = Nothing
   Set s = Nothing
   If tipo = "actor" Then
      Set col = modelo.Actors
      Revisar "leer la colección Actors"
   Else
      Set col = modelo.Objects
      Revisar "leer la colección Objects"
   End If
   Set o = Crear(col, nombre)
   Set s = Mostrar(diagrama, o)
   listo = Ubicar(s, X_INICIAL + columna * ANCHO_COLUMNA, Y_CABECERA)
   If listo = False Then
      gSinPosicion = gSinPosicion + 1
   End If
   Registrar nombre, o, s
End Sub

' Mensaje numero (1, 2, ...) en la fila indicada. tipo: llamada, retorno o propio.
' El retorno lleva ControlFlow = R, como en los .oom de referencia.
Sub NuevoMensaje(tipo, origen, destino, texto, numero, fila, columna)
   Dim col, m, s, hay, listo
   Paso "Mensaje " & numero & " (" & tipo & "): «" & origen & "» -> «" & destino & "»: " & texto
   On Error Resume Next
   Set col = Nothing
   Set m = Nothing
   Set s = Nothing
   Set col = modelo.Messages
   Revisar "leer la colección Messages"
   Set m = Crear(col, "")
   hay = False
   hay = Not (m Is Nothing)
   If hay = False Then
      Err.Clear
      Exit Sub
   End If
   m.Name = texto
   m.Code = Left(Codigo(texto), 60) & "_" & numero
   Revisar "nombrar el mensaje " & numero
   If tipo = "retorno" Then
      m.ControlFlow = "R"
      Revisar "marcar el mensaje " & numero & " como retorno (ControlFlow = R)"
   End If
   Set s = Enlazar(diagrama, m, Obj(origen), Obj(destino), Sim(origen), Sim(destino))
   listo = Ubicar(s, X_INICIAL + columna * ANCHO_COLUMNA, Y_PRIMER_MENSAJE - fila * ALTO_FILA)
   If listo = False Then
      gSinAltura = gSinAltura + 1
      If gSinAltura = 1 Then
         Aviso "No se pudo fijar la altura del mensaje " & numero & "; los mensajes quedan en el orden en que se crean."
      End If
   End If
End Sub

' Colección de fragmentos: la del modelo (como en los .oom) o, si no existe, la del diagrama.
Function ColeccionFragmentos()
   Dim col
   Set col = Nothing
   Set ColeccionFragmentos = Nothing
   On Error Resume Next
   Set col = modelo.InteractionFragments
   If Err.Number <> 0 Then
      Err.Clear
      Set col = Nothing
      Set col = diagrama.InteractionFragments
   End If
   If Err.Number <> 0 Then
      Err.Clear
      Set col = Nothing
   End If
   Set ColeccionFragmentos = col
End Function

' Fragmento alt u opt que cubre las filas filaInicio a filaFin (mensajes primero a ultimo).
' condicion es la del primer operando; los demás se agregan con NuevaRegion.
Sub NuevoFragmento(tipo, condicion, filaInicio, filaFin, primero, ultimo, columna)
   Dim col, fr, s, hay, listo, fallo, rango
   rango = " (mensajes " & primero & " a " & ultimo & ")"
   Paso "Fragmento " & tipo & " [" & condicion & "]" & rango
   On Error Resume Next
   Set gFragmento = Nothing
   Set fr = Nothing
   Set s = Nothing
   fallo = False
   Set col = ColeccionFragmentos()
   hay = False
   hay = Not (col Is Nothing)
   If hay = True Then
      Set fr = col.CreateNew()
   End If
   If Err.Number <> 0 Or fr Is Nothing Then
      Aviso "No se pudo crear el fragmento (" & DescribirError() & ")."
      Err.Clear
      Aviso "Agregue el fragmento " & tipo & " a mano: " & condicion & rango
      Exit Sub
   End If
   fr.FragmentType = tipo
   If Err.Number <> 0 Then
      Aviso "No se pudo poner el tipo " & tipo & " (" & Err.Description & ")."
      Err.Clear
      fallo = True
   End If
   fr.Condition = condicion
   If Err.Number <> 0 Then
      Aviso "No se pudo poner la condición (" & Err.Description & ")."
      Err.Clear
      fallo = True
   End If
   hay = False
   hay = fr.HasAttribute("Size")
   Err.Clear
   If hay = True Then
      fr.Size = (filaFin - filaInicio + 2) * ALTO_FILA
      Err.Clear
   End If
   Set s = diagrama.AttachObject(fr)
   If Err.Number <> 0 Or s Is Nothing Then
      Aviso "No se pudo dibujar el fragmento (" & DescribirError() & ")."
      Err.Clear
      fallo = True
   Else
      listo = Ubicar(s, X_INICIAL + columna * ANCHO_COLUMNA, Y_PRIMER_MENSAJE - (filaInicio + filaFin) * ALTO_FILA / 2)
      If listo = False Then
         Aviso "Mueva el fragmento " & tipo & " [" & condicion & "] para que cubra los mensajes " & primero & " a " & ultimo & "."
      End If
   End If
   If fallo = True Then
      Aviso "Agregue el fragmento " & tipo & " a mano: " & condicion & rango
   End If
   Set gFragmento = fr
End Sub

' Otro operando del último fragmento alt (separado por una línea discontinua).
Sub NuevaRegion(condicion, filaInicio, filaFin, primero, ultimo)
   Dim col, r, hay, rango
   rango = " (mensajes " & primero & " a " & ultimo & ")"
   Paso "Región [" & condicion & "]" & rango
   On Error Resume Next
   Set col = Nothing
   Set r = Nothing
   hay = False
   hay = Not (gFragmento Is Nothing)
   If hay = False Then
      Err.Clear
      Aviso "Agregue la región del fragmento alt a mano: " & condicion & rango
      Exit Sub
   End If
   Set col = gFragmento.Regions
   If Err.Number = 0 Then
      Set r = col.CreateNew()
   End If
   If Err.Number <> 0 Or r Is Nothing Then
      Aviso "No se pudo crear la región (" & DescribirError() & ")."
      Err.Clear
      Aviso "Agregue la región del fragmento alt a mano: " & condicion & rango
      Exit Sub
   End If
   r.Condition = condicion
   If Err.Number <> 0 Then
      Aviso "No se pudo poner la condición de la región (" & Err.Description & ")."
      Err.Clear
      Aviso "Escriba a mano la condición de la región: " & condicion & rango
   End If
   hay = False
   hay = r.HasAttribute("Size")
   Err.Clear
   If hay = True Then
      r.Size = (filaFin - filaInicio + 1) * ALTO_FILA
      Err.Clear
   End If
End Sub
'''


def nombre_archivo(caso):
    return "DS_" + codigo(caso)


def _numero(valor):
    """Número VBScript: entero si no tiene decimales, con punto si los tiene."""
    return str(int(valor)) if float(valor).is_integer() else "{:.1f}".format(valor)


def _lineas_mensaje(m, numero, fila, columnas):
    a, b = columnas[m.origen], columnas[m.destino]
    columna = a + 0.3 if a == b else (a + b) / 2
    return "NuevoMensaje {}, {}, {}, {}, {}, {}, {}".format(
        cadena(m.tipo), cadena(m.origen), cadena(m.destino), cadena(m.texto), numero, fila, _numero(columna))


def cuerpo(s):
    """Líneas de Principal para una secuencia."""
    nombres = datos.participantes(s)
    columnas = {n: i for i, n in enumerate(nombres)}
    centro = _numero((len(nombres) - 1) / 2)
    lineas = apertura("PdOOM.cls_Model", "|Language=Java|Diagram=SequenceDiagram", "|Language=Java",
                      "SequenceDiagrams")
    for n in nombres:
        lineas.append("NuevoParticipante {}, {}, {}".format(
            cadena(datos.PARTICIPANTES[n].tipo), cadena(n), columnas[n]))
    numero, fila = 0, 0
    for paso in s.pasos:
        if isinstance(paso, datos.Mensaje):
            numero += 1
            lineas.append(_lineas_mensaje(paso, numero, fila, columnas))
            fila += 1
            continue
        # Fragmento: una fila para su cabecera y otra entre operandos; se crea después de sus mensajes.
        inicio_fragmento = fila
        fila += 1
        operandos = []
        for i, region in enumerate(paso.regiones):
            if i > 0:
                fila += 1
            primero, inicio = numero + 1, fila
            for m in region.mensajes:
                numero += 1
                lineas.append(_lineas_mensaje(m, numero, fila, columnas))
                fila += 1
            operandos.append((region.condicion, inicio, fila - 1, primero, numero))
        condicion, _, _, _, _ = operandos[0]
        lineas.append("NuevoFragmento {}, {}, {}, {}, {}, {}, {}".format(
            cadena(paso.tipo), cadena(condicion), inicio_fragmento, fila - 1, operandos[0][3], numero, centro))
        for condicion, inicio, fin, primero, ultimo in operandos[1:]:
            lineas.append("NuevaRegion {}, {}, {}, {}, {}".format(cadena(condicion), inicio, fin, primero, ultimo))
        fila += 1
    final = cierre(nombre_archivo(s.caso) + ".oom")
    assert final[0] == "Ordenar diagrama"
    lineas += [
        "If gSinPosicion > 0 Then",
        '   Aviso "No se pudo ubicar " & gSinPosicion & " línea(s) de vida; se ordena el diagrama de forma automática."',
        "   Ordenar diagrama",
        "End If",
        "If gSinAltura > 0 Then",
        '   Aviso "No se pudo fijar la altura de " & gSinAltura & " mensaje(s). Si alguno quedó fuera de orden, '
        'arrástrelo según la numeración de esta ventana."',
        "End If",
    ]
    return lineas + final[1:]


def script_caso(caso):
    s = datos.secuencia(caso)
    c = datos_casos_uso.caso(caso)
    origen = "{} ({})".format(c.identificador, c.rqf) if c.identificador else "carrito, tomado del código y de CLAUDE.md"
    nombre = nombre_archivo(caso)
    descripcion = [
        "Origen: " + origen + ".",
        "Cadena: " + s.descripcion,
        "Mensajes: {}. Líneas de vida: {}.".format(len(datos.mensajes(s)), ", ".join(datos.participantes(s))),
    ]
    return script("Diagrama de secuencia «{}»".format(caso), descripcion, CARPETA + "\\", nombre, AYUDANTES,
                  cuerpo(s))


def generar():
    """Devuelve {ruta relativa a scripts/: texto VBScript} de los 24 diagramas de secuencia."""
    return {CARPETA + "/" + nombre_archivo(c.nombre) + ".vbs": script_caso(c.nombre)
            for c in datos_casos_uso.casos_principales()}
