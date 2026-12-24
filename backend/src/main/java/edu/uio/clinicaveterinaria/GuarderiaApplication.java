package edu.uio.clinicaveterinaria;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.ServletComponentScan;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * Punto de arranque de Guardería Canina · Hospedaje.
 * Carga Tomcat integrado, inicializador PostgreSQL, Servlets de autenticación/CSV, REST y SOAP.
 */
@SpringBootApplication
@ServletComponentScan(basePackages = "edu.uio.clinicaveterinaria")
public class GuarderiaApplication extends SpringBootServletInitializer {

    public static void main(String[] args) {
        SpringApplication.run(GuarderiaApplication.class, args);
    }

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(GuarderiaApplication.class);
    }
}
