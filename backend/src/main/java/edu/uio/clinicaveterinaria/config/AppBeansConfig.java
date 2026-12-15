package edu.uio.clinicaveterinaria.config;

import edu.uio.clinicaveterinaria.repository.ConsultaRepository;
import edu.uio.clinicaveterinaria.repository.EspecieRepository;
import edu.uio.clinicaveterinaria.repository.JdbcConsultaRepository;
import edu.uio.clinicaveterinaria.repository.JdbcEspecieRepository;
import edu.uio.clinicaveterinaria.repository.JdbcUsuarioRepository;
import edu.uio.clinicaveterinaria.repository.UsuarioRepository;
import edu.uio.clinicaveterinaria.service.AuthService;
import edu.uio.clinicaveterinaria.service.ConsultaService;
import edu.uio.clinicaveterinaria.service.ConsultaServiceImpl;
import edu.uio.clinicaveterinaria.service.CsvImportService;
import edu.uio.clinicaveterinaria.service.EspecieService;
import edu.uio.clinicaveterinaria.service.EspecieServiceImpl;
import org.postgresql.ds.PGSimpleDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Statement;

/**
 * Configura la conexión PostgreSQL leyendo variables de entorno (sin credenciales en código)
 * y expone las interfaces de servicio para REST, Servlets y SOAP.
 */
@Configuration
public class AppBeansConfig {

    @Bean
    public DataSource dataSource() {
        String url = variable("DB_URL", "jdbc:postgresql://localhost:5432/clinica_veterinaria");
        String usuario = variable("DB_USER", "postgres");
        String clave = System.getenv("DB_PASSWORD");
        if (clave == null || clave.isBlank()) {
            throw new IllegalStateException(
                    "Falta DB_PASSWORD en las variables de entorno de la configuración Run de IntelliJ. Revise README.md");
        }
        try {
            PGSimpleDataSource dataSource = new PGSimpleDataSource();
            dataSource.setUrl(url);
            dataSource.setUser(usuario);
            dataSource.setPassword(clave);
            dataSource.setReWriteBatchedInserts(true);
            ejecutarEsquema(dataSource);
            return dataSource;
        } catch (Exception e) {
            throw new IllegalStateException(
                    "No se pudo iniciar PostgreSQL: revise DB_URL, DB_USER, DB_PASSWORD y el servicio", e);
        }
    }

    @Bean
    public EspecieRepository especieRepository(DataSource dataSource) {
        return new JdbcEspecieRepository(dataSource);
    }

    @Bean
    public ConsultaRepository consultaRepository(DataSource dataSource) {
        return new JdbcConsultaRepository(dataSource);
    }

    @Bean
    public UsuarioRepository usuarioRepository(DataSource dataSource) {
        return new JdbcUsuarioRepository(dataSource);
    }

    @Bean
    public EspecieService especieService(EspecieRepository especieRepository) {
        return new EspecieServiceImpl(especieRepository);
    }

    @Bean
    public ConsultaService consultaService(ConsultaRepository consultaRepository, EspecieRepository especieRepository) {
        return new ConsultaServiceImpl(consultaRepository, especieRepository);
    }

    @Bean
    public AuthService authService(UsuarioRepository usuarioRepository) {
        AuthService authService = new AuthService(usuarioRepository);
        authService.asegurarUsuariosDemo();
        return authService;
    }

    @Bean
    public CsvImportService csvImportService(DataSource dataSource) {
        return new CsvImportService(dataSource);
    }

    private static String variable(String nombre, String defecto) {
        String dato = System.getenv(nombre);
        return dato == null || dato.isBlank() ? defecto : dato;
    }

    private void ejecutarEsquema(PGSimpleDataSource dataSource) throws Exception {
        String sql;
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("schema.sql")) {
            if (input == null) throw new IllegalStateException("No se encontró schema.sql en src/main/resources");
            sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        try (Connection conexion = dataSource.getConnection(); Statement statement = conexion.createStatement()) {
            for (String instruccion : sql.split(";")) {
                String limpio = instruccion.replaceAll("(?m)^\\s*--[^\\r\\n]*", "").trim();
                if (!limpio.isEmpty()) statement.execute(limpio);
            }
        }
    }
}
