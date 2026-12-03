package pa.edu.utp.titulos_universitarios.config;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import pa.edu.utp.titulos_universitarios.entity.Programa;
import pa.edu.utp.titulos_universitarios.repository.ProgramaRepository;

/**
 * T-1.11.2 (HU-1.11, CA2): al iniciar, carga en la tabla programas los programas
 * del archivo catalogo/programas.csv que todavia no estan, sin duplicarlos.
 *
 * El archivo tiene las columnas nombre, facultad y activo; las lineas que empiezan
 * con # son comentarios (ahi va el documento de origen). Un programa que ya esta
 * en la tabla no se toca, asi un programa desactivado a mano sigue inactivo.
 */
@Component
public class CatalogoProgramasInitializer implements CommandLineRunner {

    private static final int NOMBRE_MIN = 5;
    private static final int NOMBRE_MAX = 150;

    private final ProgramaRepository programaRepository;
    private final Resource archivo;

    public CatalogoProgramasInitializer(
            ProgramaRepository programaRepository,
            @Value("classpath:catalogo/programas.csv") Resource archivo) {
        this.programaRepository = programaRepository;
        this.archivo = archivo;
    }

    @Override
    public void run(String... args) throws IOException {
        cargar();
    }

    /** Agrega los programas que faltan y devuelve cuantos agrego. */
    public int cargar() throws IOException {
        List<Programa> nuevos = new ArrayList<>();
        Set<String> vistos = new HashSet<>();

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {

            String linea;
            int numero = 0;
            boolean esperandoEncabezado = true;

            while ((linea = lector.readLine()) != null) {
                numero++;
                String limpia = linea.replace("﻿", "").strip();

                if (limpia.isEmpty() || limpia.startsWith("#")) {
                    continue;
                }

                if (esperandoEncabezado) {
                    esperandoEncabezado = false;
                    continue;
                }

                List<String> campos = partir(limpia);

                if (campos.size() != 3) {
                    throw new IllegalStateException(
                            "catalogo/programas.csv, línea " + numero
                                    + ": se esperan 3 columnas (nombre, facultad, activo).");
                }

                String nombre = campos.get(0);
                String facultad = campos.get(1);
                String activo = campos.get(2);

                if (nombre.length() < NOMBRE_MIN || nombre.length() > NOMBRE_MAX
                        || facultad.isEmpty()
                        || !(activo.equalsIgnoreCase("true") || activo.equalsIgnoreCase("false"))) {
                    throw new IllegalStateException(
                            "catalogo/programas.csv, línea " + numero + ": datos no válidos.");
                }

                String clave = nombre.toLowerCase();

                if (!vistos.add(clave)) {
                    throw new IllegalStateException(
                            "catalogo/programas.csv, línea " + numero
                                    + ": programa repetido: " + nombre);
                }

                if (!programaRepository.existsByNombreIgnoreCase(nombre)) {
                    nuevos.add(new Programa(nombre, facultad, Boolean.parseBoolean(activo)));
                }
            }
        }

        programaRepository.saveAll(nuevos);
        return nuevos.size();
    }

    /** Parte una linea CSV: la coma separa y las comillas permiten comas dentro del nombre. */
    static List<String> partir(String linea) {
        List<String> campos = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean entreComillas = false;

        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);

            if (entreComillas) {
                if (c == '"') {
                    if (i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                        actual.append('"');
                        i++;
                    } else {
                        entreComillas = false;
                    }
                } else {
                    actual.append(c);
                }
            } else if (c == '"') {
                entreComillas = true;
            } else if (c == ',') {
                campos.add(actual.toString().strip());
                actual.setLength(0);
            } else {
                actual.append(c);
            }
        }

        campos.add(actual.toString().strip());
        return campos;
    }
}
