# Historias de usuario detalladas

Aquí vive el detalle de cada historia refinada: su redacción, sus **criterios de aceptación** y lo que el equipo acuerda para construirla y revisarla. El resumen de todas las historias está en el [Product Backlog](../product-backlog.md).

## Por qué están en el repositorio

Los criterios de aceptación son el acuerdo de qué significa «terminado» para cada historia. Si solo los conoce quien los escribió, nadie más puede construir ni revisar contra ellos. En el repositorio los ve todo el equipo, quedan en el historial y no dependen de la cuenta ni de la computadora de nadie.

## Cómo se usan

1. **Una sola vez, antes de su primera planificación:** el Product Owner refina la historia aquí con la plantilla de abajo, hasta que cumple la [Definición de Listo](../../proceso/como-trabajamos.md#definición-de-listo), y la sube en un Pull Request de documentación, que no necesita aprobación ([cómo trabajamos](../../proceso/como-trabajamos.md#pull-requests-de-documentación)). Una historia refinada no se vuelve a corregir, salvo que al dividirla en tareas o durante el sprint aparezca algo que la cambie.
2. **Al desarrollar:** cada Pull Request de la historia dice qué criterios cumple (CA1, CA2…).
3. **Al revisar:** el revisor comprueba cada criterio con sí o no.
4. **Al cerrar:** se actualizan la sección «Estado», las evidencias y el estado en el Product Backlog.

## Índice

| Historia | Título | Estado |
|---|---|---|
| [HU-4.7](HU-4.7.md) | Validación en el servidor | Completo (Sprint 5) |
| [HU-3.3](HU-3.3.md) | Registro de auditoría | Completo (Sprint 5) |
| [HU-4.10](HU-4.10.md) | Usuario técnico de Prometheus | Completo (Sprint 5) |
| [HU-2.4](HU-2.4.md) | Credencial PDF | Completo (Sprint 5) |
| [HU-2.5](HU-2.5.md) | QR en la credencial | Completo (Sprint 6) |
| [HU-3.1](HU-3.1.md) | Verificación pública | Completo (Sprint 6) |
| [HU-3.4](HU-3.4.md) | Consulta de la auditoría | Completo (Sprint 6) |
| [HU-3.5](HU-3.5.md) | Verificación para otros sistemas | Completo (Sprint 9) |
| [HU-4.11](HU-4.11.md) | Inicio de sesión sin error 404 | Completo (Sprint 6) |
| [HU-4.12](HU-4.12.md) | Indicador de papel evitado | Completo (Sprint 9) |
| [HU-1.5](HU-1.5.md) | Página de inicio de sesión propia | Completo (Sprint 8) |
| [HU-1.8](HU-1.8.md) | Búsqueda y paginación de títulos | Completo (Sprint 8) |
| [HU-1.11](HU-1.11.md) | Catálogo oficial de programas | Completo (Sprint 10) |
| [HU-2.6](HU-2.6.md) | Detalle del título | Completo (Sprint 9) |
| [HU-2.7](HU-2.7.md) | Página de confirmación antes de rechazar | Completo (Sprint 8) |
| [HU-2.8](HU-2.8.md) | Huella de integridad | Completo (Sprint 9) |
| [HU-3.2](HU-3.2.md) | Revocar o sustituir un título | Completo (Sprint 10) |
| [HU-4.5](HU-4.5.md) | Páginas de error propias | Completo (Sprint 8) |
| [HU-4.6](HU-4.6.md) | Modo demostración y usuarios iniciales | Completo (Sprint 9) |
| [HU-4.8](HU-4.8.md) | Pruebas de acceso por rol y cabeceras | Completo (Sprint 10) |
| [HU-4.9](HU-4.9.md) | CSP sin estilos en línea | Completo (Sprint 10) |

Todas las historias pendientes tienen su archivo. Las completadas antes del Sprint 5 no tienen archivo propio: su redacción está en el Product Backlog. Se agregan aquí cuando se vuelvan a tocar.

## Plantilla

Copia este bloque en `HU-X.Y.md` y completa cada sección:

```markdown
# HU-X.Y · Título corto

**Dueño: Nombre · Tipo · Pilar · Prioridad · Pts · Sprint N**

## Redacción
> Como [actor], quiero [qué] para [para qué].

**Redacción anterior:** (si cambió) · **Por qué cambió:** · **Aporte al MVP:**

## Criterios de aceptación
1. **CA1.** Algo que se comprueba con sí o no.

## Reglas de negocio
- …

## Validaciones
| Dato | Regla |
|---|---|

## Métricas QA
| Indicador | Cómo se mide | Herramienta | Meta |
|---|---|---|---|

## Riesgos
| Riesgo | Mitigación |
|---|---|

## Tareas
| Tarea | Qué se hace | Responsable | PR |
|---|---|---|---|

## Estado
Pendiente / En curso / Completo (Sprint N), con sus evidencias en docs/evidencias/.
```
