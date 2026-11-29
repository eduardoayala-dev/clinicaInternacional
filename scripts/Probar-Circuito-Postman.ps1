$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    & mvn -B -DskipTests test-compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java '-Dexec.mainClass=pe.edu.utp.clinica.dao.CircuitoReservaPostman' '-Dexec.classpathScope=test'
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo iniciar la prueba de Postman.' }
} finally { Pop-Location }
