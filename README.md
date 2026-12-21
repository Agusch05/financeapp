# FinanceApp

Aplicación web de finanzas personales para registrar ingresos, gastos, categorías y deudas. Incluye un panel de saldos y gráficos, seguimiento de cuotas y una agenda financiera en el perfil.

## Ejecutar en tu computadora

Necesitás **JDK 21** (`java -version` y `javac -version`). El proyecto usa **Spring Boot 4.0.3**, Maven Wrapper, Spring Data JPA y un frontend de HTML, CSS, JavaScript y Chart.js. No necesitás instalar Maven ni abrir archivos HTML por separado.

```bash
git clone https://github.com/Agusch05/financeapp.git
cd financeapp
bash mvnw spring-boot:run
```

En Windows, ejecutá `mvnw.cmd spring-boot:run` en CMD o `.\mvnw.cmd spring-boot:run` en PowerShell. Abrí <http://localhost:8080/login.html> y registrá una cuenta de prueba. El modo local guarda los datos en **H2 en memoria**: se pierden al reiniciar.

Para correr las pruebas y armar el JAR:

```bash
bash mvnw clean verify
```

En Windows, el equivalente es `mvnw.cmd clean verify` en CMD. El pipeline [Verify deployment](.github/workflows/verify-deployment.yml) usa Docker y un PostgreSQL descartable; comprueba que dos cuentas estén aisladas y que sus registros persistan tras un reinicio.

Las fechas de pago y los recordatorios del servidor usan `America/Montevideo` por defecto, independientemente de la zona del contenedor. Para otra instalación, se puede configurar `FINANCEAPP_TIME_ZONE` con una zona IANA válida (por ejemplo, `Europe/Madrid`). Esto no modifica fechas ya guardadas. Los formularios siguen tomando el día local del navegador.

Para las pruebas del dashboard y de la agenda de Perfil, con Node.js 22 o posterior: `node --test src/test/js/*.test.cjs`. Usan datos sintéticos y no precisan levantar la app.

## Entender el despliegue con Render y Neon

Render ejecuta la app mediante el [Dockerfile](Dockerfile). Neon aloja PostgreSQL fuera del contenedor, de modo que reiniciar o volver a desplegar la app no borra los registros de la base. La app usa sesiones del servidor y guarda contraseñas con hash BCrypt; el perfil `prod` exige HTTPS para las cookies de sesión.

1. En [Neon](https://neon.com/docs/connect/connect-from-any-app), consultá el host, la base y el rol desde **Connect**.
2. En el servicio Docker de **Render**, configurá estas variables:

   | Variable | Valor |
   | --- | --- |
   | `SPRING_PROFILES_ACTIVE` | `prod` |
   | `DB_JDBC_URL` | `jdbc:postgresql://HOST/BASE?sslmode=require`, sustituyendo los marcadores por los datos de Neon |
   | `DB_USER` | Rol de PostgreSQL |
   | `DB_PASSWORD` | Contraseña del rol, solo en Render |

   Render asigna el puerto y el contenedor lo toma de `PORT`. La ruta de salud configurada es `/login.html`. No incluyas el usuario ni la contraseña dentro de la URL JDBC ni publiques capturas o cadenas de conexión con credenciales.
3. En ese servicio, verificá qué rama o commit se va a desplegar. Si se creó desde la URL pública del repositorio, actualizalo desde [Manual Deploy](https://render.com/docs/deploys#manual-deploys) en el panel. Revisá el estado del despliegue y que `/login.html` abra por HTTPS. Para pruebas con datos, usá una base y cuentas de prueba separadas de producción.

La configuración declarativa está en [render.yaml](render.yaml). El perfil `prod` permite que Hibernate actualice el esquema; antes de un cambio que afecte datos guardados, revisá la migración y el respaldo.
