$ErrorActionPreference = "Stop"
$Base = "http://localhost:8080"
$Password = "demo1234"

function Api([string]$Metodo, [string]$Ruta, $Cuerpo = $null, [string]$Token = $null) {
    $cabeceras = @{}
    if ($Token) { $cabeceras["Authorization"] = "Bearer $Token" }
    $parametros = @{ Method = $Metodo; Uri = "$Base$Ruta"; Headers = $cabeceras }
    if ($null -ne $Cuerpo) {
        $json = $Cuerpo | ConvertTo-Json -Depth 5
        $parametros["Body"] = [System.Text.Encoding]::UTF8.GetBytes($json)
        $parametros["ContentType"] = "application/json; charset=utf-8"
    }
    return Invoke-RestMethod @parametros
}

function Usuario([string]$Nombre, [string]$Email, [string]$Pie, [double]$Talla, [string]$Ciudad) {
    $r = Api "Post" "/api/auth/register" @{ nombre = $Nombre; email = $Email; password = $Password; aceptaPrivacidad = $true }
    $null = Api "Put" "/api/usuarios/me" @{ nombre = $Nombre; pie = $Pie; tallaHabitual = $Talla; ciudad = $Ciudad } $r.token
    Write-Host "  Usuario: $Nombre ($Email)"
    return $r.token
}

function Publicar([string]$Token, [long]$ModeloId, [double]$Talla, [string]$Pie, [string]$Descripcion = $null) {
    return (Api "Post" "/api/publicaciones" @{ modeloId = $ModeloId; talla = $Talla; pie = $Pie; descripcion = $Descripcion } $Token).id
}

function Proponer([string]$Token, [long]$Propia, [long]$Ajena) {
    return (Api "Post" "/api/acuerdos" @{ publicacionPropiaId = $Propia; publicacionAjenaId = $Ajena } $Token).id
}

function Estado([string]$Token, [long]$Acuerdo, [string]$Nuevo) {
    $null = Api "Patch" "/api/acuerdos/$Acuerdo/estado" @{ estado = $Nuevo } $Token
}

function Mensaje([string]$Token, [long]$Acuerdo, [string]$Texto) {
    $null = Api "Post" "/api/acuerdos/$Acuerdo/mensajes" @{ texto = $Texto } $Token
    Start-Sleep -Milliseconds 300   # para que cada mensaje tenga su propia hora
}

try {
    $null = Api "Post" "/api/auth/login" @{ email = "mauro@sneakerfriend.demo"; password = $Password }
    Write-Host "Los datos de demostración ya existen. Inicia sesión con mauro@sneakerfriend.demo / $Password"
    exit 0
} catch { }

Write-Host "Creando usuarios..."
$mauro  = Usuario "Mauro"  "mauro@sneakerfriend.demo"  "IZQUIERDO" 42.5 "Zaragoza"
$lucia  = Usuario "Lucía"  "lucia@sneakerfriend.demo"  "DERECHO"   42.5 "Zaragoza"
$pablo  = Usuario "Pablo"  "pablo@sneakerfriend.demo"  "DERECHO"   42.5 "Huesca"
$marta  = Usuario "Marta"  "marta@sneakerfriend.demo"  "DERECHO"   42.5 "Teruel"
$javier = Usuario "Javier" "javier@sneakerfriend.demo" "DERECHO"   41   "Madrid"
$carmen = Usuario "Carmen" "carmen@sneakerfriend.demo" "IZQUIERDO" 38   "Valencia"
$sergio = Usuario "Sergio" "sergio@sneakerfriend.demo" "IZQUIERDO" 44   "Barcelona"

$modelos = Api "Get" "/api/modelos" $null $mauro
function Modelo([string]$Marca, [string]$Nombre) {
    $m = $modelos | Where-Object { $_.marca -eq $Marca -and $_.modelo -eq $Nombre } | Select-Object -First 1
    if (-not $m) { $m = Api "Post" "/api/modelos" @{ marca = $Marca; modelo = $Nombre } $mauro }
    return $m.id
}
$samba    = Modelo "Adidas" "Samba OG"
$af1      = Modelo "Nike" "Air Force 1"
$nb530    = Modelo "New Balance" "530"
$airmax   = Modelo "Nike" "Air Max 90"
$chuck    = Modelo "Converse" "Chuck Taylor All Star"
$stan     = Modelo "Adidas" "Stan Smith"
$oldskool = Modelo "Vans" "Old Skool"

Write-Host "Creando publicaciones..."
$mauroSamba = Publicar $mauro $samba 42.5 "IZQUIERDO" "Busco el izquierdo, puedo quedar en Zaragoza centro."
$mauroAf1   = Publicar $mauro $af1   42.5 "IZQUIERDO" "Blancas, las de siempre."
$mauro530   = Publicar $mauro $nb530 42.5 "IZQUIERDO"
$luciaSamba = Publicar $lucia $samba 42.5 "DERECHO" "Necesito solo el derecho."
$pabloAf1   = Publicar $pablo $af1   42.5 "DERECHO"
$marta530   = Publicar $marta $nb530 42.5 "DERECHO" "Me da igual el color."
$null = Publicar $javier $airmax   41 "DERECHO" "Para correr por el Retiro."
$null = Publicar $javier $oldskool 41 "DERECHO"
$null = Publicar $carmen $chuck    38 "IZQUIERDO" "Altas, negras o blancas."
$null = Publicar $sergio $stan     44 "IZQUIERDO"

Write-Host "Creando acuerdos..."
$acPablo = Proponer $pablo $pabloAf1 $mauroAf1
Estado $mauro $acPablo "ACEPTADO"
Mensaje $pablo $acPablo "¡Hola Mauro! Vi que necesitas el izquierdo de las Air Force 1 y yo el derecho."
Mensaje $mauro $acPablo "¡Genial! ¿Las compramos el sábado en la tienda de la calle Alfonso?"
Mensaje $pablo $acPablo "Perfecto. Si las compras tú, te hago un Bizum con mi mitad."
Mensaje $mauro $acPablo "Hecho, el sábado por la mañana te aviso."
Mensaje $pablo $acPablo "¡Gracias! Cualquier cosa me escribes por aquí."

$acMarta = Proponer $mauro $mauro530 $marta530
Estado $marta $acMarta "ACEPTADO"
Mensaje $marta $acMarta "¡Hola! Yo puedo comprarlas esta semana."
Mensaje $mauro $acMarta "Genial, te paso mi mitad en cuanto las tengas."
Estado $marta $acMarta "COMPRADO"
Mensaje $marta $acMarta "Ya las tengo, te envío el izquierdo por correo."
Estado $mauro $acMarta "ENTREGADO"
Mensaje $mauro $acMarta "¡Recibido! Me quedan perfectas, gracias."
Estado $mauro $acMarta "FINALIZADO"
Estado $marta $acMarta "FINALIZADO"

$null = Proponer $lucia $luciaSamba $mauroSamba

Write-Host ""
Write-Host "Listo. Inicia sesión en la app con:  mauro@sneakerfriend.demo  /  $Password"
Write-Host "(Los demás usuarios usan la misma contraseña: lucia@, pablo@, marta@, javier@, carmen@, sergio@ sneakerfriend.demo)"
