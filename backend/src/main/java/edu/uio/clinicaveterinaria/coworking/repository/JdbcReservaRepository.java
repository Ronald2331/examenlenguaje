package edu.uio.clinicaveterinaria.coworking.repository;

import edu.uio.clinicaveterinaria.coworking.model.Reserva;
import edu.uio.clinicaveterinaria.coworking.service.ReservaConflictoException;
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

/** Implementación JDBC pura y parametrizada para el CRUD de reservas de coworking. */
public class JdbcReservaRepository implements ReservaRepository {

    private static final String SELECT_BASE =
            "SELECT r.id, r.codigo, r.responsable, r.fecha, r.personas, r.valor, r.estado, "
            + "r.sala_id, s.nombre AS sala_nombre, s.capacidad AS sala_capacidad "
            + "FROM reserva r INNER JOIN sala s ON r.sala_id = s.id";

    private final DataSource dataSource;

    public JdbcReservaRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Reserva> findAll() {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " ORDER BY r.id");
             ResultSet rs = ps.executeQuery()) {
            List<Reserva> reservas = new ArrayList<>();
            while (rs.next()) {
                reservas.add(mapear(rs));
            }
            return reservas;
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar las reservas", e);
        }
    }

    @Override
    public Optional<Reserva> findById(Long id) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " WHERE r.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar la reserva " + id, e);
        }
    }

    @Override
    public Optional<Reserva> findByCodigoIgnoreCase(String codigo) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " WHERE LOWER(BTRIM(r.codigo)) = LOWER(?)")) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al consultar la reserva por código " + codigo, e);
        }
    }

    @Override
    public boolean existsByCodigoIgnoreCase(String codigo, Long excludeId) {
        String sql = "SELECT EXISTS (SELECT 1 FROM reserva WHERE LOWER(BTRIM(codigo)) = LOWER(?)"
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
            throw new AccesoDatosException("Error al verificar duplicidad de código de reserva", e);
        }
    }

    @Override
    public Reserva save(Reserva reserva) {
        String sql = "INSERT INTO reserva (codigo, responsable, fecha, personas, valor, estado, sala_id) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            asignarCampos(ps, reserva);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new AccesoDatosException("No se generó el identificador de la reserva", null);
                }
                long id = rs.getLong(1);
                return new Reserva(
                        id,
                        reserva.getCodigo(),
                        reserva.getResponsable(),
                        reserva.getFecha(),
                        reserva.getPersonas(),
                        reserva.getValor(),
                        reserva.getEstado(),
                        reserva.getSalaId(),
                        reserva.getSalaNombre(),
                        reserva.getSalaCapacidad());
            }
        } catch (SQLException e) {
            throw traducirSqlException(e, reserva.getCodigo(), "Error al guardar la reserva");
        }
    }

    @Override
    public boolean update(Reserva reserva) {
        String sql = "UPDATE reserva SET codigo = ?, responsable = ?, fecha = ?, personas = ?, "
                + "valor = ?, estado = ?, sala_id = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            asignarCampos(ps, reserva);
            ps.setLong(8, reserva.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw traducirSqlException(e, reserva.getCodigo(), "Error al actualizar la reserva");
        }
    }

    @Override
    public boolean deleteById(Long id) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM reserva WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw traducirSqlException(e, null, "Error al eliminar la reserva");
        }
    }

    private void asignarCampos(PreparedStatement ps, Reserva reserva) throws SQLException {
        ps.setString(1, reserva.getCodigo());
        ps.setString(2, reserva.getResponsable());
        ps.setDate(3, Date.valueOf(reserva.getFecha()));
        ps.setInt(4, reserva.getPersonas());
        ps.setBigDecimal(5, reserva.getValor());
        ps.setString(6, reserva.getEstado());
        ps.setLong(7, reserva.getSalaId());
    }

    private Reserva mapear(ResultSet rs) throws SQLException {
        Date fechaSql = rs.getDate("fecha");
        return new Reserva(
                rs.getLong("id"),
                rs.getString("codigo"),
                rs.getString("responsable"),
                fechaSql != null ? fechaSql.toLocalDate() : null,
                rs.getInt("personas"),
                rs.getBigDecimal("valor"),
                rs.getString("estado"),
                rs.getLong("sala_id"),
                rs.getString("sala_nombre"),
                rs.getInt("sala_capacidad"));
    }

    private RuntimeException traducirSqlException(SQLException e, String codigo, String mensajeDefecto) {
        String sqlState = e.getSQLState();
        if ("23505".equals(sqlState)) {
            String detalle = codigo != null ? " (" + codigo + ")" : "";
            return new ReservaConflictoException("Ya existe una reserva registrada con ese código" + detalle + ".");
        }
        if ("23514".equals(sqlState)) {
            return new ReservaConflictoException(
                    "Los datos enviados incumplen una restricción CHECK de la base de datos.");
        }
        if ("23503".equals(sqlState)) {
            return new ReservaConflictoException("La sala seleccionada no existe o tiene referencias activas.");
        }
        return new AccesoDatosException(mensajeDefecto, e);
    }
}
