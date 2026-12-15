package edu.uio.clinicaveterinaria.repository;

import edu.uio.clinicaveterinaria.model.ConsultaVeterinaria;
import edu.uio.clinicaveterinaria.service.ConsultaDuplicadaException;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Repositorio con JDBC puro y sentencias parametrizadas (sin concatenar datos del usuario). */
public class JdbcConsultaRepository implements ConsultaRepository {
    private static final String CAMPOS =
            "SELECT c.id, c.mascota, c.dueno, c.especie_id, COALESCE(e.nombre, c.especie) AS especie, c.motivo "
            + "FROM consulta_veterinaria c LEFT JOIN especies e ON c.especie_id = e.id";
    private static final String IGUALES = "LOWER(BTRIM(mascota)) = LOWER(?) "
            + "AND LOWER(BTRIM(dueno)) = LOWER(?) "
            + "AND LOWER(BTRIM(especie)) = LOWER(?) "
            + "AND LOWER(BTRIM(motivo)) = LOWER(?)";
    private final DataSource dataSource;

    public JdbcConsultaRepository(DataSource dataSource) { this.dataSource = dataSource; }

    @Override
    public List<ConsultaVeterinaria> findAll() {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(CAMPOS + " ORDER BY c.id");
             ResultSet rs = ps.executeQuery()) {
            List<ConsultaVeterinaria> resultado = new ArrayList<>();
            while (rs.next()) resultado.add(mapear(rs));
            return resultado;
        } catch (SQLException e) { throw new AccesoDatosException("Error al listar consultas", e); }
    }

    @Override
    public Optional<ConsultaVeterinaria> findById(Long id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(CAMPOS + " WHERE c.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) { throw new AccesoDatosException("Error al buscar consulta " + id, e); }
    }

    @Override
    public boolean existsDuplicate(String mascota, String dueno, String especie, String motivo) {
        return existe(mascota, dueno, especie, motivo, null);
    }

    @Override
    public boolean existsDuplicateExceptId(String mascota, String dueno, String especie, String motivo, Long id) {
        return existe(mascota, dueno, especie, motivo, id);
    }

    private boolean existe(String mascota, String dueno, String especie, String motivo, Long idExcluido) {
        String sql = "SELECT EXISTS (SELECT 1 FROM consulta_veterinaria WHERE " + IGUALES
                + (idExcluido == null ? "" : " AND id <> ?") + ")";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, mascota);
            ps.setString(2, dueno);
            ps.setString(3, especie);
            ps.setString(4, motivo);
            if (idExcluido != null) ps.setLong(5, idExcluido);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getBoolean(1); }
        } catch (SQLException e) { throw new AccesoDatosException("Error al verificar duplicados", e); }
    }

    @Override
    public ConsultaVeterinaria save(ConsultaVeterinaria consulta) {
        String sql = "INSERT INTO consulta_veterinaria (mascota, dueno, especie, especie_id, motivo) "
                + "VALUES (?, ?, ?, ?, ?) RETURNING id";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            asignarCampos(ps, consulta);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new AccesoDatosException("No se generó el id", null);
                return new ConsultaVeterinaria(rs.getLong(1), consulta.getMascota(), consulta.getDueno(),
                        consulta.getEspecieId(), consulta.getEspecie(), consulta.getMotivo());
            }
        } catch (SQLException e) { throw traducir(e, "Error al guardar consulta"); }
    }

    @Override
    public boolean update(ConsultaVeterinaria consulta) {
        String sql = "UPDATE consulta_veterinaria SET mascota=?, dueno=?, especie=?, especie_id=?, motivo=? WHERE id=?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            asignarCampos(ps, consulta);
            ps.setLong(6, consulta.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { throw traducir(e, "Error al actualizar consulta"); }
    }

    @Override
    public boolean deleteById(Long id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM consulta_veterinaria WHERE id=?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { throw new AccesoDatosException("Error al eliminar consulta", e); }
    }

    private RuntimeException traducir(SQLException e, String mensaje) {
        if ("23505".equals(e.getSQLState()))
            return new ConsultaDuplicadaException("Ya existe una consulta con esos mismos datos");
        return new AccesoDatosException(mensaje, e);
    }

    private void asignarCampos(PreparedStatement ps, ConsultaVeterinaria consulta) throws SQLException {
        ps.setString(1, consulta.getMascota());
        ps.setString(2, consulta.getDueno());
        ps.setString(3, consulta.getEspecie());
        if (consulta.getEspecieId() != null) {
            ps.setLong(4, consulta.getEspecieId());
        } else {
            ps.setNull(4, Types.BIGINT);
        }
        ps.setString(5, consulta.getMotivo());
    }

    private ConsultaVeterinaria mapear(ResultSet rs) throws SQLException {
        long espId = rs.getLong("especie_id");
        Long especieId = rs.wasNull() ? null : espId;
        return new ConsultaVeterinaria(
                rs.getLong("id"),
                rs.getString("mascota"),
                rs.getString("dueno"),
                especieId,
                rs.getString("especie"),
                rs.getString("motivo"));
    }
}
