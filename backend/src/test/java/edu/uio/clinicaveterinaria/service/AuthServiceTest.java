package edu.uio.clinicaveterinaria.service;

import edu.uio.clinicaveterinaria.model.Usuario;
import edu.uio.clinicaveterinaria.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    @Test
    void registroValidoConCedulaEcuatorianaPermiteLogin() {
        AuthService service = new AuthService(new InMemoryUsuarioRepository());

        Usuario veterinario = service.registrar("  Dr.Ronald ", "Clave123", "Ronald Collaguazo", " 1710034065 ");
        Usuario admin = service.registrar("admin.nuevo", "Clave123", "Jefa Clínica", "0926687856", "ADMIN");

        assertEquals("dr.ronald", veterinario.getUsername());
        assertEquals("1710034065", veterinario.getCedula());
        assertEquals("VETERINARIO", veterinario.getRol());
        assertEquals("ADMIN", admin.getRol());
        assertNotEquals("Clave123", veterinario.getPasswordHash());
        assertTrue(service.autenticar("DR.RONALD", "Clave123").isPresent());
        assertFalse(service.autenticar("dr.ronald", "incorrecta").isPresent());

        assertThrows(IllegalArgumentException.class,
                () -> service.registrar("otro.user", "Clave123", "Otro", "1710034065", "INVITADO"));
    }

    @Test
    void registroRechazaCedulaInvalidaODuplicada() {
        AuthService service = new AuthService(new InMemoryUsuarioRepository());
        service.registrar("vet1", "Clave123", "Ana López", "1710034065");

        // Usuario duplicado y cédula duplicada
        assertThrows(UsuarioDuplicadoException.class,
                () -> service.registrar("VET1", "Clave123", "Ana López", "0926687856"));
        assertThrows(UsuarioDuplicadoException.class,
                () -> service.registrar("vet2", "Clave123", "Otro Nombre", "1710034065"));

        // Cédulas ecuatorianas inválidas
        assertThrows(IllegalArgumentException.class,
                () -> service.registrar("vet3", "Clave123", "Ana", ""));
        assertThrows(IllegalArgumentException.class,
                () -> service.registrar("vet4", "Clave123", "Ana", "171003406"));
        assertThrows(IllegalArgumentException.class,
                () -> service.registrar("vet5", "Clave123", "Ana", "2510034065"));
        assertThrows(IllegalArgumentException.class,
                () -> service.registrar("vet6", "Clave123", "Ana", "1760034065"));
        assertThrows(IllegalArgumentException.class,
                () -> service.registrar("vet7", "Clave123", "Ana", "1710034066"));
        assertThrows(IllegalArgumentException.class,
                () -> service.registrar("vet8", "Clave123", "Ana", "2222222222"));
    }

    private static class InMemoryUsuarioRepository implements UsuarioRepository {
        private final Map<String, Usuario> datos = new HashMap<>();

        @Override
        public Optional<Usuario> findByUsername(String username) {
            return Optional.ofNullable(datos.get(username));
        }

        @Override
        public boolean existsByUsername(String username) {
            return datos.containsKey(username);
        }

        @Override
        public boolean existsByCedula(String cedula) {
            return datos.values().stream()
                    .anyMatch(u -> cedula != null && cedula.equals(u.getCedula()));
        }

        @Override
        public Usuario save(Usuario usuario) {
            datos.put(usuario.getUsername(), usuario);
            return usuario;
        }
    }
}
