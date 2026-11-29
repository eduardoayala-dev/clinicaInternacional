import argparse
import base64
import datetime
import http.client
import hashlib
import json
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess
import time
import urllib.error
import urllib.request
import uuid
import xml.etree.ElementTree as ET


def ejecutar(argumentos, **opciones):
    return subprocess.run(argumentos, check=True, **opciones)


def main():
    parser = argparse.ArgumentParser(description="Happy path Selenium con MySQL y aplicación aislados.")
    parser.add_argument("--mantener", action="store_true", help="Conservar el entorno para la prueba manual de usabilidad.")
    parser.add_argument("--visible", action="store_true", help="Mostrar los navegadores de Selenium.")
    parser.add_argument("--solo-pruebas", action="store_true", help="Reutilizar el entorno conservado en target/e2e/entorno.json.")
    parser.add_argument("--limpiar", action="store_true", help="Retirar únicamente el entorno temporal registrado.")
    parser.add_argument("--puerto", type=int, default=8086)
    parser.add_argument("--clase", help="Ejecutar una clase E2E concreta.")
    opciones = parser.parse_args()
    raiz = Path(__file__).resolve().parent.parent
    os.chdir(raiz)
    salida = raiz / "target/e2e"
    salida.mkdir(parents=True, exist_ok=True)
    entorno = dict(os.environ, SE_AVOID_STATS="true")

    if opciones.limpiar:
        configuracion = json.loads((salida / "entorno.json").read_text(encoding="utf-8"))
        red_temporal = configuracion["red"]
        if not re.fullmatch(r"clinica-e2e-[0-9a-f]{10}", red_temporal):
            raise ValueError("El registro no corresponde a una red temporal de estas pruebas.")
        nombres = configuracion["contenedores"]
        if set(nombres) != {red_temporal + "-mysql", red_temporal + "-app"}:
            raise ValueError("Los contenedores no corresponden al entorno temporal registrado.")
        for nombre in reversed(nombres):
            ejecutar(["docker", "rm", "-f", "-v", nombre], stdout=subprocess.DEVNULL)
        ejecutar(["docker", "network", "rm", red_temporal], stdout=subprocess.DEVNULL)
        print("Entorno temporal retirado.")
        return 0

    def probar(configuracion):
        entorno.update(CLINICA_E2E_URL=configuracion["url"],
                       CLINICA_E2E_PASSWORD=configuracion["password"],
                       CLINICA_E2E_FECHA=configuracion["fecha"],
                       CLINICA_E2E_VISIBLE=str(opciones.visible).lower())
        capturas = salida / "capturas"
        if capturas.exists():
            historial = salida / "historico-capturas" / datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%dT%H%M%S%fZ")
            capturas.resolve().relative_to(raiz)
            historial.resolve().relative_to(raiz)
            historial.parent.mkdir(parents=True, exist_ok=True)
            shutil.move(str(capturas), str(historial))
        comando_pruebas = ["mvn.cmd" if os.name == "nt" else "mvn", "-B", "-Pe2e",
                           "-Dtest=PersistenciaArquitecturaTest"]
        if opciones.clase:
            if not re.fullmatch(r"[A-Za-z0-9_,*]+", opciones.clase):
                raise ValueError("Nombre de clase de prueba inválido.")
            comando_pruebas.append("-Dit.test=" + opciones.clase)
        inicio = time.time()
        with (salida / "selenium.log").open("w", encoding="utf-8") as registro:
            resultado = subprocess.run(
                comando_pruebas + ["verify"], env=entorno,
                stdout=registro, stderr=subprocess.STDOUT)
        casos = []
        for archivo in (raiz / "target/failsafe-reports").glob("TEST-*.xml"):
            if archivo.stat().st_mtime < inicio:
                continue
            for caso in ET.parse(archivo).getroot().findall("testcase"):
                casos.append(dict(clase=caso.attrib["classname"], nombre=caso.attrib["name"],
                                  segundos=float(caso.attrib["time"]),
                                  resultado="FALLO" if caso.find("failure") is not None or caso.find("error") is not None else "OK"))
        revision = ejecutar(["git", "rev-parse", "HEAD"], capture_output=True, text=True).stdout.strip()
        evidencia = dict(url=configuracion["url"], entorno="Local aislado con MySQL y JWT",
                         fecha=datetime.datetime.now(datetime.timezone.utc).isoformat(),
                         commit_base=revision, war_sha256=configuracion.get("war_sha256"),
                         salida=resultado.returncode, pruebas=casos)
        (salida / "resumen.json").write_text(json.dumps(evidencia, ensure_ascii=False, indent=2), encoding="utf-8")
        return resultado.returncode

    if opciones.solo_pruebas:
        configuracion = json.loads((salida / "entorno.json").read_text(encoding="utf-8"))
        resultado = probar(configuracion)
        print("Selenium terminó con salida", resultado)
        return resultado

    identificador = uuid.uuid4().hex[:10]
    red = "clinica-e2e-" + identificador
    mysql = red + "-mysql"
    app = red + "-app"
    base = "clinica_agendas_test_e2e_" + identificador
    password_bd = secrets.token_hex(24)
    password_prueba = "PruebaE2e123!"
    entorno.update(MYSQL_ROOT_PASSWORD=password_bd, MYSQL_DATABASE=base,
                   MYSQL_USER="clinica_app", MYSQL_PASSWORD=password_bd,
                   MYSQL_PWD=password_bd)
    creados = []
    red_creada = False
    resultado = 1
    try:
        with (salida / "compilacion.log").open("w", encoding="utf-8") as registro:
            ejecutar(["mvn.cmd" if os.name == "nt" else "mvn", "-B", "-DskipTests", "package"],
                     stdout=registro, stderr=subprocess.STDOUT)
        aplicacion = salida / ("aplicacion-" + identificador + ".war")
        shutil.copy2(raiz / "target/clinicaInternacional.war", aplicacion)
        ejecutar(["docker", "network", "create", red], stdout=subprocess.DEVNULL)
        red_creada = True
        ejecutar(["docker", "run", "-d", "--name", mysql, "--network", red,
                  "--tmpfs", "/var/lib/mysql:rw,nosuid,size=512m",
                  "-e", "MYSQL_ROOT_PASSWORD", "-e", "MYSQL_DATABASE", "-e", "MYSQL_USER",
                  "-e", "MYSQL_PASSWORD", "mysql:8.0", "--require-secure-transport=ON"],
                 env=entorno, stdout=subprocess.DEVNULL)
        creados.append(mysql)
        for _ in range(240):
            listo = subprocess.run(["docker", "exec", "-e", "MYSQL_PWD", mysql,
                                    "mysql", "-uroot", "--protocol=tcp", "-h127.0.0.1", "-e", "SELECT 1"],
                                   env=entorno, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            if listo.returncode == 0:
                break
            time.sleep(1)
        else:
            raise RuntimeError("MySQL de prueba no inició.")
        hashes = salida / "hashes.json"
        bcrypt = Path.home() / ".m2/repository/org/mindrot/jbcrypt/0.4/jbcrypt-0.4.jar"
        entorno_hash = dict(entorno, DEMO_ADMIN_PASSWORD=password_prueba)
        ejecutar(["java", "-cp", str(raiz / "target/classes") + os.pathsep + str(bcrypt),
                  str(raiz / "scripts/demo/PrepararHashes.java"), str(hashes)],
                 env=entorno_hash, stdout=subprocess.DEVNULL)
        hash_prueba = json.loads(hashes.read_text(encoding="utf-8"))["admin"]
        esquema = (raiz / "sql/schema.sql").read_text(encoding="utf-8")
        esquema = re.sub(r"\bclinica_db\b", base, esquema)
        fixture = (raiz / "src/test/resources/e2e/reserva.sql").read_text(encoding="utf-8")
        fixture = fixture.replace("HASH_E2E", hash_prueba)
        ejecutar(["docker", "exec", "-i", "-e", "MYSQL_PWD", mysql, "mysql",
                  "--default-character-set=utf8mb4", "-uroot", base],
                 input=(esquema + "\n" + fixture).encode("utf-8"), env=entorno,
                 stdout=subprocess.DEVNULL)
        entorno.update(APP_ENV="development", DB_MODE="mysql", DB_HOST=mysql, DB_PORT="3306",
                       DB_NAME=base, DB_USER="clinica_app", DB_PASSWORD=password_bd,
                       DB_SSL_MODE="REQUIRED", AUTH_MODE="jwt",
                       AUTH_JWT_KEY=base64.b64encode(secrets.token_bytes(32)).decode("ascii"),
                       AUTH_ISSUER="clinica-internacional", AUTH_AUDIENCE="clinica-web",
                       APPOINTMENT_EMAIL_ENABLED="false", MAIL_MODE="disabled")
        variables = ["APP_ENV", "DB_MODE", "DB_HOST", "DB_PORT", "DB_NAME", "DB_USER",
                     "DB_PASSWORD", "DB_SSL_MODE", "AUTH_MODE", "AUTH_JWT_KEY", "AUTH_ISSUER",
                     "AUTH_AUDIENCE", "APPOINTMENT_EMAIL_ENABLED", "MAIL_MODE"]
        comando = ["docker", "run", "-d", "--name", app, "--network", red,
                   "-p", "127.0.0.1:" + str(opciones.puerto) + ":8080",
                   "--mount", "type=bind,source=" + str(aplicacion)
                   + ",target=/usr/local/tomcat/webapps/ROOT.war,readonly"]
        for variable in variables:
            comando.extend(["-e", variable])
        ejecutar(comando + ["tomcat:10.1-jdk17-temurin"], env=entorno, stdout=subprocess.DEVNULL)
        creados.append(app)
        url = "http://localhost:" + str(opciones.puerto)
        lima = datetime.timezone(datetime.timedelta(hours=-5))
        fecha = (datetime.datetime.now(lima) + datetime.timedelta(days=2)).date().isoformat()
        configuracion = dict(url=url, fecha=fecha, password=password_prueba,
                             paciente="99009901", paciente_movil="99009902", paciente_responsive="99009903",
                             medico="medico.e2e@example.test", admision="admision.e2e@example.test",
                             administrador="admin.e2e@example.test", contenedores=creados, red=red,
                             war_sha256=hashlib.sha256(aplicacion.read_bytes()).hexdigest())
        (salida / "entorno.json").write_text(json.dumps(configuracion, ensure_ascii=False, indent=2), encoding="utf-8")
        for _ in range(150):
            try:
                with urllib.request.urlopen(url + "/health/ready", timeout=3) as respuesta:
                    if respuesta.status == 200:
                        break
            except (urllib.error.URLError, OSError, http.client.HTTPException):
                pass
            time.sleep(1)
        else:
            raise RuntimeError("La aplicación de prueba no quedó disponible.")
        print("Entorno de prueba preparado en", url, flush=True)
        resultado = probar(configuracion)
        if resultado == 0 and (not opciones.clase or "ReservaCitaIT" in opciones.clase):
            consulta = "SELECT COUNT(*) FROM cita WHERE id_paciente IN (9001,9002) AND id_medico=9001 AND id_motivo=9001 AND estado='CONFIRMADA';"
            verificacion = ejecutar(["docker", "exec", "-e", "MYSQL_PWD", mysql, "mysql", "-N", "-uroot", base, "-e", consulta],
                                   env=entorno, capture_output=True, text=True)
            cantidad = int(verificacion.stdout.strip())
            if cantidad != 2:
                raise RuntimeError("La persistencia no coincide con las dos constancias de reserva.")
            print("Dos reservas confirmadas verificadas en MySQL.", flush=True)
        print("Selenium terminó con salida", resultado, flush=True)
        return resultado
    finally:
        for nombre in creados:
            with (salida / (nombre + ".log")).open("w", encoding="utf-8") as registro:
                subprocess.run(["docker", "logs", nombre], stdout=registro, stderr=subprocess.STDOUT)
        if opciones.mantener and len(creados) == 2:
            print("Entorno conservado para revisar. Datos de prueba en target/e2e/entorno.json.", flush=True)
        else:
            for nombre in reversed(creados):
                subprocess.run(["docker", "rm", "-f", "-v", nombre], stdout=subprocess.DEVNULL)
            if red_creada:
                subprocess.run(["docker", "network", "rm", red], stdout=subprocess.DEVNULL)


if __name__ == "__main__":
    raise SystemExit(main())
