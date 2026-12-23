package edu.uio.clinicaveterinaria.biblioteca.repository;

import edu.uio.clinicaveterinaria.biblioteca.model.Libro;
import edu.uio.clinicaveterinaria.repository.AccesoDatosException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementación JDBC parametrizada para consultar el catálogo de libros. */
public class JdbcLibroRepository implements LibroRepository {

    private final DataSource dataSource;

    public JdbcLibroRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Libro> findAll() {
        String sql = "SELECT id, titulo, autor, ejemplares FROM libro ORDER BY id";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Libro> libros = new ArrayList<>();
            while (rs.next()) {
                libros.add(mapear(rs));
            }
            return libros;
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar los libros de la biblioteca", e);
        }
    }

    @Override
    public Optional<Libro> findById(Long id) {
        String sql = "SELECT id, titulo, autor, ejemplares FROM libro WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar el libro " + id, e);
        }
    }

    private Libro mapear(ResultSet rs) throws SQLException {
        return new Libro(
                rs.getLong("id"),
                rs.getString("titulo"),
                rs.getString("autor"),
                rs.getInt("ejemplares"));
    }
}
