# API de verificación para otros sistemas

HU-3.5 · T-3.5.2 (CA7). Esta dirección permite que un sistema de otra institución o empresa (por ejemplo, de contratación o admisión) compruebe un título con su código de verificación, sin abrir la página y sin cuenta.

## Dirección

```
GET /api/verificar/{código}
```

- `{código}` es el código de verificación de la credencial (un UUID de 36 caracteres, como `aaaaaaaa-1111-4111-8111-111111111111`). Se acepta con mayúsculas o espacios en los extremos.
- No requiere sesión ni credenciales.
- Solo acepta `GET`. Cualquier otro método responde 405.
- No habilita CORS: un navegador de otro sitio no puede leer la respuesta desde JavaScript; la consulta se hace desde el servidor del otro sistema.

## Reglas

La API usa el mismo servicio que la página pública `/verificar/{código}` (`VerificacionService.consultar`), así que decide igual:

- Se verifican los títulos APROBADOS. Uno REVOCADO o SUSTITUIDO (HU-3.2) responde 410 con su estado.
- Un código con formato inválido, inexistente o de un título que no está aprobado (pendiente o rechazado) da la misma respuesta (404), para no revelar qué códigos existen.
- Si los datos del título ya no coinciden con su huella de integridad (HU-2.8), responde 409 sin los datos del título.
- El documento del graduado siempre sale enmascarado. No se devuelven el documento completo, quién aprobó ni el id interno.

## Respuesta 200 (título válido)

```json
{
  "valido": true,
  "graduado": "Nombre del Graduado",
  "tipoDocumento": "Cédula",
  "documentoEnmascarado": "•-•••-•01",
  "titulo": "Licenciatura en Ingeniería de Software",
  "institucion": "Universidad Tecnológica de Panamá",
  "fechaEmision": "2026-10-10",
  "codigo": "aaaaaaaa-1111-4111-8111-111111111111",
  "fechaConsulta": "2026-12-01T14:30:12-05:00",
  "huella": "<64 caracteres hexadecimales en minúsculas>"
}
```

- `fechaEmision`: fecha de aprobación del título, `AAAA-MM-DD`.
- `fechaConsulta`: momento de la consulta en ISO 8601, con la hora de Panamá (-05:00).
- `huella`: huella de integridad SHA-256 del título (HU-2.8), los 64 caracteres en minúsculas y sin espacios. Es la misma que imprime la credencial, agrupada de 8 en 8.

## Respuesta 404 (no encontrado)

```json
{ "valido": false, "mensaje": "No encontrado · Not found" }
```

El cuerpo no repite el código recibido.

## Respuesta 409 (no coincide con la emisión)

```json
{ "valido": false, "mensaje": "No coincide con la emisión · Does not match the issued record" }
```

El título existe y está aprobado, pero sus datos cambiaron después de emitirlo. Le permite al otro sistema distinguir «no existe» de «existe, pero sus datos cambiaron».

## Respuesta 410 (revocado o sustituido)

```json
{
  "valido": false,
  "estado": "REVOCADO",
  "mensaje": "Revocado · Revoked",
  "graduado": "Nombre del graduado",
  "tipoDocumento": "Cédula",
  "documentoEnmascarado": "•-•••-••67",
  "titulo": "Licenciatura en Ingeniería de Software",
  "institucion": "Universidad Tecnológica de Panamá",
  "fechaEmision": "2026-10-10",
  "codigo": "aaaaaaaa-1111-4111-8111-111111111111",
  "fechaCambio": "2026-12-03",
  "fechaConsulta": "2026-12-03T11:27:12-05:00"
}
```

- `estado`: `REVOCADO` o `SUSTITUIDO`. Con `SUSTITUIDO`, el `mensaje` es «Sustituido · Replaced — Pida al graduado la credencial vigente · Ask the graduate for the current credential».
- `fechaCambio`: día de la revocación o sustitución, `AAAA-MM-DD`, en hora de Panamá.
- No lleva la huella y nunca el motivo: el motivo es interno.
- El estado se decide antes que la huella: un título revocado responde 410 aunque sus datos hayan cambiado.

## Códigos de estado

| Código | Cuándo |
|---|---|
| 200 | El título existe y está APROBADO. |
| 404 | Código con formato inválido, inexistente, o de un título que no está APROBADO. |
| 409 | El título está APROBADO, pero sus datos no coinciden con su huella de integridad. |
| 410 | El título está REVOCADO o SUSTITUIDO (HU-3.2). |
| 405 | Se usó un método distinto de GET. |

## Encabezados

Todas las respuestas llevan:

- `Cache-Control: no-store`: la respuesta cambia con cada consulta y no debe guardarse en caché.
- `X-Robots-Tag: noindex`: los buscadores no deben indexarla.

## Ejemplo con curl

```
curl -i http://localhost:8080/api/verificar/aaaaaaaa-1111-4111-8111-111111111111
```

## Pruebas

`VerificacionApiIntegracionTest` cubre los criterios CA1 a CA6 `VerificacionApiHuellaIntegracionTest`, la huella y el 409, y `VerificacionRevocadoIntegracionTest`, el 410 de revocados y sustituidos (HU-3.2).
