        package pa.edu.utp.titulos_universitarios;

        import java.security.Principal;
        import java.util.HashMap;
        import java.util.Map;

        import org.springframework.http.ContentDisposition;
        import org.springframework.http.HttpHeaders;
        import org.springframework.http.MediaType;
        import org.springframework.data.domain.Page;
        import org.springframework.http.ResponseEntity;
        import org.springframework.stereotype.Controller;
        import org.springframework.ui.Model;
        import org.springframework.web.bind.annotation.GetMapping;
        import org.springframework.web.bind.annotation.PathVariable;
        import org.springframework.web.bind.annotation.PostMapping;
        import org.springframework.web.bind.annotation.RequestMapping;
        import org.springframework.web.bind.annotation.RequestParam;
        import org.springframework.web.servlet.mvc.support.RedirectAttributes;
        import jakarta.validation.Valid;
        import org.springframework.validation.BindingResult;
        import org.springframework.web.bind.annotation.ModelAttribute;

        import pa.edu.utp.titulos_universitarios.entity.Graduado;
        import pa.edu.utp.titulos_universitarios.entity.TipoDocumento;
        import org.springframework.security.core.Authentication;

        @Controller
        @RequestMapping("/titulos")
        public class TituloController {

            private final TituloService tituloService;
            private final TituloConsultaService tituloConsultaService;
            private final AuditoriaConsultaService auditoriaConsultaService;

            public TituloController(
                    TituloService tituloService,
                    TituloConsultaService tituloConsultaService,
                    AuditoriaConsultaService auditoriaConsultaService) {
                this.tituloService = tituloService;
                this.tituloConsultaService = tituloConsultaService;
                this.auditoriaConsultaService = auditoriaConsultaService;
            }

            // T-1.8.2 (HU-1.8): lista con búsqueda, filtro por estado y paginación.
            // Mismo diseño que /auditoria (HU-3.4): los datos que no se pueden leer
            // (estado, página) se rechazan aquí; la búsqueda la valida el servicio.
            // En ambos casos el error se muestra junto al campo y no se consulta la
            // base de datos (CA4).
            @GetMapping
            public String mostrarLista(
                    @RequestParam(required = false) String q,
                    @RequestParam(required = false) String estado,
                    @RequestParam(defaultValue = "1") String pagina,
                    Model model) {

                Map<String, String> errores = new HashMap<>();

                EstadoTitulo estadoSeleccionado = convertirEstado(estado, errores);
                int paginaActual = convertirPagina(pagina, errores);

                Page<Titulo> resultados = Page.empty();

                if (errores.isEmpty()) {
                    try {
                        resultados = tituloConsultaService.buscar(
                                q, estadoSeleccionado, paginaActual);

                    } catch (TituloValidationException exception) {
                        errores.put(exception.getCampo(), exception.getMessage());
                    }
                }

                if (!errores.isEmpty()) {
                    resultados = Page.empty();
                    paginaActual = 1;
                }

                boolean hayFiltros = (q != null && !q.isBlank())
                        || (estado != null && !estado.isBlank());

                model.addAttribute("q", q);
                model.addAttribute("estadoValor", estado);
                model.addAttribute("estados", EstadoTitulo.values());
                model.addAttribute("hayFiltros", hayFiltros);
                model.addAttribute("errores", errores);
                model.addAttribute("resultados", resultados);
                model.addAttribute("paginaActual", paginaActual);

                return "titulos/lista";
            }


            // HU-2.6: muestra el detalle y el historial de un título.
            @GetMapping("/{id}")
            public String mostrarDetalle(
                    @PathVariable String id,
                    Model model,
                    RedirectAttributes redirectAttributes,
                    Authentication authentication) {

                try {
                    Long tituloId = Long.parseLong(id);

                    if (tituloId <= 0) {
                        throw new IllegalArgumentException();
                    }

                    Titulo titulo = tituloService.obtenerDetalle(tituloId)
                            .orElseThrow(() -> new IllegalArgumentException());

                    model.addAttribute("titulo", titulo);

                    model.addAttribute(
                            "historial",
                            auditoriaConsultaService.historialPorTitulo(tituloId));

                    // Identifica si el usuario tiene el rol de aprobador.
                    boolean esAprobador = authentication.getAuthorities().stream()
                            .anyMatch(autoridad ->
                                    autoridad.getAuthority().equals("ROLE_APROBADOR"));

                    model.addAttribute("esAprobador", esAprobador);

                    return "titulos/detalle";

                } catch (IllegalArgumentException exception) {

                    redirectAttributes.addFlashAttribute(
                            "error",
                            "El título solicitado no existe");

                    return "redirect:/titulos";
                }
            }


            private EstadoTitulo convertirEstado(
                    String valor, Map<String, String> errores) {

                if (valor == null || valor.isBlank()) {
                    return null;
                }

                try {
                    return EstadoTitulo.valueOf(valor.strip());
                } catch (IllegalArgumentException exception) {
                    errores.put("estado", "Elige un estado de la lista.");
                    return null;
                }
            }

            private int convertirPagina(String valor, Map<String, String> errores) {
                try {
                    int numero = Integer.parseInt(valor.strip());

                    if (numero >= 1) {
                        return numero;
                    }
                } catch (NumberFormatException exception) {
                    // Se informa abajo, igual que una página menor que 1.
                }

                errores.put("pagina",
                        "El número de página debe ser un entero mayor o igual a 1.");
                return 1;
            }

            /** T-2.4.3 (HU-2.4): descarga la credencial PDF de un título aprobado. */
            @GetMapping("/{id}/credencial")
            public ResponseEntity<byte[]> descargarCredencial(@PathVariable Long id) {
                byte[] pdf = tituloService.generarCredencialPdf(id);
                return ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_PDF)
                        .header(HttpHeaders.CONTENT_DISPOSITION,
                                ContentDisposition.attachment()
                                        .filename("credencial-titulo-" + id + ".pdf")
                                        .build()
                                        .toString())
                        .body(pdf);
            }

            // T-1.9.1 (HU-1.9): el formulario de registro vive en su propia página;
            // /titulos queda solo como lista.
            @GetMapping("/nuevo")
            public String mostrarFormularioNuevo(Model model) {
                if (!model.containsAttribute("tituloForm")) {
                    model.addAttribute("tituloForm", new TituloForm());
                }

                cargarOpcionesFormulario(model);
                return "titulos/nuevo";
            }

            @PostMapping("/nuevo")
            public String registrar(
                    @Valid @ModelAttribute("tituloForm") TituloForm formulario,
                    BindingResult bindingResult,
                    Principal principal,
                    RedirectAttributes redirectAttributes,
                    Model model) {

                if (bindingResult.hasErrors()) {
                    cargarOpcionesFormulario(model);
                    return "titulos/nuevo";
                }

                try {
                    Titulo titulo = new Titulo();
                    titulo.setNombreGraduado(formulario.getNombreGraduado());
                    titulo.setNombreTitulo(formulario.getNombreTitulo());

                    Graduado graduado = new Graduado();
                    graduado.setTipoDocumento(formulario.getTipoDocumento());
                    graduado.setNumeroDocumento(formulario.getNumeroDocumento());
                    titulo.setGraduado(graduado);

                    tituloService.registrar(titulo, principal.getName());

                    redirectAttributes.addFlashAttribute(
                            "mensaje", "Título registrado correctamente.");

                    return "redirect:/titulos";

                } catch (TituloValidationException exception) {
                    // HU-4.7: el servicio indica el campo; no se busca en el texto del mensaje.
                    cargarOpcionesFormulario(model);

                    if (exception.getTituloId() != null) {
                        model.addAttribute("tituloDuplicadoId", exception.getTituloId());
                    }

                    if (exception.getCampo() != null) {
                        bindingResult.rejectValue(
                                exception.getCampo(),
                                "titulo." + exception.getCampo(),
                                exception.getMessage());
                    } else {
                        model.addAttribute("error", exception.getMessage());
                    }

                    return "titulos/nuevo";

                } catch (IllegalArgumentException exception) {
                    cargarOpcionesFormulario(model);
                    model.addAttribute(
                            "error",
                            exception.getMessage() != null
                                    ? exception.getMessage()
                                    : "No se pudo registrar el título.");
                    return "titulos/nuevo";
                }
            }

            // HU-1.11 (CA3): el formulario necesita los tipos de documento y los programas
            // activos del catálogo para sugerirlos; se carga igual al mostrarlo y al
            // volver a mostrarlo con errores.
            private void cargarOpcionesFormulario(Model model) {
                model.addAttribute("tiposDocumento", TipoDocumento.values());
                model.addAttribute("programas", tituloService.listarProgramasActivos());
            }

            // T-2.1.3 (HU-2.1): vista de títulos pendientes con acciones aprobar/rechazar.
            @GetMapping("/pendientes")
            public String mostrarPendientes(Model model) {
                model.addAttribute("pendientes", tituloService.listarPendientes());
                return "titulos/pendientes";
            }

            @GetMapping("/{id}/rechazar")
            public String confirmarRechazo(
                    @PathVariable String id,
                    Model model,
                    RedirectAttributes redirectAttributes) {
                try {
                    Long tituloId = Long.parseLong(id);

                    Titulo titulo = tituloService.obtenerPendienteParaConfirmacion(tituloId);
                    model.addAttribute("titulo", titulo);
                    return "titulos/confirmar-rechazo";
                } catch (IllegalArgumentException | IllegalStateException exception) {
                    redirectAttributes.addFlashAttribute(
                            "error",
                            exception.getMessage() != null
                                    ? exception.getMessage()
                                    : "No se pudo encontrar el título solicitado.");
                    return "redirect:/titulos/pendientes";
                }
            }



            @PostMapping("/{id}/aprobar")
            public String aprobar(
                    @PathVariable Long id,
                    @RequestParam(required = false) String origen,
                    Principal principal,
                    RedirectAttributes redirectAttributes) {

                try {
                    tituloService.aprobar(id, principal.getName());
                    redirectAttributes.addFlashAttribute(
                            "mensaje", "Título aprobado correctamente.");

                } catch (IllegalArgumentException | IllegalStateException exception) {
                    redirectAttributes.addFlashAttribute(
                            "error", exception.getMessage());
                }

                if ("detalle".equals(origen)) {
                    return "redirect:/titulos/" + id;
                }

                return "redirect:/titulos/pendientes";
            }


            // T-3.2.2 (HU-3.2): revocar y sustituir comparten la pagina de confirmacion
            // (con motivo obligatorio); solo cambia la accion.
            @GetMapping("/{id}/revocar")
            public String confirmarRevocacion(
                    @PathVariable String id, Model model, RedirectAttributes redirectAttributes) {
                return mostrarConfirmacionCambio(id, "revocar", model, redirectAttributes);
            }

            @GetMapping("/{id}/sustituir")
            public String confirmarSustitucion(
                    @PathVariable String id, Model model, RedirectAttributes redirectAttributes) {
                return mostrarConfirmacionCambio(id, "sustituir", model, redirectAttributes);
            }

            @PostMapping("/{id}/revocar")
            public String revocar(
                    @PathVariable Long id,
                    @RequestParam(required = false) String motivo,
                    Principal principal,
                    Model model,
                    RedirectAttributes redirectAttributes) {
                return aplicarCambio(id, "revocar", motivo, principal, model, redirectAttributes);
            }

            @PostMapping("/{id}/sustituir")
            public String sustituir(
                    @PathVariable Long id,
                    @RequestParam(required = false) String motivo,
                    Principal principal,
                    Model model,
                    RedirectAttributes redirectAttributes) {
                return aplicarCambio(id, "sustituir", motivo, principal, model, redirectAttributes);
            }

            private String mostrarConfirmacionCambio(
                    String id, String accion, Model model, RedirectAttributes redirectAttributes) {
                try {
                    Titulo titulo = tituloService.obtenerAprobadoParaConfirmacion(Long.parseLong(id));
                    prepararConfirmacionCambio(model, titulo, accion);
                    return "titulos/confirmar-cambio-estado";
                } catch (IllegalArgumentException | IllegalStateException exception) {
                    redirectAttributes.addFlashAttribute(
                            "error",
                            exception.getMessage() != null
                                    ? exception.getMessage()
                                    : "No se pudo encontrar el título solicitado.");
                    return "redirect:/titulos";
                }
            }

            private String aplicarCambio(
                    Long id, String accion, String motivo, Principal principal,
                    Model model, RedirectAttributes redirectAttributes) {
                try {
                    // El motivo se valida antes de tocar nada; si falla, se vuelve a
                    // mostrar la confirmacion con el error junto al campo.
                    String motivoLimpio;
                    try {
                        motivoLimpio = TituloService.normalizarMotivo(motivo);
                    } catch (IllegalArgumentException exception) {
                        Titulo titulo = tituloService.obtenerAprobadoParaConfirmacion(id);
                        prepararConfirmacionCambio(model, titulo, accion);
                        model.addAttribute("motivo", motivo);
                        model.addAttribute("errorMotivo", exception.getMessage());
                        return "titulos/confirmar-cambio-estado";
                    }

                    if ("revocar".equals(accion)) {
                        tituloService.revocar(id, motivoLimpio, principal.getName());
                        redirectAttributes.addFlashAttribute("mensaje", "Título revocado correctamente.");
                    } else {
                        tituloService.sustituir(id, motivoLimpio, principal.getName());
                        redirectAttributes.addFlashAttribute("mensaje", "Título marcado como sustituido.");
                    }
                } catch (IllegalArgumentException | IllegalStateException exception) {
                    redirectAttributes.addFlashAttribute("error", exception.getMessage());
                }
                return "redirect:/titulos/" + id;
            }

            private void prepararConfirmacionCambio(Model model, Titulo titulo, String accion) {
                model.addAttribute("titulo", titulo);
                model.addAttribute("accion", accion);
                model.addAttribute("verbo", "revocar".equals(accion) ? "Revocar" : "Sustituir");
                model.addAttribute("motivoMin", TituloService.MOTIVO_MIN);
                model.addAttribute("motivoMax", TituloService.MOTIVO_MAX);
            }

            @PostMapping("/{id}/rechazar")
            public String rechazar(
                    @PathVariable Long id,
                    Principal principal,
                    RedirectAttributes redirectAttributes) {
                try {
                    tituloService.rechazar(id, principal.getName());
                    redirectAttributes.addFlashAttribute("mensaje", "Título rechazado correctamente.");
                } catch (IllegalArgumentException | IllegalStateException exception) {
                    redirectAttributes.addFlashAttribute("error", exception.getMessage());
                }
                return "redirect:/titulos/pendientes";
            }
        }