package edu.uio.clinicaveterinaria.repository;

import edu.uio.clinicaveterinaria.model.Especie;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementación JDBC para consultar las especies desde PostgreSQL. */
public class JdbcEspecieRepository implements EspecieRepository {

    private final DataSource dataSource;

    public JdbcEspecieRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Especie> findAllActivas() {
        String sql = "SELECT id, nombre, descripcion, activo FROM especies WHERE activo = TRUE ORDER BY id";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Especie> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al consultar catálogo de especies", e);
        }
    }

    @Override
    public Optional<Especie> findById(Long id) {
        String sql = "SELECT id, nombre, descripcion, activo FROM especies WHERE id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar especie " + id, e);
        }
    }

    @Override
    public Optional<Especie> findByNombreIgnoreCase(String nombre) {
        String sql = "SELECT id, nombre, descripcion, activo FROM especies WHERE LOWER(BTRIM(nombre)) = LOWER(?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar especie por nombre", e);
        }
    }

    private Especie mapear(ResultSet rs) throws SQLException {
        return new Especie(
                rs.getLong("id"),
                rs.getString("nombre"),
                rs.getString("descripcion"),
                rs.getBoolean("activo"));
    }
}
