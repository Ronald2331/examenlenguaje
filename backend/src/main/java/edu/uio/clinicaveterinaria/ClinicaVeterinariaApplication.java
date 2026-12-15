package edu.uio.clinicaveterinaria;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.ServletComponentScan;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * Inicio con Run: carga el Tomcat integrado, el listener de PostgreSQL y los dos Servlets.
 * También permite desplegar el WAR en un servidor externo, si más adelante lo necesitas.
 */
@SpringBootApplication
@ServletComponentScan(basePackages = "edu.uio.clinicaveterinaria")
public class ClinicaVeterinariaApplication extends SpringBootServletInitializer {

    public static void main(String[] args) {
        SpringApplication.run(ClinicaVeterinariaApplication.class, args);
    }

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(ClinicaVeterinariaApplication.class);
    }
}
