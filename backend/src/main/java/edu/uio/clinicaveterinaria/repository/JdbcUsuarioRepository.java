package edu.uio.clinicaveterinaria.repository;

import edu.uio.clinicaveterinaria.model.Usuario;
import edu.uio.clinicaveterinaria.service.UsuarioDuplicadoException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** Implementación JDBC en PostgreSQL para el módulo de usuarios. */
public class JdbcUsuarioRepository implements UsuarioRepository {

    private final DataSource dataSource;

    public JdbcUsuarioRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<Usuario> findByUsername(String username) {
        String sql = "SELECT username, password_hash, nombre_completo, rol, cedula FROM usuarios WHERE username = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapear(result)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo buscar el usuario", e);
        }
    }

    @Override
    public boolean existsByUsername(String username) {
        String sql = "SELECT EXISTS (SELECT 1 FROM usuarios WHERE username = ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo verificar el usuario", e);
        }
    }

    @Override
    public boolean existsByCedula(String cedula) {
        String sql = "SELECT EXISTS (SELECT 1 FROM usuarios WHERE cedula = ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, cedula);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo verificar la cédula", e);
        }
    }

    @Override
    public Usuario save(Usuario usuario) {
        String sql = "INSERT INTO usuarios (username, password_hash, nombre_completo, rol, cedula) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, usuario.getUsername());
            statement.setString(2, usuario.getPasswordHash());
            statement.setString(3, usuario.getNombreCompleto());
            statement.setString(4, usuario.getRol());
            statement.setString(5, usuario.getCedula());
            statement.executeUpdate();
            return usuario;
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                String detalle = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
                if (detalle.contains("cedula")) {
                    throw new UsuarioDuplicadoException("Ya existe un usuario registrado con esa cédula: " + usuario.getCedula(), e);
                }
                throw new UsuarioDuplicadoException("Ese nombre de usuario ya está registrado: " + usuario.getUsername(), e);
            }
            throw new AccesoDatosException("No se pudo guardar el usuario", e);
        }
    }

    private Usuario mapear(ResultSet result) throws SQLException {
        return new Usuario(
                result.getString("username"),
                result.getString("password_hash"),
                result.getString("nombre_completo"),
                result.getString("rol"),
                result.getString("cedula"));
    }
}
