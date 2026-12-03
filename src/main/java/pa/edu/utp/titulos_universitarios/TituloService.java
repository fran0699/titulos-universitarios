
package pa.edu.utp.titulos_universitarios;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pa.edu.utp.titulos_universitarios.entity.AccionAuditoria;
import pa.edu.utp.titulos_universitarios.entity.Graduado;
import pa.edu.utp.titulos_universitarios.entity.Programa;
import pa.edu.utp.titulos_universitarios.entity.TipoDocumento;
import pa.edu.utp.titulos_universitarios.repository.GraduadoRepository;

@Service
public class TituloService {

    private static final List<EstadoTitulo> ESTADOS_QUE_BLOQUEAN_DUPLICADO =
            List.of(EstadoTitulo.PENDIENTE, EstadoTitulo.APROBADO);

    public static final int MOTIVO_MIN = 10;
    public static final int MOTIVO_MAX = 500;

    private final TituloRepository tituloRepository;
    private final GraduadoRepository graduadoRepository;
    private final IdentificadorGenerator identificadorGenerator;
    private final AuditoriaService auditoriaService;
    private final CredencialPdfService credencialPdfService;
    private final ProgramaService programaService;

    public TituloService(
            TituloRepository tituloRepository,
            GraduadoRepository graduadoRepository,
            IdentificadorGenerator identificadorGenerator,
            AuditoriaService auditoriaService,
            CredencialPdfService credencialPdfService,
            ProgramaService programaService) {
        this.tituloRepository = tituloRepository;
        this.graduadoRepository = graduadoRepository;
        this.identificadorGenerator = identificadorGenerator;
        this.auditoriaService = auditoriaService;
        this.credencialPdfService = credencialPdfService;
        this.programaService = programaService;
    }

    @Transactional
    public Titulo registrar(Titulo titulo, String usuario) {
        if (titulo == null
                || !TituloValidator.esValido(
                titulo.getNombreGraduado(),
                titulo.getNombreTitulo())) {
            throw new TituloValidationException(
                    null,
                    "El nombre del graduado y el nombre del título son obligatorios.");
        }

        Graduado datosGraduado = titulo.getGraduado();

        if (datosGraduado == null) {
            throw new TituloValidationException(
                    "numeroDocumento",
                    "Debe proporcionar el documento del graduado.");
        }

        TipoDocumento tipoDocumento = datosGraduado.getTipoDocumento();
        String numeroDocumento = datosGraduado.getNumeroDocumento();

        String nombreFormulario =
                GraduadoValidator.normalizarNombre(
                        titulo.getNombreGraduado());

        if (!GraduadoValidator.esDocumentoValido(
                tipoDocumento, numeroDocumento)) {
            throw new TituloValidationException(
                    "numeroDocumento",
                    "El tipo o número de documento del graduado no es válido.");
        }

        if (!GraduadoValidator.esNombreValido(nombreFormulario)) {
            throw new TituloValidationException(
                    "nombreGraduado",
                    "El nombre del graduado no tiene un formato válido.");
        }

        String documentoNormalizado =
                GraduadoValidator.normalizarDocumento(
                        tipoDocumento, numeroDocumento);

        if (documentoNormalizado == null) {
            throw new TituloValidationException(
                    "numeroDocumento",
                    "El tipo o número de documento del graduado no es válido.");
        }

        // HU-1.11 (CA4): solo se acepta el nombre de un programa activo del
        // catalogo oficial, y el titulo guarda el nombre tal como esta en el
        // catalogo (asi la regla de duplicados y la credencial usan siempre el
        // mismo texto).
        Programa programa = programaService
                .buscarActivoPorNombre(
                        titulo.getNombreTitulo().trim().replaceAll("\\s+", " "))
                .orElseThrow(() -> new TituloValidationException(
                        "nombreTitulo",
                        "Elija un programa del catálogo."));

        String nombreTituloNormalizado = programa.getNombre();

        Graduado graduado = graduadoRepository
                .findByTipoDocumentoAndNumeroDocumento(
                        tipoDocumento, documentoNormalizado)
                .orElse(null);

        boolean graduadoNuevo = graduado == null;

        if (graduadoNuevo) {
            graduado = new Graduado(
                    tipoDocumento,
                    documentoNormalizado,
                    nombreFormulario);
        } else {
            String nombreExistente =
                    GraduadoValidator.normalizarNombre(
                            graduado.getNombreCompleto());

            if (!nombreExistente.equalsIgnoreCase(nombreFormulario)) {
                throw new TituloValidationException(
                        "nombreGraduado",
                        "El documento ya está registrado con otro nombre.");
            }

            // HU-3.2 (CA7): solo cuenta como duplicado un titulo PENDIENTE o
            // APROBADO; rechazados, revocados y sustituidos se pueden volver a registrar.
            List<Titulo> titulosExistentes = tituloRepository
                    .findByGraduado_IdAndNombreTituloIgnoreCaseAndEstadoIn(
                            graduado.getId(),
                            nombreTituloNormalizado,
                            ESTADOS_QUE_BLOQUEAN_DUPLICADO);

            if (!titulosExistentes.isEmpty()) {
                throw new TituloValidationException(
                        "nombreTitulo",
                        "Este graduado ya tiene registrado ese título.",
                        titulosExistentes.get(0).getId());
            }
        }

        if (graduadoNuevo) {
            graduado = graduadoRepository.save(graduado);
        }

        titulo.setGraduado(graduado);
        titulo.setNombreGraduado(
                GraduadoValidator.normalizarNombre(
                        graduado.getNombreCompleto()));
        titulo.setNombreTitulo(nombreTituloNormalizado);

        titulo.setFechaRegistro(LocalDate.now());
        titulo.setEstado(EstadoTitulo.PENDIENTE);
        titulo.setRevisadoPor(null);
        titulo.setFechaRevision(null);
        titulo.setIdentificador(null);

        Titulo guardado = tituloRepository.save(titulo);

        // T-3.3.2 (HU-3.3): auditar el registro en la misma transaccion.
        auditoriaService.registrarEvento(
                AccionAuditoria.REGISTRAR,
                usuario,
                guardado.getId(),
                "Registró el título \"" + guardado.getNombreTitulo()
                        + "\" del graduado "
                        + guardado.getGraduado().getNombreCompleto());

        return guardado;
    }

