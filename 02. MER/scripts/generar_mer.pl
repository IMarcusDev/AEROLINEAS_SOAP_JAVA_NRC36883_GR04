# revisado y aprobado por Marcos Escobar
# Genera MER_Condor.vbs a partir de "03. BDD/Condor_MySQL.sql".
# Uso, desde la raíz del repositorio:
#   perl "02. MER/scripts/generar_mer.pl" "03. BDD/Condor_MySQL.sql" > "02. MER/scripts/MER_Condor.vbs"
# El .vbs se ejecuta en PowerDesigner 16.5 (Tools > Execute Commands > Edit/Run Script) y crea el
# modelo físico (PDM, MySQL 5.0) con las tablas, columnas, llaves, índices y referencias del DDL;
# después genera de él el modelo lógico (LDM) y el conceptual (CDM) y guarda los tres.
use strict;
use warnings;
use utf8;

my $archivo = shift or die "Falta la ruta de Condor_MySQL.sql\n";
open my $fh, '<:encoding(UTF-8)', $archivo or die "No se puede leer $archivo: $!\n";
my @lineas = <$fh>;
close $fh;

# revisado y aprobado por Marcos Escobar
# Separa el texto en elementos de nivel superior, cortando en las comas fuera de paréntesis.
sub partir {
    my ($texto) = @_;
    my (@partes, $actual, $nivel, $comilla);
    ($actual, $nivel, $comilla) = ('', 0, 0);
    for my $c (split //, $texto) {
        if ($c eq "'") { $comilla = !$comilla; }
        if (!$comilla) {
            $nivel++ if $c eq '(';
            $nivel-- if $c eq ')';
            if ($c eq ',' && $nivel == 0) { push @partes, $actual; $actual = ''; next; }
        }
        $actual .= $c;
    }
    push @partes, $actual;
    return grep { /\S/ } map { s/^\s+|\s+$//gr } @partes;
}

sub columnas { return map { s/^\s+|\s+$//gr } split /,/, $_[0]; }

# revisado y aprobado por Marcos Escobar
sub tipo_pd {
    my ($t) = @_;
    $t = lc $t;
    $t =~ s/\s+//g;
    $t =~ s/^boolean$/bool/;
    return $t;
}

my @tablas;
my $comentario = '';
my $i = 0;
while ($i < @lineas) {
    my $l = $lineas[$i];
    if ($l =~ /^--\s?(.*)$/) {
        my $texto = $1;
        $texto =~ s/\s+$//;
        $comentario .= ($comentario eq '' ? '' : ' ') . $texto;
        $i++;
        next;
    }
    if ($l =~ /^CREATE TABLE (?:IF NOT EXISTS )?(\w+) \(/) {
        my $nombre = $1;
        my $cuerpo = '';
        $i++;
        while ($lineas[$i] !~ /^\)/) {
            my $x = $lineas[$i];
            $x =~ s/--.*$//;
            $cuerpo .= $x;
            $i++;
        }
        my %t = (nombre => $nombre, comentario => $comentario, columnas => [], pk => [],
                 aks => [], fks => [], indices => []);
        my $n_ak = 0;
        for my $e (partir($cuerpo)) {
            $e =~ s/\s+/ /g;
            if ($e =~ /^PRIMARY KEY \(([^)]*)\)/i) {
                $t{pk} = [columnas($1)];
            } elsif ($e =~ /^(?:CONSTRAINT (\w+) )?UNIQUE \(([^)]*)\)/i) {
                push @{$t{aks}}, { nombre => $1 // sprintf('AK_%s_%d', $nombre, ++$n_ak), cols => [columnas($2)] };
            } elsif ($e =~ /^(?:CONSTRAINT (\w+) )?FOREIGN KEY \(([^)]*)\) REFERENCES (\w+) ?\(([^)]*)\)/i) {
                push @{$t{fks}}, { nombre => $1, cols => [columnas($2)], padre => $3, pcols => [columnas($4)] };
            } elsif ($e =~ /^INDEX (\w+) \(([^)]*)\)/i) {
                push @{$t{indices}}, { nombre => $1, cols => [columnas($2)] };
            } elsif ($e =~ /^(?:CONSTRAINT \w+ )?CHECK\b/i) {
                next;
            } elsif ($e =~ /^(\w+) ((?:\w+)(?: ?\([^)]*\))?)(.*)$/) {
                my ($col, $tipo, $resto) = ($1, $2, $3);
                my %c = (nombre => $col, tipo => tipo_pd($tipo),
                         obligatoria => ($resto =~ /NOT NULL|PRIMARY KEY/i ? 1 : 0),
                         identidad => ($resto =~ /AUTO_INCREMENT/i ? 1 : 0));
                $c{defecto} = $1 if $resto =~ /DEFAULT ('[^']*'|\S+)/i;
                push @{$t{columnas}}, \%c;
                $t{pk} = [$col] if $resto =~ /PRIMARY KEY/i;
                push @{$t{aks}}, { nombre => "AK_${nombre}_$col", cols => [$col] } if $resto =~ /\bUNIQUE\b/i;
            } else {
                die "Elemento no reconocido en $nombre: $e\n";
            }
        }
        my $n_fk = 0;
        for my $fk (@{$t{fks}}) {
            $n_fk++;
            $fk->{nombre} //= sprintf('FK_%s_%s_%d', $nombre, $fk->{padre}, $n_fk);
        }
        push @tablas, \%t;
        $comentario = '';
    } elsif ($l !~ /\S/) {
        # Una línea vacía corta el comentario que no precede a una tabla.
        $comentario = '';
    }
    $i++;
}
die "No se encontraron tablas\n" unless @tablas;

