package pa.edu.utp.titulos_universitarios.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * T-1.11.2 (HU-1.11): un programa del catalogo oficial de la universidad.
 *
 * Un programa que deja de ofrecerse se marca inactivo y nunca se borra: los
 * titulos ya registrados conservan su nombre (el titulo guarda el nombre como
 * texto, no una referencia a esta tabla).
 */
@Entity
@Table(
        name = "programas",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_programa_nombre", columnNames = {"nombre"})
        }
)
public class Programa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    @Column(name = "facultad", nullable = false, length = 150)
    private String facultad;

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    public Programa() {
    }

    public Programa(String nombre, String facultad, boolean activo) {
        this.nombre = nombre;
        this.facultad = facultad;
        this.activo = activo;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getFacultad() {
        return facultad;
    }

    public void setFacultad(String facultad) {
        this.facultad = facultad;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
