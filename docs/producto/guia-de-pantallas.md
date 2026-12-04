# Guía de pantallas

Describe cómo deben verse y comportarse las pantallas de la aplicación: las reglas comunes, las reglas de validación de cada campo y lo que debe tener cada pantalla. Toda historia con pantalla se diseña y se revisa contra esta guía. Se acordó después del Sprint 3.

> **Diseño objetivo, no estado actual.** Algunas pantallas todavía no existen y otras cambiaron por decisiones posteriores. Ver [Estado de implementación](#estado-de-implementación).
>
> Cada pantalla tiene su imagen en [`pantallas/`](pantallas/). Las imágenes son estáticas: ver [Imágenes de las pantallas](#imágenes-de-las-pantallas) para saber cuándo y cómo se actualizan.

## Reglas para todas las pantallas

- Toda pantalla con sesión lleva el **encabezado común**: nombre del sistema, menú según el rol, usuario y rol, y el botón «Cerrar sesión» (formulario POST con CSRF).
- El menú solo muestra lo que el rol puede usar: **nunca un enlace que termine en 403**.
- Los estados se muestran con **texto e icono**, nunca solo con color.
- Las acciones que no se pueden deshacer (rechazar, revocar, sustituir) **piden confirmación**.
- Los mensajes de éxito o error van arriba del contenido; toda lista tiene un **estado vacío**.
- Botones de **al menos 44 px de alto**; texto con contraste mínimo de **4.5:1**.
- En el código: **sin estilos ni scripts en línea** (lo exige la CSP). Se usan clases de `titulos.css` y JavaScript en archivos `.js`.
- **Documento de identidad:** completo solo en las páginas internas y en la credencial PDF. En las páginas públicas va enmascarado: se ocultan todos los caracteres salvo los últimos 2 que no sean guion, y los guiones quedan en su lugar (`8-123-4567` → `•-•••-••67`).
- Páginas públicas: sin menú interno y pensadas primero para celular.
- Ninguna página debe terminar en la «Whitelabel Error Page» de Spring.

## Validación de datos (HU-4.7)

**Principios**

- Valida el servidor (Bean Validation y el servicio). `maxlength` y `pattern` del HTML solo ayudan al usuario.
- Se define lo permitido, no lo prohibido.
- Se normaliza antes de validar, comparar y guardar: sin espacios al inicio o al final, y los documentos en mayúsculas.
- Opciones fijas = `enum` en Java + restricción en la base de datos.
- Los textos guardados se muestran con `th:text`, nunca con `th:utext`.
- El error va junto al campo, en lenguaje simple.

**Reglas por campo** (mínimo–máximo de caracteres)

| Campo | Regla |
|---|---|
| Tipo de documento | Cédula o Pasaporte. |
| Cédula | 5–20. Tres bloques de letras o números separados por guion (`8-940-1000`, `PE-5-614`, `N-17-371`). Se guarda con guiones, en mayúsculas y sin ceros a la izquierda en los bloques numéricos. `89401000` se rechaza: sin guiones no se sabe dónde termina cada parte. Pendiente confirmar con Secretaría General los formatos PI y AV. |
| Pasaporte | 5–20. Letras y números; al escribir se aceptan espacios y guiones, pero se guarda en mayúsculas y sin ellos. |
| Nombre del graduado | 3–120. Letras (con tildes, ñ y ü), espacios, apóstrofo, guion y punto; los espacios dobles se reducen a uno. |
| Programa (antes «Nombre del título») | Un programa activo del catálogo oficial (HU-1.11), con nombre de 5–150 y único; el servidor lo compara sin distinguir mayúsculas y guarda el nombre del catálogo. |
| Motivo de revocación o sustitución | 10–500. |
| Búsqueda | Vacía o 2–100. Sin distinguir mayúsculas; las tildes cuentan (acordado el 16/11/2026, HU-1.8). |
| Usuario (filtro de auditoría) | Vacío o 3–50. Busca el texto contenido en el usuario, sin distinguir mayúsculas (acordado el 26/10/2026). |
| Filtros de estado, acción e idioma | Solo valores de su lista. |
| Fechas de auditoría | Válidas; «desde» no puede ser posterior a «hasta». «Hasta» incluye todo ese día (acordado el 26/10/2026). |
| Paginación | Página desde 1; tamaño 10, 20 o 50. La auditoría (P6) usa 20 por página (acordado el 26/10/2026) y la lista de títulos (P2), también (acordado el 16/11/2026). |
| Código de verificación | Sin espacios al inicio o al final y en minúsculas antes de buscar. UUID de 36 caracteres; si no cumple, «No encontrado» sin consultar la base de datos. |
| Estado, revisor, fechas e identificador | Los pone el servidor, nunca el formulario. |

## Identidad visual

Basada en `src/main/resources/static/css/titulos.css`. Público: personal administrativo de la universidad y verificadores externos.

![Guía visual: colores, estados, botones y tipografía](pantallas/00-guia-visual.png)

| Uso | Color |
|---|---|
| Primario (acciones, enlaces) | `#1d4ed8` |
| Institucional (encabezado, títulos) | `#17345c` |
| Texto | `#1e293b` |
| Texto secundario (ayudas) | `#64748b` |
| Fondo | `#f1f5f9` |
| Superficie (tarjetas) | `#ffffff` |
| Borde | `#dbe3ef` |
| Peligro (rechazar, revocar) | `#b91c1c` |

- **Estados del título:** Pendiente (ámbar, reloj), Aprobado/Vigente (verde, visto), Rechazado (rojo, X), Revocado (rojo, círculo tachado), Sustituido (índigo, flechas). Cada uno combina color, icono y texto.
- **Botones:** un solo botón primario por pantalla. La acción principal va a la derecha y «Cancelar», a su izquierda. Variantes: primario, secundario, peligro y confirmar peligro.
- **Tipografía:** Segoe UI. Título 32/700, sección 20/700, texto 16/400 y etiqueta 15/600.
- **Campos:** los obligatorios llevan asterisco; el error aparece junto al campo, con icono y texto.

## Pantallas

### P1 · Iniciar sesión
Ruta `/login` · Público · HU-1.2, HU-1.5, HU-4.6

![P1 · Iniciar sesión](pantallas/P1-iniciar-sesion.png)

- Nombre del sistema y de la institución.
- Usuario y contraseña, cada uno con su etiqueta.
- Botón «Ingresar».
- Mensaje de credenciales incorrectas (`?error`) y de sesión cerrada (`?logout`).
- Enlace a «Verificar un título» (público).
- Al ingresar, llevar a `/titulos`.
- **Modo demostración (HU-4.6, solo con el perfil demo):** franja «Modo demostración» arriba de la página y botones «Registrador» y «Aprobador» que llenan usuario y contraseña (la persona presiona «Ingresar»). Cada botón es un enlace que devuelve el formulario ya lleno, sin JavaScript (acordado el 16/11/2026). Sin el perfil demo no aparecen los botones ni existen los usuarios de prueba.

### P2 · Títulos
Ruta `/titulos` · Ambos roles · HU-1.3, HU-1.8, HU-1.10, HU-2.1

![P2 · Títulos](pantallas/P2-titulos.png)

- Encabezado común.
- Título de la página y botón «Registrar título» (solo REGISTRADOR).
- Mensajes de éxito o error.
- Búsqueda por nombre o documento del graduado, o por título, y filtro por estado.
- Tabla: Graduado, Tipo de documento, N.º de documento, Título, Fecha de registro, Estado (insignia) y «Ver».
- Estado vacío y paginación de 20 por página (volumen esperado: 30 000 graduados).

### P3 · Registrar título
Ruta `/titulos/nuevo` · Solo REGISTRADOR · HU-1.3, HU-1.9, HU-1.10, HU-1.11

![P3 · Registrar título](pantallas/P3-registrar-titulo.png)

- Encabezado común y ruta de navegación (Títulos › Registrar).
- Campos obligatorios marcados (*) con texto de ayuda.
- Documento de identidad: tipo (Cédula o Pasaporte) y número, según la validación de datos.
- Programa: campo con sugerencias de los programas activos del catálogo (lista `datalist` de HTML, sin JavaScript), sin distinguir mayúsculas; el servidor valida que el programa exista y esté activo (HU-1.11; acordado el 16/11/2026).
- Error junto al campo que falla, no solo arriba.
- Título duplicado (mismo documento y mismo programa): se rechaza, con enlace al registro existente.
- Documento ya registrado con otro nombre: aviso junto al campo del nombre.
- Aviso: el título queda PENDIENTE hasta que un aprobador lo revise.
- Botones «Cancelar» (secundario) y «Registrar título» (primario), a la derecha.

### P4 · Bandeja de revisión
Ruta `/titulos/pendientes` · Solo APROBADOR · HU-2.1

![P4 · Bandeja de revisión](pantallas/P4-bandeja-de-revision.png)

- Encabezado común con el contador de pendientes en el menú.
- Mensajes de éxito o error.
- Tabla: Graduado, Tipo de documento, N.º de documento, Título, Fecha de registro y acciones.
- Acciones: «Ver», «Aprobar» (primario) y «Rechazar» (peligro). «Rechazar» lleva a la página de confirmación.
- Estado vacío: «No hay títulos pendientes de revisión».

### P5 · Detalle del título
Ruta `/titulos/{id}` · Ambos roles (acciones según el rol) · HU-2.1, HU-2.2, HU-2.4, HU-2.5, HU-3.2

![P5 · Detalle del título](pantallas/P5-detalle-del-titulo.png)

- Encabezado común y ruta de navegación.
- Nombre del graduado e insignia de estado.
- Datos: tipo y número de documento (completo), programa (título), fecha de registro, revisado por, fecha de revisión e identificador (con botón para copiar).
- Credencial (solo APROBADO): vista del QR y «Descargar PDF».
- Acciones del APROBADOR según el estado: aprobar o rechazar si está PENDIENTE; revocar o sustituir si está APROBADO.
- Historial del título (HU-3.3).

### Página de confirmación
Se usa en rechazar (HU-2.7), revocar y sustituir (HU-3.2). Es una página propia y no un diálogo con JavaScript: abrirla (GET) no cambia nada y la acción se ejecuta con un POST con CSRF; así funciona con la CSP estricta y se prueba con MockMvc (acordado el 16/11/2026). La imagen muestra el diseño anterior, como diálogo; el contenido es el mismo.

![Página de confirmación](pantallas/C1-dialogo-de-confirmacion.png)

- Pregunta clara, con el nombre del graduado.
- Consecuencia: «Esta acción no se puede deshacer».
- Motivo obligatorio en revocar y sustituir.
- «Cancelar» con el foco inicial (atributo `autofocus`); el botón de peligro, a la derecha.

### P6 · Auditoría
Ruta `/auditoria` · Solo APROBADOR · HU-3.4 (consulta del registro de HU-3.3)

![P6 · Auditoría](pantallas/P6-auditoria.png)

- Encabezado común.
- Filtros: rango de fechas, acción y usuario.
- Tabla: Fecha y hora, Usuario, Acción, Título afectado (graduado · título) y Detalle, de lo más reciente a lo más antiguo.
- Solo lectura: no se edita ni se borra.
- Estado vacío («No hay eventos con esos filtros») y paginación de 20 por página, con «Anterior», «Siguiente» y «Mostrando X–Y de N».

### P7 · Verificar título (celular)
Ruta `/verificar` · Público · HU-3.1

![P7 · Verificar título (celular)](pantallas/P7-verificar-titulo.png)

- Nombre de la institución.
- Textos en español e inglés a la vez, sin selector de idioma (verificabilidad internacional; acordado el 26/10/2026, igual que P8).
- Campo para el código y botón «Verificar».
- Indicación de que el QR lleva directo al resultado.
- Sin menú interno ni datos del personal.

### P8 · Resultado de verificación (celular)
Ruta `/verificar/{código}` · Público · HU-3.1, HU-3.2

![P8 · Resultado de verificación (celular)](pantallas/P8-resultado-de-verificacion.png)

- Estado grande con icono: válido, revocado, sustituido, no coincide con la emisión (HU-2.8) o no encontrado.
- Solo datos mínimos: graduado, documento enmascarado (últimos 2 caracteres que no sean guion), título, institución, fecha de emisión, código y huella de integridad en 8 grupos de 8 caracteres (HU-2.8). En «No coincide con la emisión», solo el código y la fecha de la consulta.
- Fecha y hora de la consulta.
- Texto bilingüe ES / EN.
- Fechas como en la credencial, en los dos idiomas («10 de octubre de 2026 · October 10, 2026»); la consulta con la hora y la zona («hora de Panamá, UTC−5») (acordado el 26/10/2026).
- Nunca datos personales adicionales ni el motivo de una revocación o sustitución (HU-3.2).

### P9 · Página de error
Rutas: 403, 404 y 500 · Todos · HU-4.5

![P9 · Página de error](pantallas/P9-pagina-de-error.png)

- Encabezado común si hay sesión.
- Código y mensaje en lenguaje simple.
- Qué puede hacer el usuario (volver a Títulos, iniciar sesión).
- Sin detalles técnicos ni trazas del servidor.
- Reemplaza la «Whitelabel Error Page» de Spring.

### D1 · Credencial PDF
Generada con PDFBox y ZXing · HU-2.4, HU-2.5, HU-2.8

![D1 · Credencial PDF](pantallas/D1-credencial-pdf.png)

- Institución y título del documento.
- Nombre del graduado (con tildes) y título otorgado.
- Documento de identidad completo (cédula o pasaporte) debajo del nombre.
- Fecha de emisión e identificador.
- QR con la URL de verificación, sin datos personales, de al menos 2,5 cm con su margen blanco y la leyenda «Escanee para verificar» (HU-2.5).
- Huella de integridad (SHA-256) en letra pequeña, en 8 grupos de 8 caracteres (HU-2.8).
- Texto: «Verifique este título en …/verificar o escaneando el código QR».
- Fuentes estándar del PDF (Times y Helvetica), para no incrustar fuentes.

## Estado de implementación

**Actualizado:** cierre del Sprint 9 (03/12/2026).

| Pantalla | Estado | Diferencias con la guía |
|---|---|---|
| P1 · Iniciar sesión | Implementada | Página propia desde HU-1.5 (Sprint 8, PR #45), sin estilos en línea. HU-4.6 (Sprint 9, PR #58) incorpora la franja y los botones de acceso rápido con el perfil `demo`, los usuarios de demostración y la gestión de usuarios iniciales oficiales mediante variables de entorno. Fuera del perfil `demo`, no aparecen los accesos de demostración y se eliminan los usuarios reservados. |
| P2 · Títulos | Parcial | Con búsqueda por nombre, documento o título, filtro por estado y paginación de 20 (HU-1.8, Sprint 8, PR #47). Desde HU-2.6 (Sprint 9, PR #61), cada fila tiene «Ver» hacia el detalle y la credencial se descarga desde ahí. El estado se muestra como texto (`PENDIENTE`), sin insignia ni icono (sin historia asignada). |
| P3 · Registrar título | Implementada | El campo «Programa» (antes «Nombre del título») sugiere los programas activos del catálogo oficial con una lista `datalist` y el servidor solo acepta el nombre de un programa activo; si no, muestra «Elija un programa del catálogo» bajo el campo (HU-1.11, Sprint 10, PR #66 y #67). El duplicado se rechaza con el error bajo «Programa» y el enlace «Ver título existente» (HU-2.6, Sprint 9, PR #61). |
| P4 · Bandeja de revisión | Implementada | «Ver» lleva al detalle (HU-2.6, Sprint 9, PR #61). «Rechazar» usa el estilo de peligro y abre la página de confirmación (HU-2.7, PR #42). |
| Página de confirmación | Implementada | HU-2.7 (Sprint 8, PR #42). Muestra el título y el graduado, advierte que la acción no se puede deshacer y ofrece «Cancelar» y «Rechazar título». |
| P5 · Detalle | Implementada | HU-2.6 (Sprint 9, PR #61): datos, historial, «Descargar PDF» si está aprobado, y para el aprobador «Aprobar título», que vuelve al detalle, y «Rechazar título», que pasa por la página de confirmación. Sin el botón para copiar el identificador ni la vista del QR, que necesitan JavaScript o una dirección nueva y quedan como diseño objetivo (decisión del 16/11/2026). Desde HU-3.2 (Sprint 10, PR #64), el aprobador ve «Revocar título» y «Sustituir título» en un título aprobado; cada uno pasa por una página de confirmación con motivo obligatorio. |
| P6 · Auditoría | Implementada | HU-3.4 (Sprint 6, PR #35). Los filtros van uno debajo de otro en lugar de en una fila, y «Título afectado» enlaza al detalle desde HU-2.6 (Sprint 9, PR #61). |
| P7 y P8 · Verificación pública | Implementada | HU-3.1 (Sprint 6, PR #32). Desde T-3.1.4 (Sprint 7, PR #40), el documento muestra solo los últimos 2 caracteres. Desde HU-2.8 (Sprint 9, PR #55) muestra la huella de integridad y el estado «No coincide con la emisión» (HTTP 409). Desde HU-3.2 (Sprint 10, PR #64) muestra «Revocado · Revoked» y «Sustituido · Replaced» (HTTP 410), sin el motivo. |
| P9 · Página de error | Implementada | HU-4.5 (Sprint 8, PR #44). Páginas 403, 404 y 500 con el código real en cada respuesta y sin detalles técnicos; con sesión llevan el encabezado común. La verificación pública conserva su propia página de «No encontrado». |
| D1 · Credencial PDF | Implementada | Con el QR de la verificación pública (HU-2.5, PR #33) y la huella de integridad (HU-2.8, Sprint 9, PR #55). |

## Imágenes de las pantallas

Las imágenes muestran el **diseño objetivo** y se suben a mano a `docs/producto/pantallas/`, en PNG. Son estáticas: no cambian solas cuando cambia el diseño.

| Archivo | Muestra |
|---|---|
| `00-guia-visual.png` | Colores, estados, botones y tipografía |
| `P1-iniciar-sesion.png` | P1 · Iniciar sesión |
| `P2-titulos.png` | P2 · Títulos |
| `P3-registrar-titulo.png` | P3 · Registrar título |
| `P4-bandeja-de-revision.png` | P4 · Bandeja de revisión |
| `P5-detalle-del-titulo.png` | P5 · Detalle del título |
| `C1-dialogo-de-confirmacion.png` | Página de confirmación (la imagen muestra el diseño anterior, como diálogo) |
| `P6-auditoria.png` | P6 · Auditoría |
| `P7-verificar-titulo.png` | P7 · Verificar título (celular) |
| `P8-resultado-de-verificacion.png` | P8 · Resultado de verificación (celular) |
| `P9-pagina-de-error.png` | P9 · Página de error |
| `D1-credencial-pdf.png` | D1 · Credencial PDF |

Si una pantalla necesita más de una imagen (por ejemplo, con errores de validación), se agrega con un sufijo: `P3-registrar-titulo-errores.png`.

**Cuándo se actualiza una imagen:** cuando una historia refinada, una decisión del equipo o un Pull Request cambia el **diseño** de una pantalla: campos, columnas, botones, textos, colores o el paso de una pantalla a otra. Las diferencias temporales de implementación (por ejemplo, «Descargar PDF» en la lista hasta que exista el detalle) no cambian la imagen: se anotan en la tabla de estado.

**Cómo:**

1. Quien hace el cambio lo indica en su Pull Request, en «Acción requerida para el equipo».
2. El Product Owner reemplaza la imagen **con el mismo nombre de archivo**, para no romper los enlaces, y actualiza el texto de la pantalla en esta guía.
3. Mientras la imagen no se reemplace, la tabla de estado lo indica: «Imagen desactualizada: …».
