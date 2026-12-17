# FinanceApp: mapa del proyecto

## Stack y comandos

- Java **21**, Spring Boot **4.0.3** (`pom.xml`), Spring MVC, Spring Data JPA/Hibernate y persistencia H2 en memoria (local) o PostgreSQL (perfil prod).
- Maven Wrapper 3.9.12. Usar `bash mvnw test`, `bash mvnw clean verify` o `bash mvnw spring-boot:run`; en Windows, `mvnw.cmd`. Se necesita JDK 21, incluido `javac`. El wrapper Unix no tiene bit de ejecución en la base auditada.
- El frontend se sirve desde `src/main/resources/static/`: HTML, CSS, JavaScript sin framework y Chart.js. Para el uso local, abrir <http://localhost:8080/>. No hay build de frontend ni linter configurado.
- CI: [Verify deployment](../.github/workflows/verify-deployment.yml) construye la imagen Docker y ejecuta una prueba de aislamiento y persistencia con PostgreSQL descartable. El mismo workflow ejecuta las pruebas JS del dashboard y de la agenda de Perfil mediante `node --test src/test/js/*.test.cjs` en un job independiente de Node 24. No hay scripts de cobertura configurados. El despliegue manual con Render y Neon está descrito en el [README](../README.md).

## Estructura y funciones

- `controller/`, `service/`, `repository/`, `model/` separan API, lógica, persistencia y entidades.
- Registro e inicio de sesión con sesiones del servidor, protección CSRF y contraseñas con hash BCrypt; dashboard para gastos por categoría, ingresos, saldo, deudas, cuotas, historial de pagos y avisos. Perfil con agenda y personalización de colores. No se verificó soporte de múltiples monedas, presupuestos ni importación/exportación.
- El navegador llama a la API REST mediante Fetch. H2 no conserva transacciones al reiniciar. No usar datos financieros reales en este entorno.
- Para probar cambios nuevos, usar solo cuentas y datos sintéticos fuera de producción. No tocar credenciales ni revisar datos reales en la tarea diaria.

## Prioridades

- Definir contratos de precisión monetaria y de cuotas antes de cambiar tipos o esquema.
- Agregar pruebas para pagos, saldos, validación y fechas de fin de mes, dentro del pipeline existente.
- Local y prod ya están separados; falta definir exportación y restauración.
- Unificar el cálculo de cuotas y formatear moneda explícitamente.

## Referencias

| Proyecto | Práctica comparable | Qué valdría la pena adoptar |
| --- | --- | --- |
| [Actual Budget](https://github.com/actualbudget/actual) (TypeScript/MIT; activo en diciembre de 2026) | [Importación de archivos](https://actualbudget.org/docs/transactions/importing/) y [notas de versión](https://actualbudget.org/docs/releases/) | Empezar por exportación CSV de datos de prueba y decidir luego cómo evitar duplicados al importar. Esfuerzo medio. |
| [Firefly III](https://github.com/firefly-iii/firefly-iii) (PHP/AGPL; activo en diciembre de 2026) | Presupuestos y [datos importados por un componente separado](https://github.com/firefly-iii/data-importer) | Mantener la importación separada del registro manual y evitar replicar toda su arquitectura. Esfuerzo medio/alto. |
| [FinTrack](https://github.com/icastanon/fintrack-platform) (Java 21/Spring, Apache-2.0; último push verificado en agosto de 2026) | Referente cercano en stack, con CI y pruebas; usa un enfoque modular/eventos innecesario para esta etapa | Adoptar verificaciones reproducibles y documentación para contribuciones sin incorporar servicios extra. Esfuerzo bajo/medio. |
