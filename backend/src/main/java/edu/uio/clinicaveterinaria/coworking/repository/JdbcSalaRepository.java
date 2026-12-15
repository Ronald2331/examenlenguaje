package edu.uio.clinicaveterinaria.coworking.repository;

import edu.uio.clinicaveterinaria.coworking.model.Sala;
import edu.uio.clinicaveterinaria.repository.AccesoDatosException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementación JDBC parametrizada para consultar el catálogo de salas. */
public class JdbcSalaRepository implements SalaRepository {

    private final DataSource dataSource;

    public JdbcSalaRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Sala> findAll() {
        String sql = "SELECT id, nombre, capacidad FROM sala ORDER BY capacidad, nombre";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Sala> salas = new ArrayList<>();
            while (rs.next()) {
                salas.add(mapear(rs));
            }
            return salas;
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar las salas de coworking", e);
        }
    }

    @Override
    public Optional<Sala> findById(Long id) {
        String sql = "SELECT id, nombre, capacidad FROM sala WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar la sala " + id, e);
        }
    }

    private Sala mapear(ResultSet rs) throws SQLException {
        return new Sala(
                rs.getLong("id"),
                rs.getString("nombre"),
                rs.getInt("capacidad"));
    }
}
