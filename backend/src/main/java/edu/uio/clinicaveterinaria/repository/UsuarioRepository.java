package edu.uio.clinicaveterinaria.repository;

import edu.uio.clinicaveterinaria.model.Usuario;

import java.util.Optional;

/** Contrato de persistencia para usuarios de la clínica veterinaria. */
public interface UsuarioRepository {
    Optional<Usuario> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByCedula(String cedula);
    Usuario save(Usuario usuario);
}
