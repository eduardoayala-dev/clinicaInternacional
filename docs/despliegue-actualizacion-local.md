# Actualización de la entrega local

## Cambios de esta entrega

La rama `feature/circuit-breaker-reserva-citas` incorpora Resilience4j y protege la transacción de reserva compartida por la web y la API. `feature/gestion-de-citas` añade Selenium, el entorno de aceptación aislado y la prueba completa de reserva. Los cambios quedan en el repositorio local para revisión.

## Base de datos existente

El circuit breaker y las pruebas de navegador conservan el esquema de la aplicación. El archivo `src/test/resources/e2e/reserva.sql` se carga exclusivamente en una base temporal creada por el ejecutor de pruebas. Para actualizar una instalación que ya utiliza el esquema actual, esta entrega se aplica reemplazando el WAR.

Las migraciones de entregas anteriores se mantienen en `sql/migrations`. Antes de actualizar una instalación antigua, comparar su estructura y aplicar las migraciones que correspondan a su versión. `sql/schema.sql` se utiliza al inicializar una base de desarrollo vacía. Un respaldo permite recuperar los datos ante una actualización fallida.

## Comprobaciones antes de publicar

```powershell
mvn verify
node --test tests/*.test.cjs
py scripts/Probar-MySql.py --toda-persistencia
py scripts/Probar-HappyPath.py --mantener
```

Revisar los reportes de cada ejecución. El ejecutor de MySQL crea y retira su propio contenedor de prueba. El ejecutor Selenium levanta una aplicación independiente en el puerto 8086 y conserva el entorno cuando se indica `--mantener`.

## Actualización cuando se autorice

1. Comprobar los cambios aprobados y la versión exacta que se quiere desplegar.
2. Generar un respaldo de la base existente.
3. Integrar las ramas aprobadas hacia `develop`, completar la revisión y promover la versión elegida a `main`.
4. Desplegar el WAR construido con sus dependencias. La clave JWT y las credenciales de MySQL, Gmail y Gemini pertenecen a la configuración privada del entorno.
5. Comprobar `/health/ready`, el acceso de los cuatro roles y una reserva completa.
6. Si falla la comprobación, volver al WAR anterior. Para cambios de esquema de otras entregas, seguir su procedimiento de reversión y el respaldo correspondiente.

## Verificación del circuit breaker

Las transiciones del circuito se registran con el nombre `reservarCita`. La prueba automatizada fuerza fallos controlados y comprueba apertura, rechazo, recuperación y reapertura. La aplicación conserva los límites de conexión y lectura de MySQL para las llamadas que ya están en curso. La protección de reservas se reinicia al arrancar cada instancia del servidor.
