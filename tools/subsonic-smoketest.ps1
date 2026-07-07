<#
.SYNOPSIS
  Vérifie l'intégration Subsonic/Navidrome exactement comme le fait l'app Choisto Player
  (auth par token salé, mêmes endpoints), sans rien installer côté Android.

.EXEMPLE
  powershell -ExecutionPolicy Bypass -File tools\subsonic-smoketest.ps1 `
      -ServerUrl "http://mon-serveur:4533" -Username "moi"
  (le script demandera le mot de passe de façon masquée)

  ou en non-interactif :
  ... -ServerUrl "..." -Username "moi" -Password "secret"
#>
param(
    [Parameter(Mandatory = $true)] [string]$ServerUrl,
    [Parameter(Mandatory = $true)] [string]$Username,
    [string]$Password
)

if (-not $Password) {
    $sec = Read-Host -AsSecureString "Mot de passe Navidrome"
    $Password = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec))
}

$ServerUrl = $ServerUrl.TrimEnd('/')
$ApiVersion = "1.16.1"
$Client = "Choisto"

# salt aléatoire + token = md5(password + salt), comme SubsonicTokenGenerator
$rng = [byte[]]::new(8)
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($rng)
$salt = -join ($rng | ForEach-Object { $_.ToString("x2") })
$md5 = [System.Security.Cryptography.MD5]::Create()
$hash = $md5.ComputeHash([Text.Encoding]::UTF8.GetBytes($Password + $salt))
$token = -join ($hash | ForEach-Object { $_.ToString("x2") })

$auth = "u=$Username&t=$token&s=$salt&v=$ApiVersion&c=$Client&f=json"

function Invoke-Subsonic($view, $extra) {
    $url = "$ServerUrl/rest/$view" + "?" + $auth
    if ($extra) { $url += "&$extra" }
    try {
        $resp = Invoke-RestMethod -Uri $url -Method Get -TimeoutSec 20
        return $resp.'subsonic-response'
    } catch {
        Write-Host "  ✗ ERREUR réseau: $($_.Exception.Message)" -ForegroundColor Red
        return $null
    }
}

function Check($label, $resp) {
    if ($null -eq $resp) { return $false }
    if ($resp.status -eq "ok") {
        Write-Host "  ✓ $label (version API $($resp.version), serveur $($resp.type) $($resp.serverVersion))" -ForegroundColor Green
        return $true
    } else {
        Write-Host "  ✗ $label : code $($resp.error.code) - $($resp.error.message)" -ForegroundColor Red
        return $false
    }
}

try { [Console]::OutputEncoding = [System.Text.Encoding]::UTF8 } catch {}

Write-Host "`n=== Test Subsonic sur $ServerUrl ===" -ForegroundColor Cyan
Write-Host "(salt=$salt)`n"

# 1) ping = validation login (ce que fait l'écran de connexion)
Write-Host "[1] ping (auth)"
$ping = Invoke-Subsonic "ping.view" $null
if (-not (Check "Connexion + identifiants OK" $ping)) {
    Write-Host "`nÉchec de l'authentification — vérifie URL / utilisateur / mot de passe." -ForegroundColor Yellow
    exit 1
}

# 2) getArtists
Write-Host "`n[2] getArtists"
$artists = Invoke-Subsonic "getArtists.view" $null
if (Check "getArtists" $artists) {
    $count = ($artists.artists.index | ForEach-Object { $_.artist.Count } | Measure-Object -Sum).Sum
    Write-Host "    -> $count artistes"
}

# 3) getAlbumList2 (newest)
Write-Host "`n[3] getAlbumList2 (newest)"
$albums = Invoke-Subsonic "getAlbumList2.view" "type=newest&size=5"
$firstAlbumId = $null
if (Check "getAlbumList2" $albums) {
    $list = @($albums.albumList2.album)
    Write-Host "    -> $($list.Count) albums récents"
    if ($list.Count -gt 0) {
        $firstAlbumId = $list[0].id
        Write-Host "    Premier: '$($list[0].name)' par '$($list[0].artist)' (id=$firstAlbumId, type id = $($firstAlbumId.GetType().Name))"
    }
}

# 4) getAlbum + test de streaming sur le 1er titre
if ($firstAlbumId) {
    Write-Host "`n[4] getAlbum + stream"
    $album = Invoke-Subsonic "getAlbum.view" "id=$firstAlbumId"
    if (Check "getAlbum" $album) {
        $songs = @($album.album.song)
        Write-Host "    -> $($songs.Count) titres"
        if ($songs.Count -gt 0) {
            $songId = $songs[0].id
            $streamUrl = "$ServerUrl/rest/stream.view" + "?" + $auth + "&id=$songId"
            try {
                # requête partielle (HttpWebRequest gère l'en-tête Range, contrairement à Invoke-WebRequest en PS 5.1)
                $req = [System.Net.HttpWebRequest]::Create($streamUrl)
                $req.Method = "GET"
                $req.Timeout = 20000
                $req.AddRange(0, 1023)
                $resp = $req.GetResponse()
                $code = [int]$resp.StatusCode
                $ctype = $resp.ContentType
                $resp.Close()
                Write-Host "    ✓ stream titre '$($songs[0].title)' : HTTP $code, Content-Type=$ctype" -ForegroundColor Green
            } catch {
                Write-Host "    ✗ stream échoué: $($_.Exception.Message)" -ForegroundColor Red
            }
        }
    }
}

# 5) search3
Write-Host "`n[5] search3 (query='a')"
$search = Invoke-Subsonic "search3.view" "query=a&artistCount=3&albumCount=3&songCount=3"
if (Check "search3" $search) {
    Write-Host "    -> $(@($search.searchResult3.artist).Count) artistes, $(@($search.searchResult3.album).Count) albums, $(@($search.searchResult3.song).Count) titres"
}

# 6) getPlaylists
Write-Host "`n[6] getPlaylists"
$pls = Invoke-Subsonic "getPlaylists.view" $null
if (Check "getPlaylists" $pls) {
    Write-Host "    -> $(@($pls.playlists.playlist).Count) playlists"
}

Write-Host "`n=== Terminé ===" -ForegroundColor Cyan
Write-Host "Si tout est vert, les hypothèses de l'app (auth, endpoints, IDs string, streaming) sont validées contre ton serveur." -ForegroundColor Green
