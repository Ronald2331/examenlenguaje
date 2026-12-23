package edu.uio.clinicaveterinaria.biblioteca.repository;

import edu.uio.clinicaveterinaria.biblioteca.model.Prestamo;
import edu.uio.clinicaveterinaria.biblioteca.service.PrestamoConflictoException;
import edu.uio.clinicaveterinaria.repository.AccesoDatosException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementación JDBC pura y parametrizada para el CRUD de préstamos de biblioteca. */
public class JdbcPrestamoRepository implements PrestamoRepository {

    private static final String SELECT_BASE =
            "SELECT p.id, p.codigo, p.lector, p.cedula, p.fecha_prestamo, p.dias, p.valor, p.estado, "
            + "p.libro_id, l.titulo AS libro_titulo, l.autor AS libro_autor, l.ejemplares AS libro_ejemplares "
            + "FROM prestamo p INNER JOIN libro l ON p.libro_id = l.id";

    private final DataSource dataSource;

    public JdbcPrestamoRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Prestamo> findAll() {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " ORDER BY p.id");
             ResultSet rs = ps.executeQuery()) {
            List<Prestamo> prestamos = new ArrayList<>();
            while (rs.next()) {
                prestamos.add(mapear(rs));
            }
            return prestamos;
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar los préstamos", e);
        }
    }

    @Override
    public Optional<Prestamo> findById(Long id) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " WHERE p.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar el préstamo " + id, e);
        }
    }

    @Override
    public Optional<Prestamo> findByCodigoIgnoreCase(String codigo) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " WHERE LOWER(BTRIM(p.codigo)) = LOWER(?)")) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al consultar el préstamo por código " + codigo, e);
        }
    }

    @Override
    public boolean existsByCodigoIgnoreCase(String codigo, Long excludeId) {
        String sql = "SELECT EXISTS (SELECT 1 FROM prestamo WHERE LOWER(BTRIM(codigo)) = LOWER(?)"
                + (excludeId == null ? "" : " AND id <> ?") + ")";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, codigo);
            if (excludeId != null) {
                ps.setLong(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al verificar duplicidad de código de préstamo", e);
        }
    }

    @Override
    public int countActivosByLibroId(Long libroId, Long excludeId) {
        String sql = "SELECT COUNT(*) FROM prestamo WHERE libro_id = ? AND estado = 'ACTIVO'"
                + (excludeId == null ? "" : " AND id <> ?");
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, libroId);
            if (excludeId != null) {
                ps.setLong(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al contar préstamos activos del libro", e);
        }
    }

    @Override
    public Prestamo save(Prestamo prestamo) {
        String sql = "INSERT INTO prestamo (codigo, lector, cedula, fecha_prestamo, dias, valor, estado, libro_id) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            asignarCampos(ps, prestamo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new AccesoDatosException("No se generó el identificador del préstamo", null);
                }
                long id = rs.getLong(1);
                return new Prestamo(
                        id,
                        prestamo.getCodigo(),
                        prestamo.getLector(),
                        prestamo.getCedula(),
                        prestamo.getFechaPrestamo(),
                        prestamo.getDias(),
                        prestamo.getValor(),
                        prestamo.getEstado(),
                        prestamo.getLibroId(),
                        prestamo.getLibroTitulo(),
                        prestamo.getLibroAutor(),
                        prestamo.getLibroEjemplares());
            }
        } catch (SQLException e) {
            throw traducirSqlException(e, prestamo.getCodigo(), "Error al guardar el préstamo");
        }
    }

    @Override
    public boolean update(Prestamo prestamo) {
        String sql = "UPDATE prestamo SET codigo = ?, lector = ?, cedula = ?, fecha_prestamo = ?, "
                + "dias = ?, valor = ?, estado = ?, libro_id = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            asignarCampos(ps, prestamo);
            ps.setLong(9, prestamo.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw traducirSqlException(e, prestamo.getCodigo(), "Error al actualizar el préstamo");
        }
    }

    @Override
    public boolean deleteById(Long id) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM prestamo WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw traducirSqlException(e, null, "Error al eliminar el préstamo");
        }
    }

    private void asignarCampos(PreparedStatement ps, Prestamo prestamo) throws SQLException {
        ps.setString(1, prestamo.getCodigo());
        ps.setString(2, prestamo.getLector());
        ps.setString(3, prestamo.getCedula());
        ps.setDate(4, Date.valueOf(prestamo.getFechaPrestamo()));
        ps.setInt(5, prestamo.getDias());
        ps.setBigDecimal(6, prestamo.getValor());
        ps.setString(7, prestamo.getEstado());
        ps.setLong(8, prestamo.getLibroId());
    }

    private Prestamo mapear(ResultSet rs) throws SQLException {
        Date fechaSql = rs.getDate("fecha_prestamo");
        return new Prestamo(
                rs.getLong("id"),
                rs.getString("codigo"),
                rs.getString("lector"),
                rs.getString("cedula"),
                fechaSql != null ? fechaSql.toLocalDate() : null,
                rs.getInt("dias"),
                rs.getBigDecimal("valor"),
                rs.getString("estado"),
                rs.getLong("libro_id"),
                rs.getString("libro_titulo"),
                rs.getString("libro_autor"),
                rs.getInt("libro_ejemplares"));
    }

    private RuntimeException traducirSqlException(SQLException e, String codigo, String mensajeDefecto) {
        String sqlState = e.getSQLState();
        if ("23505".equals(sqlState)) {
            String detalle = codigo != null ? " (" + codigo + ")" : "";
            return new PrestamoConflictoException("Ya existe un préstamo registrado con ese código" + detalle + ".");
        }
        if ("23514".equals(sqlState)) {
            return new PrestamoConflictoException(
                    "Los datos enviados incumplen una restricción CHECK de la base de datos.");
        }
        if ("23503".equals(sqlState)) {
            return new PrestamoConflictoException("El libro seleccionado no existe o tiene referencias activas.");
        }
        return new AccesoDatosException(mensajeDefecto, e);
    }
}
