# Visión del producto y MVP

## Qué es

**Títulos Universitarios Digitales** es una aplicación web para que una universidad registre, apruebe y emita títulos universitarios digitales. Además, cualquier persona (un empleador u otra institución) podrá comprobar si un título es auténtico y está vigente.

## La necesidad

Un título en papel es difícil de comprobar: quien lo recibe, sobre todo en otro país, depende de consultar a la universidad, y un documento alterado puede pasar por bueno. Del lado de la universidad, cada título debe registrarse con datos correctos y solo el personal autorizado puede emitirlo.

El cliente necesita garantizar tres cosas, y cada historia del [Product Backlog](product-backlog.md) responde a una o más:

| Pilar | Qué significa en el producto | Ejemplos |
|---|---|---|
| **Precisión** | Los datos del título son correctos, están normalizados y no se duplican. | Graduado identificado por documento (HU-1.10), validación en el servidor (HU-4.7) |
| **Seguridad** | Solo el personal autorizado actúa, cada acción queda registrada y la aplicación resiste ataques comunes. | Roles separados (HU-1.2, HU-1.9), registro de auditoría (HU-3.3), usuario técnico de Prometheus (HU-4.10) |
| **Verificabilidad internacional** | Un tercero puede comprobar el título sin pedirle nada a la universidad, también en inglés. | Identificador único (HU-2.2), credencial PDF (HU-2.4), QR (HU-2.5), verificación pública bilingüe (HU-3.1), hash de integridad (HU-2.8) |

## Usuarios y roles

| Rol | Quién es | Qué puede hacer |
|---|---|---|
| `REGISTRADOR` | Personal de la universidad que registra títulos | Registrar títulos, ver la lista y descargar la credencial de un título aprobado |
| `APROBADOR` | Personal de la universidad que revisa | Ver la lista, aprobar o rechazar títulos pendientes, descargar credenciales y consultar el registro de auditoría (HU-3.4) |
| `MONITOREO` | Usuario técnico de Prometheus (no es una persona) | Solo leer las métricas en `/actuator/**` |
| Verificador (sin cuenta) | Empleador, institución o el propio graduado | Consultar un título en la página pública, sin iniciar sesión (HU-3.1) |

**Separación de funciones:** quien registra un título no puede aprobarlo (HU-1.9).

## MVP

Se definió en la planificación del Sprint 5 (20/10/2026) como la cadena mínima que cubre los tres requisitos del cliente:

**registrar → aprobar → emitir la credencial → verificarla públicamente → saber quién hizo qué**

| Eslabón | Historias | Estado al cierre del Sprint 6 |
|---|---|---|
| Registrar | HU-1.1, HU-1.2, HU-1.3, HU-1.9, HU-1.10 y HU-4.7 | Completo |
| Aprobar | HU-2.1 y HU-2.2 | Completo |
| Emitir la credencial | HU-2.4 (PDF) y HU-2.5 (QR) | Completo (la huella de integridad queda pendiente en HU-2.8) |
| Verificar públicamente | HU-3.1 | Completo |
| Saber quién hizo qué | HU-3.3 (registro) y HU-3.4 (consulta) | Completo |
| Seguridad transversal | HU-4.3, HU-4.10 y HU-4.11 | Completo |

El MVP se completó al cierre del **Sprint 6** (29/10/2026). Las historias postergadas se completaron después, y el Product Backlog quedó completo en el **Sprint 10** (03/12/2026). Sus métricas de calidad, seguridad, trazabilidad y operación están en el [historial de sprints](../sprints/historial.md).

## Decisiones de alcance

- **Se priorizó en el Sprint 5** lo que protege y completa la cadena: el usuario técnico de Prometheus (HU-4.10), la validación en el servidor (HU-4.7), la credencial PDF (HU-2.4) y el registro de auditoría (HU-3.3).
- **Se postergó el hash de integridad en la planificación del Sprint 6:** HU-2.5 se dividió y el hash pasó a HU-2.8 (Sprint 7). Un hash impreso solo sirve si se puede comparar en la página de verificación (P8), que llegaba en el mismo sprint con HU-3.1; hacerlo después evita que una historia espere a otra. La cadena del MVP sigue completa: el QR lleva a la verificación pública, que muestra los datos oficiales para compararlos con la credencial.
- **Se postergó para después del MVP:** HU-2.8, HU-1.11 (catálogo de programas), HU-2.6 (detalle del título; mientras tanto, el PDF se descarga desde la lista), HU-1.5, HU-4.6, HU-1.8, HU-2.7, HU-3.2, HU-4.5, HU-4.8 y HU-4.9.
- **HU-2.4 cambió de actor:** la descarga la hace el personal autorizado, porque el graduado no tiene cuenta; el acceso público llegó con HU-3.1 (Sprint 6).
- **HU-3.3 subió a prioridad Alta,** porque la trazabilidad es parte del MVP.
- **El APROBADOR dejó de ver las métricas** (mínimo privilegio, 20/10/2026). Las métricas se consultan en Prometheus.
- **Nikto es una actividad fija del cierre** de cada sprint desde el Sprint 4 (por eso se retiró HU-4.2).
- **Refinamiento del Sprint 7** (16/11/2026): las 11 historias pendientes quedaron refinadas en [`historias/`](historias/README.md). Decisiones principales:
  - **Huella de integridad (HU-2.8):** se guarda al aprobar y la verificación avisa si los datos del título cambiaron después de la emisión. Una huella impresa no detecta un PDF editado (basta con copiarla); eso lo detecta la comparación de datos de HU-3.1. Calcularla con una clave secreta (HMAC) queda como mejora.
  - **Sin JavaScript por ahora:** la confirmación de acciones es una página (HU-2.7 y HU-3.2), los botones del modo demostración son enlaces (HU-4.6) y el programa se elige con sugerencias de HTML (HU-1.11). El detalle (HU-2.6) no tiene botón para copiar ni vista del QR.
  - **Sustituir sin enlace (HU-3.2):** el título viejo se marca como sustituido y el corregido se registra y aprueba como uno nuevo; la regla de duplicados deja de contar los títulos rechazados, revocados y sustituidos.
  - **Catálogo completo (HU-1.11):** todos los programas de la oferta académica oficial de 2025 de la universidad, en un archivo de datos del repositorio.
  - **Usuarios iniciales por variables de entorno (HU-4.6):** fuera del modo demostración no existen usuarios de prueba.
  - **Búsqueda (HU-1.8):** sin distinguir mayúsculas, pero las tildes cuentan; 20 por página.

## Calendario

Son 10 sprints de una semana. El MVP se completó en el Sprint 6 y la entrega del producto es en la primera semana de diciembre de 2026. El historial está en [sprints/historial.md](../sprints/historial.md).
