package pa.edu.utp.titulos_universitarios.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import pa.edu.utp.titulos_universitarios.entity.Programa;

public interface ProgramaRepository extends JpaRepository<Programa, Long> {

    /** Busca por nombre sin distinguir mayusculas; las tildes si cuentan. */
    Optional<Programa> findFirstByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);

    List<Programa> findByActivoTrueOrderByNombreAsc();
}
