package pa.edu.utp.titulos_universitarios.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

import pa.edu.utp.titulos_universitarios.EstadoTitulo;
import pa.edu.utp.titulos_universitarios.HuellaIntegridad;
import pa.edu.utp.titulos_universitarios.TituloRepository;

/** T-2.8.1 (HU-2.8, CA6): los aprobados anteriores sin huella la reciben al iniciar. */
@Configuration
public class HuellaIntegridadInitializer {

    @Bean
    public CommandLineRunner completarHuellas(TituloRepository repo, TransactionTemplate tx) {
        return args -> tx.executeWithoutResult(status ->
                repo.findByEstado(EstadoTitulo.APROBADO).stream()
                        .filter(t -> t.getHuellaIntegridad() == null)
                        .forEach(t -> {
                            String huella = HuellaIntegridad.calcular(t);
                            if (huella != null) {
                                t.setHuellaIntegridad(huella);
                                repo.save(t);
                            }
                        }));
    }
}