    public List<Titulo> listar() {
        return tituloRepository.findAll();
    }

    // HU-1.11 (CA3): los programas activos que el formulario de registro sugiere.
    @Transactional(readOnly = true)
    public List<Programa> listarProgramasActivos() {
        return programaService.listarActivos();
    }

    // HU-2.6: consulta los datos de un título para mostrar su detalle.
    @Transactional(readOnly = true)
    public Optional<Titulo> obtenerDetalle(Long id) {
        return tituloRepository.buscarDetallePorId(id);
    }

    @Transactional(readOnly = true)
    public byte[] generarCredencialPdf(Long id) {
        Titulo titulo = tituloRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (titulo.getEstado() != EstadoTitulo.APROBADO) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        try {
            return credencialPdfService.generar(titulo);
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo generar la credencial PDF.",
                    exception);
        }
    }

    public List<Titulo> listarPendientes() {
        return tituloRepository.findByEstado(EstadoTitulo.PENDIENTE);
    }


    //Este método solamente consulta información. No modifica el estado ni registra auditoría.
    @Transactional(readOnly = true)
    public Titulo obtenerPendienteParaConfirmacion(Long id) {
        Titulo titulo = tituloRepository.findById(id)
           .orElseThrow(() -> new IllegalArgumentException(
               "No existe el título con id " + id + "."));

        if (titulo.getEstado() != EstadoTitulo.PENDIENTE) {
            throw new IllegalStateException(
                "El título ya no está pendiente de revisión.");
        }

        return titulo;
    }


    // T-1.7.2 (HU-1.7): cantidad de titulos pendientes para el contador del menu.
    public long contarPendientes() {
        return tituloRepository.countByEstado(EstadoTitulo.PENDIENTE);
    }

    @Transactional
    public Titulo aprobar(Long id, String usuario) {
        Titulo titulo = obtenerPendienteParaRevision(id, usuario);

        registrarRevision(titulo, EstadoTitulo.APROBADO, usuario);

        titulo.setIdentificador(identificadorGenerator.generar());
        // T-2.8.1 (HU-2.8): la huella se fija al aprobar.
        titulo.setHuellaIntegridad(HuellaIntegridad.calcular(titulo));

        Titulo guardado = tituloRepository.save(titulo);

        // T-3.3.2 (HU-3.3): auditar la aprobacion en la misma transaccion.
        auditoriaService.registrarEvento(
                AccionAuditoria.APROBAR,
                usuario,
                guardado.getId(),
                "Aprobó el título \"" + guardado.getNombreTitulo() + "\"");

        return guardado;
    }

    @Transactional
    public Titulo rechazar(Long id, String usuario) {
        Titulo titulo = obtenerPendienteParaRevision(id, usuario);

        registrarRevision(titulo, EstadoTitulo.RECHAZADO, usuario);

        Titulo guardado = tituloRepository.save(titulo);

        // T-3.3.2 (HU-3.3): auditar el rechazo en la misma transaccion.
        auditoriaService.registrarEvento(
                AccionAuditoria.RECHAZAR,
                usuario,
                guardado.getId(),
                "Rechazó el título \"" + guardado.getNombreTitulo() + "\"");

        return guardado;
    }

    /** T-3.2.1 (HU-3.2): el titulo APROBADO pasa a REVOCADO. */
    @Transactional
    public Titulo revocar(Long id, String motivo, String usuario) {
        return cambiarEstado(id, motivo, usuario,
                EstadoTitulo.REVOCADO, AccionAuditoria.REVOCAR, "Revocó");
    }

    /** T-3.2.1 (HU-3.2): el titulo APROBADO pasa a SUSTITUIDO. */
    @Transactional
    public Titulo sustituir(Long id, String motivo, String usuario) {
        return cambiarEstado(id, motivo, usuario,
                EstadoTitulo.SUSTITUIDO, AccionAuditoria.SUSTITUIR, "Sustituyó");
    }

    /** Consulta para la pagina de confirmacion: solo titulos APROBADOS. */
    @Transactional(readOnly = true)
    public Titulo obtenerAprobadoParaConfirmacion(Long id) {
        Titulo titulo = tituloRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe el título con id " + id + "."));
        exigirAprobado(titulo);
        return titulo;
    }

    /** Valida el motivo (HU-4.7): sin espacios en los extremos, 10 a 500 caracteres. */
    public static String normalizarMotivo(String motivo) {
        String limpio = motivo == null ? "" : motivo.strip();
        if (limpio.length() < MOTIVO_MIN || limpio.length() > MOTIVO_MAX) {
            throw new IllegalArgumentException(
                    "El motivo debe tener entre " + MOTIVO_MIN + " y "
                            + MOTIVO_MAX + " caracteres.");
        }
        return limpio;
    }

    private Titulo cambiarEstado(
            Long id,
            String motivo,
            String usuario,
            EstadoTitulo nuevoEstado,
            AccionAuditoria accion,
            String verbo) {

        if (usuario == null || usuario.isBlank()) {
            throw new IllegalArgumentException(
                    "El usuario que realiza el cambio es obligatorio.");
        }
        String motivoLimpio = normalizarMotivo(motivo);

        Titulo titulo = tituloRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe el título con id " + id + "."));
        exigirAprobado(titulo);

        // El usuario, la fecha y el estado los asigna el servidor, nunca el formulario.
        titulo.setEstado(nuevoEstado);
        titulo.setCambioEstadoPor(usuario);
        titulo.setFechaCambioEstado(LocalDateTime.now());
        titulo.setMotivoCambioEstado(motivoLimpio);

        Titulo guardado = tituloRepository.save(titulo);

        String detalle = verbo + " el título \"" + guardado.getNombreTitulo()
                + "\". Motivo: " + motivoLimpio;
        if (detalle.length() > 500) {
            detalle = detalle.substring(0, 500);
        }
        auditoriaService.registrarEvento(accion, usuario, guardado.getId(), detalle);

        return guardado;
    }

    private static void exigirAprobado(Titulo titulo) {
        if (titulo.getEstado() != EstadoTitulo.APROBADO) {
            throw new IllegalStateException(
                    "Solo se puede revocar o sustituir un título en estado APROBADO.");
        }
    }

    private Titulo obtenerPendienteParaRevision(Long id, String usuario) {
        if (usuario == null || usuario.isBlank()) {
            throw new IllegalArgumentException(
                    "El usuario que revisa el título es obligatorio.");
        }

        Titulo titulo = tituloRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe el título con id " + id + "."));

        if (titulo.getEstado() != EstadoTitulo.PENDIENTE) {
            throw new IllegalStateException(
                    "Solo se puede revisar un título en estado PENDIENTE.");
        }

        return titulo;
    }

    private void registrarRevision(
            Titulo titulo,
            EstadoTitulo nuevoEstado,
            String usuario) {
        titulo.setEstado(nuevoEstado);
        titulo.setRevisadoPor(usuario);
        titulo.setFechaRevision(LocalDateTime.now());
    }
}
