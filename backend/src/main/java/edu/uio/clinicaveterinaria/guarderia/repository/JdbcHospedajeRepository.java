package edu.uio.clinicaveterinaria.guarderia.repository;

import edu.uio.clinicaveterinaria.guarderia.model.Hospedaje;
import edu.uio.clinicaveterinaria.guarderia.service.HospedajeConflictoException;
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

/** Implementación JDBC pura y parametrizada para el CRUD de hospedajes de guardería canina. */
public class JdbcHospedajeRepository implements HospedajeRepository {

    private static final String SELECT_BASE =
            "SELECT h.id, h.codigo, h.mascota, h.dueno, h.cedula, h.fecha_ingreso, h.dias, h.valor, h.estado, "
            + "h.canil_id, c.nombre AS canil_nombre, c.tamanio AS canil_tamanio, "
            + "c.capacidad AS canil_capacidad, c.tarifa_dia AS canil_tarifa_dia "
            + "FROM hospedaje h INNER JOIN canil c ON h.canil_id = c.id";

    private final DataSource dataSource;

    public JdbcHospedajeRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Hospedaje> findAll() {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " ORDER BY h.id");
             ResultSet rs = ps.executeQuery()) {
            List<Hospedaje> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar los hospedajes caninos", e);
        }
    }

    @Override
    public Optional<Hospedaje> findById(Long id) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " WHERE h.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar el hospedaje " + id, e);
        }
    }

    @Override
    public Optional<Hospedaje> findByCodigoIgnoreCase(String codigo) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " WHERE LOWER(BTRIM(h.codigo)) = LOWER(?)")) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al consultar el hospedaje por código " + codigo, e);
        }
    }

    @Override
    public boolean existsByCodigoIgnoreCase(String codigo, Long excludeId) {
        String sql = "SELECT EXISTS (SELECT 1 FROM hospedaje WHERE LOWER(BTRIM(codigo)) = LOWER(?)"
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
            throw new AccesoDatosException("Error al verificar duplicidad de código de hospedaje", e);
        }
    }

    @Override
    public int countActivosByCanilId(Long canilId, Long excludeId) {
        String sql = "SELECT COUNT(*) FROM hospedaje WHERE canil_id = ? AND estado = 'ACTIVO'"
                + (excludeId == null ? "" : " AND id <> ?");
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, canilId);
            if (excludeId != null) {
                ps.setLong(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al contar hospedajes activos por canil", e);
        }
    }

    @Override
    public Hospedaje save(Hospedaje hospedaje) {
        String sql = "INSERT INTO hospedaje (codigo, mascota, dueno, cedula, fecha_ingreso, dias, valor, estado, canil_id) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            asignarParametros(ps, hospedaje);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    hospedaje.setId(rs.getLong("id"));
                }
            }
            return hospedaje;
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new HospedajeConflictoException("Ya existe un hospedaje con el código '" + hospedaje.getCodigo() + "'.");
            }
            throw new AccesoDatosException("Error al guardar el hospedaje", e);
        }
    }

    @Override
    public boolean update(Hospedaje hospedaje) {
        String sql = "UPDATE hospedaje SET codigo = ?, mascota = ?, dueno = ?, cedula = ?, "
                + "fecha_ingreso = ?, dias = ?, valor = ?, estado = ?, canil_id = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            asignarParametros(ps, hospedaje);
            ps.setLong(10, hospedaje.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new HospedajeConflictoException("Ya existe otro hospedaje con el código '" + hospedaje.getCodigo() + "'.");
            }
            throw new AccesoDatosException("Error al actualizar el hospedaje " + hospedaje.getId(), e);
        }
    }

    @Override
    public boolean deleteById(Long id) {
        String sql = "DELETE FROM hospedaje WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al eliminar el hospedaje " + id, e);
        }
    }

    private void asignarParametros(PreparedStatement ps, Hospedaje h) throws SQLException {
        ps.setString(1, h.getCodigo());
        ps.setString(2, h.getMascota());
        ps.setString(3, h.getDueno());
        ps.setString(4, h.getCedula());
        ps.setDate(5, Date.valueOf(h.getFechaIngreso()));
        ps.setInt(6, h.getDias());
        ps.setBigDecimal(7, h.getValor());
        ps.setString(8, h.getEstado());
        ps.setLong(9, h.getCanilId());
    }

    private Hospedaje mapear(ResultSet rs) throws SQLException {
        Date fecha = rs.getDate("fecha_ingreso");
        return new Hospedaje(
                rs.getLong("id"),
                rs.getString("codigo"),
                rs.getString("mascota"),
                rs.getString("dueno"),
                rs.getString("cedula"),
                fecha != null ? fecha.toLocalDate() : null,
                rs.getInt("dias"),
                rs.getBigDecimal("valor"),
                rs.getString("estado"),
                rs.getLong("canil_id"),
                rs.getString("canil_nombre"),
                rs.getString("canil_tamanio"),
                rs.getInt("canil_capacidad"),
                rs.getBigDecimal("canil_tarifa_dia"));
    }
}
