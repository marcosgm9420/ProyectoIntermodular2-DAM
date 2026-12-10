# Genera el certificado autofirmado para HTTPS en local (Windows / PowerShell).
# Uso, desde la carpeta backend/:   .\scripts\generate-cert.ps1 -Password "tu_clave"
# La clave tiene que ser la misma que SSL_KEYSTORE_PASSWORD del fichero .env

param([Parameter(Mandatory = $true)][string]$Password)

New-Item -ItemType Directory -Force certs | Out-Null

# SAN: localhost y 127.0.0.1 para el navegador y Postman; 10.0.2.2 es el PC visto desde el emulador Android
keytool -genkeypair `
    -alias vulnfollowup `
    -keyalg RSA -keysize 2048 `
    -storetype PKCS12 `
    -keystore certs/vulnfollowup.p12 `
    -storepass $Password `
    -validity 365 `
    -dname "CN=localhost, OU=DAM2, O=VulnFollowUp, C=ES" `
    -ext "SAN=dns:localhost,ip:127.0.0.1,ip:10.0.2.2"

# Exporta el certificado publico (lo necesita el cliente Android para confiar en el servidor)
keytool -exportcert -rfc `
    -alias vulnfollowup `
    -keystore certs/vulnfollowup.p12 `
    -storepass $Password `
    -file certs/vulnfollowup.crt