sub cadena {
    my ($s) = @_;
    $s =~ s/"/""/g;
    return '"' . $s . '"';
}

# revisado y aprobado por Marcos Escobar
my @cuerpo;
for my $t (@tablas) {
    push @cuerpo, sprintf('   NuevaTabla %s, %s', cadena($t->{nombre}), cadena($t->{comentario}));
    for my $c (@{$t->{columnas}}) {
        push @cuerpo, sprintf('   NuevaColumna %s, %s, %s, %s, %s, %s', cadena($t->{nombre}), cadena($c->{nombre}),
            cadena($c->{tipo}), ($c->{obligatoria} ? 'True' : 'False'), ($c->{identidad} ? 'True' : 'False'),
            cadena($c->{defecto} // ''));
    }
    push @cuerpo, sprintf('   NuevaLlave %s, %s, %s, True', cadena($t->{nombre}), cadena("PK_$t->{nombre}"),
        cadena(join ',', @{$t->{pk}})) if @{$t->{pk}};
    for my $ak (@{$t->{aks}}) {
        push @cuerpo, sprintf('   NuevaLlave %s, %s, %s, False', cadena($t->{nombre}), cadena($ak->{nombre}),
            cadena(join ',', @{$ak->{cols}}));
    }
    for my $ix (@{$t->{indices}}) {
        push @cuerpo, sprintf('   NuevoIndice %s, %s, %s', cadena($t->{nombre}), cadena($ix->{nombre}),
            cadena(join ',', @{$ix->{cols}}));
    }
}
for my $t (@tablas) {
    for my $fk (@{$t->{fks}}) {
        push @cuerpo, sprintf('   NuevaReferencia %s, %s, %s, %s, %s', cadena($fk->{nombre}), cadena($fk->{padre}),
            cadena(join ',', @{$fk->{pcols}}), cadena($t->{nombre}), cadena(join ',', @{$fk->{cols}}));
    }
}

my $n_tablas = scalar @tablas;
my $n_refs = 0;
$n_refs += scalar @{$_->{fks}} for @tablas;

binmode STDOUT, ':encoding(UTF-8)';
local $/;
my $plantilla = <DATA>;
my $texto_cuerpo = join("\n", @cuerpo);
$plantilla =~ s/%CUERPO%/$texto_cuerpo/;
$plantilla =~ s/%TABLAS%/$n_tablas/g;
$plantilla =~ s/%REFERENCIAS%/$n_refs/g;
print $plantilla;

__DATA__
' revisado y aprobado por Marcos Escobar
' ============================================================
' Modelo entidad-relación de la base CONDOR (Aerolíneas Cóndor)
' Origen: 03. BDD/Condor_MySQL.sql, con %TABLAS% tablas y %REFERENCIAS% referencias.
' Generado por 02. MER/scripts/generar_mer.pl; no edite este archivo, cambie el DDL y vuelva a generar.
' Uso: PowerDesigner 16.5 > Tools > Execute Commands > Edit/Run Script (Ctrl+Shift+X),
' abra este archivo y presione Run. Los mensajes aparecen en la ventana Output.
' Crea el modelo físico (PDM, MySQL 5.0) y genera de él el lógico (LDM) y el conceptual (CDM).
' ============================================================

' Cambie esta carpeta si quiere guardar los modelos en otro lugar (debe terminar en \).
Const CARPETA_SALIDA = "C:\Viajecitos\diagramas\"
Const SUBCARPETA = "02_mer\"
Const NOMBRE_MODELO = "02_MER_CONDOR"
' Tipos de modelo de PowerDesigner 16.5 (ClassKind).
Const TIPO_PDM = -840675807
Const TIPO_LDM = 1598421368
Const TIPO_CDM = 509178224

InteractiveMode = im_Batch
ValidationMode = True

Dim modelo, diagrama, gFallas, gTablas, gLlaves
Set modelo = Nothing
Set diagrama = Nothing
gFallas = 0
Set gTablas = CreateObject("Scripting.Dictionary")
Set gLlaves = CreateObject("Scripting.Dictionary")

Sub Falla(paso, descripcion)
   gFallas = gFallas + 1
   Output "   FALLA al " & paso & ": " & descripcion
End Sub

Sub Revisar(paso)
   If Err.Number <> 0 Then
      Falla paso, Err.Description & " (código " & Err.Number & ")"
      Err.Clear
   End If
End Sub

Function Columna(tabla, nombre)
   Dim c
   Set Columna = Nothing
   For Each c In gTablas(tabla).Columns
      If c.Code = nombre Then
         Set Columna = c
         Exit Function
      End If
   Next
   Falla "buscar la columna " & tabla & "." & nombre, "no existe"
End Function

Sub NuevaTabla(nombre, comentario)
   Dim t
   On Error Resume Next
   Set t = modelo.Tables.CreateNew()
   t.Name = nombre
   t.Code = nombre
   If comentario <> "" Then t.Comment = comentario
   Revisar "crear la tabla " & nombre
   gTablas.Add nombre, t
End Sub

Sub NuevaColumna(tabla, nombre, tipo, obligatoria, identidad, defecto)
   Dim c
   On Error Resume Next
   Set c = gTablas(tabla).Columns.CreateNew()
   c.Name = nombre
   c.Code = nombre
   c.DataType = tipo
   c.Mandatory = obligatoria
   If identidad Then c.Identity = True
   If defecto <> "" Then c.DefaultValue = defecto
   Revisar "crear la columna " & tabla & "." & nombre
End Sub

Sub NuevaLlave(tabla, nombre, columnas, primaria)
   Dim k, n
   On Error Resume Next
   Set k = gTablas(tabla).Keys.CreateNew()
   k.Name = nombre
   k.Code = nombre
   For Each n In Split(columnas, ",")
      k.Columns.Add Columna(tabla, n)
   Next
   If primaria Then k.Primary = True
   Revisar "crear la llave " & nombre
   gLlaves.Add tabla & "|" & columnas, k
End Sub

Sub NuevoIndice(tabla, nombre, columnas)
   Dim ix, ic, n
   On Error Resume Next
   Set ix = gTablas(tabla).Indexes.CreateNew()
   ix.Name = nombre
   ix.Code = nombre
   For Each n In Split(columnas, ",")
      Set ic = ix.IndexColumns.CreateNew()
      ic.Column = Columna(tabla, n)
   Next
   Revisar "crear el índice " & nombre
End Sub

' Al fijar la llave padre, PowerDesigner agrega a la hija una columna migrada por cada columna de
' la llave. Cada unión se apunta a la columna que ya existe y la columna agregada se borra.
Sub NuevaReferencia(nombre, padre, columnasPadre, hija, columnasHija)
   Dim r, j, cp, ch, i, agregada
   On Error Resume Next
   If Not gLlaves.Exists(padre & "|" & columnasPadre) Then
      Falla "crear la referencia " & nombre, "no hay llave en " & padre & " (" & columnasPadre & ")"
      Exit Sub
   End If
   cp = Split(columnasPadre, ",")
   ch = Split(columnasHija, ",")
   Set r = modelo.References.CreateNew()
   r.Name = nombre
   r.Code = nombre
   r.ParentTable = gTablas(padre)
   r.ChildTable = gTablas(hija)
   r.ParentKey = gLlaves(padre & "|" & columnasPadre)
   Revisar "crear la referencia " & nombre
   For Each j In r.Joins
      For i = 0 To UBound(cp)
         If j.ParentTableColumn.Code = cp(i) Then
            Set agregada = j.ChildTableColumn
            j.ChildTableColumn = Columna(hija, ch(i))
            If Not agregada Is Nothing Then
               If agregada.ObjectID <> j.ChildTableColumn.ObjectID Then agregada.Delete
            End If
         End If
      Next
   Next
   Revisar "unir las columnas de " & nombre
End Sub

Function Guardar(m, extension)
   Dim ruta
   On Error Resume Next
   ruta = CARPETA_SALIDA & SUBCARPETA & NOMBRE_MODELO & "." & extension
   m.Name = NOMBRE_MODELO
   m.Code = NOMBRE_MODELO
   m.Save ruta
   Revisar "guardar " & ruta
   Output "Guardado: " & ruta
End Function

Sub Principal()
   Dim fso, t, r, simbolos, g
   On Error Resume Next
   Set fso = CreateObject("Scripting.FileSystemObject")
   If Not fso.FolderExists(CARPETA_SALIDA) Then fso.CreateFolder CARPETA_SALIDA
   If Not fso.FolderExists(CARPETA_SALIDA & SUBCARPETA) Then fso.CreateFolder CARPETA_SALIDA & SUBCARPETA
   Revisar "crear la carpeta de salida"

   Set modelo = CreateModel(TIPO_PDM, "|DBMS=MySQL 5.0|Diagram=PhysicalDiagram")
   Revisar "crear el modelo físico"
   If modelo Is Nothing Then
      Output "No se pudo crear el modelo; el script se detiene."
      Exit Sub
   End If
   modelo.Name = NOMBRE_MODELO
   modelo.Code = NOMBRE_MODELO
   Set diagrama = modelo.PhysicalDiagrams.Item(0)
   diagrama.Name = NOMBRE_MODELO
   diagrama.Code = NOMBRE_MODELO

%CUERPO%

   Set simbolos = CreateObject("Scripting.Dictionary")
   For Each t In modelo.Tables
      simbolos.Add t.Code, diagrama.AttachObject(t)
   Next
   For Each r In modelo.References
      ' La línea de una referencia va de la tabla hija a la padre.
      diagrama.AttachLinkObject r, simbolos(r.ChildTable.Code), simbolos(r.ParentTable.Code)
   Next
   Revisar "dibujar el diagrama físico"
   diagrama.AutoLayoutWithOptions 2
   Err.Clear
   Output "Modelo físico: " & modelo.Tables.Count & " tablas y " & modelo.References.Count & " referencias."
   Guardar modelo, "pdm"

   Set g = Nothing
   Set g = modelo.GenerateModel(Nothing, TIPO_LDM, "", False)
   Revisar "generar el modelo lógico"
   If g Is Nothing Then
      Falla "generar el modelo lógico", "PowerDesigner no devolvió el modelo"
   Else
      Output "Modelo lógico: " & g.Entities.Count & " entidades."
      Guardar g, "ldm"
   End If

   Set g = Nothing
   Set g = modelo.GenerateModel(Nothing, TIPO_CDM, "", False)
   Revisar "generar el modelo conceptual"
   If g Is Nothing Then
      Falla "generar el modelo conceptual", "PowerDesigner no devolvió el modelo"
   Else
      Output "Modelo conceptual: " & g.Entities.Count & " entidades y " & g.Relationships.Count & " relaciones."
      Guardar g, "cdm"
   End If

   Output "------------------------------------------------------------"
   If gFallas = 0 Then
      Output "Listo: " & NOMBRE_MODELO & " se generó sin fallas."
   Else
      Output "Terminado con " & gFallas & " FALLA. Copie todo el texto de la ventana Output y envíelo."
   End If
End Sub

Principal
