package edu.uio.clinicaveterinaria.guarderia.repository;

import edu.uio.clinicaveterinaria.guarderia.model.Canil;
import edu.uio.clinicaveterinaria.repository.AccesoDatosException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementación JDBC pura para consultar los caniles de la guardería en PostgreSQL. */
public class JdbcCanilRepository implements CanilRepository {

    private final DataSource dataSource;

    public JdbcCanilRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Canil> findAll() {
        String sql = "SELECT id, nombre, tamanio, capacidad, tarifa_dia FROM canil ORDER BY id";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Canil> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al consultar el catálogo de caniles", e);
        }
    }

    @Override
    public Optional<Canil> findById(Long id) {
        String sql = "SELECT id, nombre, tamanio, capacidad, tarifa_dia FROM canil WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al consultar el canil " + id, e);
        }
    }

    private Canil mapear(ResultSet rs) throws SQLException {
        return new Canil(
                rs.getLong("id"),
                rs.getString("nombre"),
                rs.getString("tamanio"),
                rs.getInt("capacidad"),
                rs.getBigDecimal("tarifa_dia"));
    }
}
