package edu.uio.clinicaveterinaria.service;

import edu.uio.clinicaveterinaria.model.Usuario;
import edu.uio.clinicaveterinaria.repository.UsuarioRepository;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** Reglas de negocio para registro con cédula ecuatoriana, roles y autenticación de usuarios. */
public class AuthService {

    public static final String ROL_ADMIN = "ADMIN";
    public static final String ROL_VETERINARIO = "VETERINARIO";
    private static final Set<String> ROLES_PERMITIDOS = Set.of(ROL_ADMIN, ROL_VETERINARIO);

    private final UsuarioRepository usuarioRepository;
    private final PasswordHasher passwordHasher = new PasswordHasher();

    public AuthService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Optional<Usuario> autenticar(String username, String password) {
        if (username == null || password == null) {
            return Optional.empty();
        }
        return usuarioRepository.findByUsername(normalizarUsername(username))
                .filter(usuario -> passwordHasher.matches(password, usuario.getPasswordHash()));
    }

    public Usuario registrar(String username, String password, String nombre, String cedula) {
        return registrar(username, password, nombre, cedula, ROL_VETERINARIO);
    }

    public synchronized Usuario registrar(String username, String password, String nombre, String cedula, String rol) {
        String usernameNormalizado = normalizarUsername(username);
        String nombreNormalizado = nombre == null ? "" : nombre.trim();
        String cedulaNormalizada = CedulaEcuatorianaValidator.validarONormalizar(cedula);
        String rolNormalizado = normalizarRol(rol);

        if (!usernameNormalizado.matches("[a-z0-9._-]{3,50}")) {
            throw new IllegalArgumentException(
                    "El usuario debe tener entre 3 y 50 caracteres: letras, números, punto, guion o guion bajo.");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 6 caracteres.");
        }
        if (nombreNormalizado.isBlank() || nombreNormalizado.length() > 120) {
            throw new IllegalArgumentException("El nombre completo es obligatorio y no debe superar 120 caracteres.");
        }
        if (usuarioRepository.existsByUsername(usernameNormalizado)) {
            throw new UsuarioDuplicadoException("Ese nombre de usuario ya está registrado: " + usernameNormalizado);
        }
        if (usuarioRepository.existsByCedula(cedulaNormalizada)) {
            throw new UsuarioDuplicadoException("Ya existe un usuario registrado con esa cédula: " + cedulaNormalizada);
        }

        Usuario nuevo = new Usuario(
                usernameNormalizado,
                passwordHasher.hash(password),
                nombreNormalizado,
                rolNormalizado,
                cedulaNormalizada);
        return usuarioRepository.save(nuevo);
    }

    /** Crea las cuentas demo iniciales (ADMIN y VETERINARIO) si todavía no existen en PostgreSQL. */
    public void asegurarUsuariosDemo() {
        if (!usuarioRepository.existsByUsername("admin")) {
            usuarioRepository.save(new Usuario(
                    "admin",
                    passwordHasher.hash("admin123"),
                    "Administrador Biblioteca",
                    ROL_ADMIN,
                    null));
        }
        if (!usuarioRepository.existsByUsername("veterinario")) {
            usuarioRepository.save(new Usuario(
                    "veterinario",
                    passwordHasher.hash("vet123"),
                    "Operador Biblioteca",
                    ROL_VETERINARIO,
                    null));
        }
    }

    private String normalizarRol(String rol) {
        if (rol == null || rol.isBlank()) {
            return ROL_VETERINARIO;
        }
        String limpio = rol.trim().toUpperCase(Locale.ROOT);
        if (!ROLES_PERMITIDOS.contains(limpio)) {
            throw new IllegalArgumentException("Rol no válido. Roles permitidos: ADMIN o VETERINARIO.");
        }
        return limpio;
    }

    private String normalizarUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
