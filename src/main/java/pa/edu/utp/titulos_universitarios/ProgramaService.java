package pa.edu.utp.titulos_universitarios;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pa.edu.utp.titulos_universitarios.entity.Programa;
import pa.edu.utp.titulos_universitarios.repository.ProgramaRepository;

/**
 * T-1.11.2 (HU-1.11): consulta del catalogo oficial de programas.
 *
 * El servidor solo acepta el nombre exacto de un programa activo (sin distinguir
 * mayusculas y sin espacios al inicio o al final); el titulo guarda el nombre
 * tal como esta en el catalogo.
 */
@Service
public class ProgramaService {

    private final ProgramaRepository programaRepository;

    public ProgramaService(ProgramaRepository programaRepository) {
        this.programaRepository = programaRepository;
    }

    /** CA4 y CA5: el programa activo con ese nombre, o vacio si no existe o esta inactivo. */
    @Transactional(readOnly = true)
    public Optional<Programa> buscarActivoPorNombre(String nombre) {
        if (nombre == null) {
            return Optional.empty();
        }

        String limpio = nombre.strip();

        if (limpio.isEmpty()) {
            return Optional.empty();
        }

        return programaRepository
                .findFirstByNombreIgnoreCase(limpio)
                .filter(Programa::isActivo);
    }

    /** CA3: los programas que se sugieren en el formulario, en orden alfabetico. */
    @Transactional(readOnly = true)
    public List<Programa> listarActivos() {
        return programaRepository.findByActivoTrueOrderByNombreAsc();
    }
}
