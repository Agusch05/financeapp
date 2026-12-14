# Mantenimiento de FinanceApp

## 2026-12-11 · revisión inicial

- **Base `33b9019`:** `bash mvnw clean verify` pasó con JDK 21 y 0 pruebas. El JAR arrancó localmente y `/` y `/login.html` devolvieron HTTP 200.
- **Cambios:** cuatro pruebas nuevas: pago parcial, última cuota y rechazo de un pago adicional, vencimiento de fin de mes y arranque del login en un puerto local dinámico. Sin cambios en comportamiento, API ni esquema.
- **Validación:** cuatro pruebas pasaron, sin fallos; build exitoso. `node --check` verificó los cuatro scripts internos de HTML. No hay linter, cobertura ni CI configurados. No se completó un escaneo de CVEs.
- **Priorización (impacto / esfuerzo / riesgo, de 1 a 5):** precisión monetaria (5/4/4, [issue #1](https://github.com/Agusch05/financeapp/issues/1)); base de pruebas (4/2/1, incluida); CI (3/2/1, siguiente); exportación y persistencia (4/3/3, para una revisión posterior).
- **Comparativa:** [PROJECT.md](PROJECT.md) registra las referencias para importación/exportación, verificación automatizada y documentación.
- **Próximo paso:** revisar este PR antes de acumular cambios. Luego ampliar la cobertura de cuotas y habilitar CI en JDK 21. El repositorio sigue siendo una demo local, no una instalación para datos reales.

## 2026-12-12 · guía local y despliegue

- **Base `f0862b8`:** avance rápido local desde `main2` para incorporar los dos cambios de Perfil ya presentes en `main`, antes de editar. No se modificó `main`.
- **Qué cambió:** el README documenta Java 21, ejecución local con H2, pruebas y el proceso manual de Render + Neon con marcadores en lugar de credenciales. Se actualizó el mapa de proyecto con el perfil PostgreSQL, las sesiones y el CI que ya existen. Sin cambios de ejecución, API, esquema ni despliegue. Para revertir, revertir el commit de documentación en `main2`.
- **Validación:** `clean verify` pasó en la base y tras editar (4 pruebas, 0 fallos; incluye HTTP 200 de login local). `node --check` pasó para 2 archivos JavaScript y 5 scripts embebidos. No se ejecutó localmente el workflow Docker/PostgreSQL, no se hicieron pruebas en producción y no se completó un escaneo de CVEs.
- **Prioridad (impacto / esfuerzo / riesgo):** guía (4/1/1, completada); precisión monetaria (5/4/4, [issue #1](https://github.com/Agusch05/financeapp/issues/1)); reglas de fin de mes y validación de cuotas (4/2/2, pendiente). Para preservar datos, definir reglas y casos de prueba antes de cambiar cálculos o esquema.
- **Comparativa:** [Actual Budget](https://actualbudget.org/docs/transactions/importing/) y [Firefly III](https://github.com/firefly-iii/data-importer) sirven como referencias de manejo de archivos; el proyecto aún no documenta un flujo de importación/exportación. [FinTrack](https://github.com/icastanon/fintrack-platform) sirve como referencia de documentación y verificación automatizada en Java/Spring; el proyecto ya tiene CI de arranque y persistencia, no cobertura configurada.

## 2026-12-13 · fechas del dashboard

- **Base `82ba3d1`:** `main2` ya incluía `main`; no hizo falta sincronizar. `clean verify` con JDK 21: cuatro pruebas sin fallos.
- **Cambio:** los campos de ingresos y gastos usan el día local del navegador en vez del UTC. Una deuda nueva toma su fecha elegida (o el día local) como base del fin estimado, ajustado al último día si el mes es más corto. Se retiró el volcado de la deuda nueva en la consola. No se cambió la lógica de cobro, el importe de las cuotas, la API ni los datos existentes. Para revertir, revertir el commit en `main2`.
- **Validación:** tres casos de fecha fallaban sobre el dashboard anterior y pasan con el cambio (medianoche UTC, fin de mes bisiesto y cambio de año). También pasa la prueba que confirma el rechazo de montos cero y negativos y se comprueba que se mantienen los valores decimales enviados. Total: cuatro pruebas JS y cuatro Maven, sin fallos; build y sintaxis de los JS pasan. No se probó en producción ni se ejecutó localmente el workflow Docker/PostgreSQL.
- **Prioridad (impacto / esfuerzo / riesgo):** fechas de formularios (4/2/1, resuelto); reglas de fechas del servidor y de recordatorios (4/3/3, requiere definir zona de negocio y calendario); precisión monetaria (5/4/4, [issue #1](https://github.com/Agusch05/financeapp/issues/1)).
- **Referencias:** [Actual Budget](https://actualbudget.org/docs/transactions/importing/) distingue fechas de sus formatos de importación, práctica útil para un futuro CSV. [Firefly III](https://github.com/firefly-iii/data-importer) separa importación del registro manual. [FinTrack](https://github.com/icastanon/fintrack-platform) sigue como referencia para ampliar pruebas reproducibles. No se cambió CI ni se midieron cobertura o CVEs hoy.

## 2026-12-14 · pruebas del dashboard en CI

- **Base `b29048c`:** `main2` ya incluía `main`. La [última ejecución de Verify deployment](https://github.com/Agusch05/financeapp/actions/runs/49101353802) estaba en verde y las cuatro pruebas JS pasaron localmente; el workflow aún no las corría.
- **Cambio:** se agregó al workflow existente un job independiente de Node 24 para las regresiones de fechas. No instala paquetes ni usa secretos, y no modifica el job de Docker y PostgreSQL descartable. No cambia la app, datos ni despliegues. Para revertir, revertir este commit en `main2`.
- **Validación:** las cuatro pruebas JS pasan en Node 24 local; el YAML se analizó y el job preexistente se comparó íntegramente con la base. La ejecución de GitHub Actions del nuevo commit debe verificarse por separado.
- **Prioridad (impacto / esfuerzo / riesgo):** puerta de regresión del dashboard (3/1/1, incluida); precisión monetaria (5/4/4, [issue #1](https://github.com/Agusch05/financeapp/issues/1)); revisar reglas de calendario y recordatorios antes de cambiar su comportamiento. Se mantiene la comparativa y las referencias de [PROJECT.md](PROJECT.md), sin duplicar pipelines ni evaluar producción.
