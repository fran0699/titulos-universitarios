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

- Solo los títulos en estado APROBADO se verifican.
- Un código con formato inválido, inexistente o de un título que no está aprobado da la misma respuesta (404), para no revelar qué códigos existen.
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
  "fechaConsulta": "2026-12-01T14:30:12-05:00"
}
```

- `fechaEmision`: fecha de aprobación del título, `AAAA-MM-DD`.
- `fechaConsulta`: momento de la consulta en ISO 8601, con la hora de Panamá (-05:00).

## Respuesta 404 (no encontrado)

```json
{ "valido": false, "mensaje": "No encontrado · Not found" }
```

El cuerpo no repite el código recibido.

## Códigos de estado

| Código | Cuándo |
|---|---|
| 200 | El título existe y está APROBADO. |
| 404 | Código con formato inválido, inexistente, o de un título que no está APROBADO. |
| 405 | Se usó un método distinto de GET. |

## Encabezados

Todas las respuestas llevan:

- `Cache-Control: no-store`: la respuesta cambia con cada consulta y no debe guardarse en caché.
- `X-Robots-Tag: noindex`: los buscadores no deben indexarla.

## Ejemplo con curl

```
curl -i http://localhost:8080/api/verificar/aaaaaaaa-1111-4111-8111-111111111111
```

## Cuando entren HU-3.2 y HU-2.8

Está acordado en la planificación del Sprint 9:

- Con la huella de integridad (HU-2.8), la respuesta 200 incluirá `huella` (64 caracteres en minúsculas) y un título cuya huella no coincida responderá 409 con `{"valido":false,"mensaje":"No coincide con la emisión · Does not match the issued record"}`.
- Con HU-3.2 (revocado y sustituido), la respuesta incluirá el estado del título.

Esta página se actualiza cuando esos cambios lleguen a `main`.

## Pruebas

`VerificacionApiIntegracionTest` cubre los criterios CA1 a CA6.
