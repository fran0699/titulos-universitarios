# HU-4.8 · Pruebas de acceso por rol y cabeceras de seguridad

**Dueño: Carolina Rodriguez · Técnica · Seguridad · Prioridad Media · 3 pts · Sprint 10**

## Redacción

> Como equipo, queremos pruebas de integración con MockMvc de las reglas por rol y de las cabeceras de seguridad, para detectar automáticamente si un cambio abre un acceso indebido.

**Redacción anterior:** sin cambios.

**Aporte al producto:** Hoy la tabla «Rutas y acceso» de [arquitectura y seguridad](../../tecnico/arquitectura-y-seguridad.md#rutas-y-acceso) se comprobó a mano con curl (HU-4.10 y HU-4.11). Con esta historia, CircleCI la comprueba en cada Pull Request.

## Criterios de aceptación

1. **CA1.** Una prueba parametrizada recorre todas las rutas de la tabla «Rutas y acceso» que existan en main al desarrollar la historia, con los cuatro perfiles (REGISTRADOR, APROBADOR, MONITOREO y sin sesión), y comprueba la respuesta esperada de cada combinación (página, 403, ida al inicio de sesión o 401).
2. **CA2.** Las rutas POST se prueban con token CSRF, y además se comprueba que sin el token se rechazan.
3. **CA3.** Se comprueba que HTTP Basic no sirve para entrar a las pantallas ([HU-4.10](HU-4.10.md)).
4. **CA4.** Se comprueban las cabeceras de seguridad configuradas (CSP, Referrer-Policy, Permissions-Policy, X-Content-Type-Options y X-Frame-Options) en una pantalla, en una página pública y en `/actuator/**`.
5. **CA5.** Los valores esperados están en un solo lugar de la prueba, con el mismo orden de la tabla del documento, para que se puedan comparar fila por fila.
6. **CA6.** Todo corre en CircleCI y con `.\mvnw.cmd clean test` en cada computadora, sin pasos manuales.

## Reglas de negocio

- La tabla del documento y la prueba dicen lo mismo: si una cambia, la otra se cambia en el mismo Pull Request.
- Toda historia que agregue una ruta agrega su caso a esta prueba (se propone sumarlo a la Definición de Terminado cuando esta historia esté en main).

## Validaciones

No aplica: la historia solo agrega pruebas.

## Métricas QA

| Indicador | Cómo se mide | Herramienta | Meta |
|---|---|---|---|
| Cobertura de la tabla de acceso | Rutas de la tabla con su prueba ÷ rutas de la tabla. | JUnit | 100 % |
| Combinaciones verificadas | Combinaciones ruta × perfil que responden lo esperado ÷ probadas. | JUnit (MockMvc) | 100 % |
| Cabeceras | Cabeceras esperadas presentes ÷ esperadas, en los tres tipos de página. | JUnit (MockMvc) | 100 % |

## Riesgos

| Riesgo | Mitigación |
|---|---|
| Repetir pruebas que ya existen (HU-3.4, HU-4.10 y HU-4.11). | Revisar esas pruebas antes de empezar; esta historia cubre la tabla completa y no las repite. |
| Otras historias del mismo sprint agregan rutas y la prueba queda incompleta. | Regla de negocio: cada historia agrega su caso; quien fusione después trae main. |
| La prueba depende de los usuarios de prueba, que [HU-4.6](HU-4.6.md) deja solo en modo demostración. | Usar usuarios simulados de Spring Security (`@WithMockUser`) o crearlos en la propia prueba. |

## Dependencias

- Ninguna historia pendiente.
- Las rutas de [HU-2.6](HU-2.6.md) y [HU-2.7](HU-2.7.md) ya están en main y entran en la prueba.
- **Acuerdo entre [HU-3.2](HU-3.2.md) y [HU-4.8](HU-4.8.md)** (planificación del Sprint 10): HU-3.2 agrega sus rutas a la tabla «Rutas y acceso» de [arquitectura y seguridad](../../tecnico/arquitectura-y-seguridad.md#rutas-y-acceso). Si HU-3.2 entra a main antes que HU-4.8, la dueña de HU-4.8 incluye esas rutas en su prueba al traer main; si entra después, la dueña de HU-3.2 agrega sus casos a la prueba de HU-4.8.
- **Acuerdo entre [HU-4.8](HU-4.8.md) y [HU-4.9](HU-4.9.md)** (planificación del Sprint 10): la prueba de las cabeceras de HU-4.8 (CA4) compara la CSP con el valor que tenga main. Si HU-4.9 entra después, su dueño deja en esa prueba el valor nuevo; si entra antes, HU-4.8 prueba ese valor.

## Tareas

| Tarea | Qué se hace | Responsable | PR |
|---|---|---|---|
| T-4.8.1 | Prueba parametrizada de la tabla de acceso, con CSRF y HTTP Basic (CA1 a CA3, CA5 y CA6). | Carolina Rodriguez | #68 |
| T-4.8.2 | Prueba de las cabeceras (CA4) y evidencia (salida de las pruebas en CircleCI). | Carolina Rodriguez | #68 |

## Estado

Completo (S10). PR #68. Evidencias: [pruebas en local](../../evidencias/HU-4.8-pruebas-locales.png) y [CircleCI](../../evidencias/HU-4.8-circleci.png).
