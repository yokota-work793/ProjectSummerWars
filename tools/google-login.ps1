# 担当：指輪（Google のログイン用の道具）。変更する前に tools\README.md を読み、担当外の人は担当者に相談する
# gcloud を入れずに、本人の Google アカウントでログインして「authorized_user」形式の鍵を作る。
# 使い方：  powershell -ExecutionPolicy Bypass -File tools\google-login.ps1
# 既定では C:\Users\<名前>\keys\client_secret.json を読み、C:\Users\<名前>\keys\google_user.json を作る（どちらも Git に入れない）
param(
  [string]$ClientSecret = "$env:USERPROFILE\keys\client_secret.json",
  [string]$Out = "$env:USERPROFILE\keys\google_user.json"
)
$ErrorActionPreference = 'Stop'
# ダウンロードしたままの名前（client_secret_123-abc.json）でも見つける
if (-not (Test-Path $ClientSecret)) {
  $found = Get-ChildItem -Path (Split-Path $ClientSecret) -Filter 'client_secret*.json' -ErrorAction SilentlyContinue |
    Sort-Object LastWriteTime -Descending | Select-Object -First 1
  if ($found) { $ClientSecret = $found.FullName; Write-Host "OAuth クライアントの JSON：$ClientSecret" }
}
if (-not (Test-Path $ClientSecret)) {
  Write-Host "OAuth クライアントの JSON がありません：$ClientSecret" -ForegroundColor Red
  Write-Host "Google Cloud コンソール →「API とサービス」→「認証情報」→ OAuth クライアント ID（デスクトップ アプリ）を作り、JSON をこの場所に保存してください。"
  exit 1
}
$j = Get-Content $ClientSecret -Raw -Encoding UTF8 | ConvertFrom-Json
$c = if ($j.installed) { $j.installed } else { $j.web }
if (-not $c) { Write-Host "client_secret.json の形が違います（デスクトップ アプリで作ってください）" -ForegroundColor Red; exit 1 }

# 空いているポートで待ち受ける
$tcp = New-Object System.Net.Sockets.TcpListener([System.Net.IPAddress]::Loopback, 0); $tcp.Start()
$port = $tcp.LocalEndpoint.Port; $tcp.Stop()
$redirect = "http://127.0.0.1:$port/"
$listener = New-Object System.Net.HttpListener; $listener.Prefixes.Add($redirect); $listener.Start()

$scope = [uri]::EscapeDataString("https://www.googleapis.com/auth/drive https://www.googleapis.com/auth/spreadsheets https://www.googleapis.com/auth/gmail.send")
$url = "https://accounts.google.com/o/oauth2/v2/auth?client_id=$($c.client_id)&redirect_uri=$([uri]::EscapeDataString($redirect))" +
       "&response_type=code&scope=$scope&access_type=offline&prompt=select_account%20consent"
Write-Host "ブラウザで Google のログイン画面を開きます。アカウントを選ぶ画面で「システム専用の Gmail」を選び（なければ「別のアカウントを使用」）、許可を全部チェックしてください。"
Start-Process $url

$ctx = $listener.GetContext()
$code = $ctx.Request.QueryString['code']; $err = $ctx.Request.QueryString['error']
$msg = if ($code) { 'ログインできました。この画面は閉じてかまいません。' } else { "ログインできませんでした：$err" }
$bytes = [Text.Encoding]::UTF8.GetBytes("<html><meta charset='utf-8'><body style='font-family:sans-serif'><h2>$msg</h2></body></html>")
$ctx.Response.ContentType = 'text/html; charset=utf-8'; $ctx.Response.OutputStream.Write($bytes, 0, $bytes.Length); $ctx.Response.Close(); $listener.Stop()
if (-not $code) { Write-Host $msg -ForegroundColor Red; exit 1 }

$tok = Invoke-RestMethod -Method Post -Uri 'https://oauth2.googleapis.com/token' -Body @{
  code = $code; client_id = $c.client_id; client_secret = $c.client_secret; redirect_uri = $redirect; grant_type = 'authorization_code' }
if (-not $tok.refresh_token) { Write-Host "refresh_token がもらえませんでした。もう一度実行してください。" -ForegroundColor Red; exit 1 }

New-Item -ItemType Directory -Force -Path (Split-Path $Out) | Out-Null
[ordered]@{ type = 'authorized_user'; client_id = $c.client_id; client_secret = $c.client_secret; refresh_token = $tok.refresh_token } |
  ConvertTo-Json | Set-Content -Path $Out -Encoding ASCII
Write-Host "鍵を作りました：$Out" -ForegroundColor Green
Write-Host "起動するときは：`$env:GOOGLE_CREDENTIALS=`"$Out`"; .\gradlew bootRun"
