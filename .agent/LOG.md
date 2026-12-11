# Mantenimiento de FinanceApp

## 2026-12-11 · revisión inicial

- **Base `33b9019`:** `bash mvnw clean verify` pasó con JDK 21 y 0 pruebas. El JAR arrancó localmente y `/` y `/login.html` devolvieron HTTP 200.
- **Cambios:** cuatro pruebas nuevas: pago parcial, última cuota y rechazo de un pago adicional, vencimiento de fin de mes y arranque del login en un puerto local dinámico. Sin cambios en comportamiento, API ni esquema.
- **Validación:** cuatro pruebas pasaron, sin fallos; build exitoso. `node --check` verificó los cuatro scripts internos de HTML. No hay linter, cobertura ni CI configurados. No se completó un escaneo de CVEs.
- **Priorización (impacto / esfuerzo / riesgo, de 1 a 5):** precisión monetaria (5/4/4, [issue #1](https://github.com/Agusch05/financeapp/issues/1)); base de pruebas (4/2/1, incluida); CI (3/2/1, siguiente); exportación y persistencia (4/3/3, para una revisión posterior).
- **Comparativa:** [PROJECT.md](PROJECT.md) registra las referencias para importación/exportación, verificación automatizada y documentación.
- **Próximo paso:** revisar este PR antes de acumular cambios. Luego ampliar la cobertura de cuotas y habilitar CI en JDK 21. El repositorio sigue siendo una demo local, no una instalación para datos reales.
