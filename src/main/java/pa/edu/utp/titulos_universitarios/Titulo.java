    package pa.edu.utp.titulos_universitarios;

    import jakarta.persistence.Entity;
    import jakarta.persistence.GeneratedValue;
    import jakarta.persistence.GenerationType;
    import jakarta.persistence.Id;
    import java.time.LocalDate;
    import jakarta.persistence.EnumType;
    import jakarta.persistence.Enumerated;
    import java.time.LocalDateTime;
    import jakarta.persistence.FetchType;
    import jakarta.persistence.JoinColumn;
    import jakarta.persistence.ManyToOne;
    import pa.edu.utp.titulos_universitarios.entity.Graduado;
    import jakarta.persistence.Column;
    @Entity
    public class Titulo {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "nombre_graduado", nullable = false, length = 120)
        private String nombreGraduado;

        @Column(name = "nombre_titulo", nullable = false, length = 150)
        private String nombreTitulo;

        @Column(name = "fecha_registro", nullable = false)
        private LocalDate fechaRegistro;

        @Column(name = "identificador", length = 100)
        private String identificador;

        public Titulo() {
        }

        public Titulo(String nombreGraduado, String nombreTitulo, LocalDate fechaRegistro) {
            this.nombreGraduado = nombreGraduado;
            this.nombreTitulo = nombreTitulo;
            this.fechaRegistro = fechaRegistro;
        }
        @ManyToOne(fetch = FetchType.LAZY)

        @JoinColumn(name = "graduado_id", nullable = false)
        private Graduado graduado;

        public Long getId() {
            return id;
        }

        public String getNombreGraduado() {
            return nombreGraduado;
        }

        public void setNombreGraduado(String nombreGraduado) {
            this.nombreGraduado = nombreGraduado;
        }

        public String getNombreTitulo() {
            return nombreTitulo;
        }

        public void setNombreTitulo(String nombreTitulo) {
            this.nombreTitulo = nombreTitulo;
        }

        public LocalDate getFechaRegistro() {
            return fechaRegistro;
        }

        public void setFechaRegistro(LocalDate fechaRegistro) {
            this.fechaRegistro = fechaRegistro;
        }

        public String getIdentificador() { return identificador; }
        public void setIdentificador(String identificador) { this.identificador = identificador; }

        @Enumerated(EnumType.STRING)
        private EstadoTitulo estado;
        private String revisadoPor;
        private LocalDateTime fechaRevision;

        public EstadoTitulo getEstado() {
            return estado;
        }

        public void setEstado(EstadoTitulo estado) {
            this.estado = estado;
        }

        public String getRevisadoPor() {
            return revisadoPor;
        }

        public void setRevisadoPor(String revisadoPor) {
            this.revisadoPor = revisadoPor;
        }

        public LocalDateTime getFechaRevision() {
            return fechaRevision;
        }

        public void setFechaRevision(LocalDateTime fechaRevision) {
            this.fechaRevision = fechaRevision;
        }

        @Column(name = "huella_integridad", length = 64)
        private String huellaIntegridad;

        public String getHuellaIntegridad() { return huellaIntegridad; }

        public void setHuellaIntegridad(String huellaIntegridad) { this.huellaIntegridad = huellaIntegridad; }

        // T-3.2.1 (HU-3.2): quien, cuando y por que se revoco o sustituyo el titulo.
        @Column(name = "cambio_estado_por", length = 50)
        private String cambioEstadoPor;

        @Column(name = "fecha_cambio_estado")
        private LocalDateTime fechaCambioEstado;

        @Column(name = "motivo_cambio_estado", length = 500)
        private String motivoCambioEstado;

        public String getCambioEstadoPor() { return cambioEstadoPor; }
        public void setCambioEstadoPor(String cambioEstadoPor) { this.cambioEstadoPor = cambioEstadoPor; }
        public LocalDateTime getFechaCambioEstado() { return fechaCambioEstado; }
        public void setFechaCambioEstado(LocalDateTime fechaCambioEstado) { this.fechaCambioEstado = fechaCambioEstado; }
        public String getMotivoCambioEstado() { return motivoCambioEstado; }
        public void setMotivoCambioEstado(String motivoCambioEstado) { this.motivoCambioEstado = motivoCambioEstado; }

        public Graduado getGraduado() { return graduado; }

        public void setGraduado(Graduado graduado) { this.graduado = graduado; }
    }