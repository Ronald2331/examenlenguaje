package edu.uio.clinicaveterinaria.service;

import edu.uio.clinicaveterinaria.dto.ErrorImportacionCsv;
import edu.uio.clinicaveterinaria.dto.EstadoImportacionCsv;
import edu.uio.clinicaveterinaria.dto.TablaCsvInfo;
import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Servicio de carga masiva CSV para PostgreSQL con procesamiento por lotes (JDBC Batch),
 * seguimiento en tiempo real y notificación detallada por número de fila.
 */
public class CsvImportService {

    public static final String TABLA_CONSULTAS = "consulta_veterinaria";
    public static final String TABLA_USUARIOS = "usuarios";

    private static final int TAMANO_LOTE = 500;
    private static final int MAX_ERRORES_DETALLE = 300;
    private static final int MAX_HISTORIAL = 20;
    private static final List<String> ESPECIES = List.of("Perro", "Gato", "Ave", "Conejo", "Otro");

    private final DataSource dataSource;
    private final PasswordHasher passwordHasher = new PasswordHasher();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "csv-import-worker");
        t.setDaemon(true);
        return t;
    });
    private final Map<String, JobState> trabajos = new ConcurrentHashMap<>();
    private final ConcurrentLinkedDeque<String> historialIds = new ConcurrentLinkedDeque<>();

    public CsvImportService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<TablaCsvInfo> listarTablas() {
        return List.of(
                new TablaCsvInfo(
                        TABLA_CONSULTAS,
                        "Consultas médicas veterinarias (mascota, dueno, especie, motivo)",
                        List.of("mascota", "dueno", "especie", "motivo"),
                        contarRegistros(TABLA_CONSULTAS)),
                new TablaCsvInfo(
                        TABLA_USUARIOS,
                        "Usuarios del sistema con cédula ecuatoriana (username, password_hash, nombre_completo, cedula, rol)",
                        List.of("username", "password_hash", "nombre_completo", "cedula", "rol"),
                        contarRegistros(TABLA_USUARIOS))
        );
    }

    public EstadoImportacionCsv iniciarImportacion(String tabla, String nombreArchivo, InputStream csvStream) {
        if (tabla == null || (!TABLA_CONSULTAS.equals(tabla) && !TABLA_USUARIOS.equals(tabla))) {
            throw new IllegalArgumentException(
                    "Tabla no válida. Seleccione 'consulta_veterinaria' o 'usuarios'.");
        }
        if (nombreArchivo == null || !nombreArchivo.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new IllegalArgumentException("El archivo debe tener extensión .csv.");
        }

        Path archivoTemporal = null;
        try {
            archivoTemporal = Files.createTempFile("clinica-csv-", ".csv");
            Files.copy(csvStream, archivoTemporal, StandardCopyOption.REPLACE_EXISTING);

            EncabezadoInfo info = inspeccionarArchivo(archivoTemporal, tabla);
            String jobId = UUID.randomUUID().toString().substring(0, 8);
            JobState job = new JobState(jobId, tabla, nombreArchivo, info.totalRegistros());
            trabajos.put(jobId, job);
            historialIds.addFirst(jobId);
            while (historialIds.size() > MAX_HISTORIAL) {
                String antiguo = historialIds.pollLast();
                if (antiguo != null) {
                    trabajos.remove(antiguo);
                }
            }

            final Path rutaTrabajo = archivoTemporal;
            executor.submit(() -> procesarArchivo(job, rutaTrabajo, info.indicesColumnas()));
            return job.snapshot();
        } catch (IllegalArgumentException e) {
            borrarTemporal(archivoTemporal);
            throw e;
        } catch (IOException e) {
            borrarTemporal(archivoTemporal);
            throw new IllegalStateException("No se pudo leer el archivo CSV cargado.", e);
        }
    }

    public EstadoImportacionCsv obtenerEstado(String jobId) {
        JobState job = trabajos.get(jobId);
        return job == null ? null : job.snapshot();
    }

    public List<EstadoImportacionCsv> listarHistorial() {
        List<EstadoImportacionCsv> lista = new ArrayList<>();
        for (String id : historialIds) {
            JobState job = trabajos.get(id);
            if (job != null) {
                lista.add(job.snapshot());
            }
        }
        return lista;
    }

    private EncabezadoInfo inspeccionarArchivo(Path ruta, String tabla) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(ruta, StandardCharsets.UTF_8)) {
            String primeraLinea = null;
            String linea;
            while ((linea = reader.readLine()) != null) {
                linea = CsvParser.limpiarBom(linea);
                if (!linea.isBlank()) {
                    primeraLinea = linea;
                    break;
                }
            }
            if (primeraLinea == null) {
                throw new IllegalArgumentException("El archivo CSV está vacío.");
            }

            List<String> headers = CsvParser.parseLine(primeraLinea);
            Map<String, Integer> indices = mapearEncabezados(headers, tabla);

            long filasDatos = 0;
            while ((linea = reader.readLine()) != null) {
                if (!linea.isBlank()) {
                    filasDatos++;
                }
            }
            if (filasDatos == 0) {
                throw new IllegalArgumentException("El archivo CSV solo contiene encabezados y no tiene registros.");
            }
            return new EncabezadoInfo(indices, filasDatos);
        }
    }

    private Map<String, Integer> mapearEncabezados(List<String> headers, String tabla) {
        Map<String, Integer> mapa = new HashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            String col = headers.get(i).strip().toLowerCase(Locale.ROOT);
            if (!col.isEmpty()) {
                mapa.putIfAbsent(col, i);
            }
        }

        if (TABLA_CONSULTAS.equals(tabla)) {
            List<String> requeridas = List.of("mascota", "dueno", "especie", "motivo");
            verificarColumnas(mapa, requeridas, tabla);
        } else {
            List<String> requeridas = new ArrayList<>(List.of("username", "nombre_completo", "cedula", "rol"));
            verificarColumnas(mapa, requeridas, tabla);
            if (!mapa.containsKey("password_hash") && !mapa.containsKey("password")) {
                throw new IllegalArgumentException(
                        "Encabezado CSV inválido para 'usuarios': falta la columna 'password_hash' (o 'password').");
            }
        }
        return mapa;
    }

    private void verificarColumnas(Map<String, Integer> mapa, List<String> requeridas, String tabla) {
        List<String> faltantes = requeridas.stream()
                .filter(c -> !mapa.containsKey(c))
                .toList();
        if (!faltantes.isEmpty()) {
            throw new IllegalArgumentException(
                    "Encabezado CSV inválido para '" + tabla + "'. Faltan columnas: " + String.join(", ", faltantes));
        }
    }

    private void procesarArchivo(JobState job, Path ruta, Map<String, Integer> indices) {
        job.inicioNanos = System.nanoTime();
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            if (TABLA_CONSULTAS.equals(job.tabla)) {
                importarConsultas(job, ruta, indices, connection);
            } else {
                importarUsuarios(job, ruta, indices, connection);
            }
            job.finalizar();
        } catch (Exception e) {
            job.marcarErrorFatal("Error inesperado durante la importación: " + e.getMessage());
        } finally {
            borrarTemporal(ruta);
        }
    }

    private void importarConsultas(JobState job, Path ruta, Map<String, Integer> indices, Connection connection)
            throws IOException, SQLException {
        Map<String, Long> especiesPorNombre = cargarMapaEspecies(connection);
        String sql = "INSERT INTO consulta_veterinaria (mascota, dueno, especie, especie_id, motivo) VALUES (?, ?, ?, ?, ?)";
        Set<String> clavesArchivo = new HashSet<>();
        List<FilaValidada<ConsultaCsvRow>> lote = new ArrayList<>(TAMANO_LOTE);

        try (BufferedReader reader = Files.newBufferedReader(ruta, StandardCharsets.UTF_8);
             PreparedStatement ps = connection.prepareStatement(sql)) {
            boolean headerLeido = false;
            int numFila = 0;
            String linea;
            while ((linea = reader.readLine()) != null) {
                numFila++;
                if (numFila == 1) {
                    linea = CsvParser.limpiarBom(linea);
                }
                if (linea.isBlank()) {
                    continue;
                }
                if (!headerLeido) {
                    headerLeido = true;
                    continue;
                }

                try {
                    List<String> cols = CsvParser.parseLine(linea);
                    String mascota = validarTextoConsulta(obtenerCampo(cols, indices, "mascota"),
                            "El nombre de la mascota es obligatorio", 60);
                    String dueno = validarTextoConsulta(obtenerCampo(cols, indices, "dueno"),
                            "El nombre del dueño es obligatorio", 80);
                    String especieRaw = validarTextoConsulta(obtenerCampo(cols, indices, "especie"),
                            "La especie es obligatoria", 30);
                    String motivo = validarTextoConsulta(obtenerCampo(cols, indices, "motivo"),
                            "El motivo es obligatorio", 250);

                    if (!mascota.matches("[\\p{L}0-9][\\p{L}0-9 .'-]*")) {
                        throw new IllegalArgumentException("El nombre de la mascota contiene caracteres no válidos.");
                    }
                    if (!dueno.matches("[\\p{L}][\\p{L} .'-]+")) {
                        throw new IllegalArgumentException("El nombre del dueño debe contener solo letras y espacios.");
                    }
                    String especie = ESPECIES.stream()
                            .filter(s -> s.equalsIgnoreCase(especieRaw))
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException(
                                    "Especie inválida ('" + especieRaw + "'). Use: Perro, Gato, Ave, Conejo u Otro."));
                    if (motivo.length() < 5) {
                        throw new IllegalArgumentException("El motivo debe tener al menos 5 caracteres.");
                    }

                    String clave = mascota.toLowerCase(Locale.ROOT) + "\0"
                            + dueno.toLowerCase(Locale.ROOT) + "\0"
                            + especie.toLowerCase(Locale.ROOT) + "\0"
                            + motivo.toLowerCase(Locale.ROOT);
                    if (!clavesArchivo.add(clave)) {
                        job.registrarError(numFila, "DUPLICADO",
                                "Registro duplicado dentro del mismo archivo CSV.", linea);
                        job.procesados.incrementAndGet();
                        continue;
                    }

                    Long especieId = especiesPorNombre.get(especie.toLowerCase(Locale.ROOT));
                    if (especieId == null) {
                        throw new IllegalArgumentException(
                                "La especie '" + especie + "' no está registrada en la tabla especies.");
                    }

                    lote.add(new FilaValidada<>(numFila, linea,
                            new ConsultaCsvRow(mascota, dueno, especie, especieId, motivo)));
                    if (lote.size() >= TAMANO_LOTE) {
                        ejecutarLoteConRespaldo(job, connection, ps, lote, (stmt, d) -> {
                            stmt.setString(1, d.mascota());
                            stmt.setString(2, d.dueno());
                            stmt.setString(3, d.especie());
                            stmt.setLong(4, d.especieId());
                            stmt.setString(5, d.motivo());
                        });
                    }
                } catch (IllegalArgumentException e) {
                    job.registrarError(numFila, "FORMATO", e.getMessage(), linea);
                    job.procesados.incrementAndGet();
                }
            }
            if (!lote.isEmpty()) {
                ejecutarLoteConRespaldo(job, connection, ps, lote, (stmt, d) -> {
                    stmt.setString(1, d.mascota());
                    stmt.setString(2, d.dueno());
                    stmt.setString(3, d.especie());
                    stmt.setLong(4, d.especieId());
                    stmt.setString(5, d.motivo());
                });
            }
        }
    }

    private Map<String, Long> cargarMapaEspecies(Connection connection) throws SQLException {
        Map<String, Long> mapa = new HashMap<>();
        try (PreparedStatement ps = connection.prepareStatement("SELECT id, nombre FROM especies");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                mapa.put(rs.getString("nombre").strip().toLowerCase(Locale.ROOT), rs.getLong("id"));
            }
        }
        return mapa;
    }

    private record ConsultaCsvRow(String mascota, String dueno, String especie, Long especieId, String motivo) { }

    private void importarUsuarios(JobState job, Path ruta, Map<String, Integer> indices, Connection connection)
            throws IOException, SQLException {
        String sql = "INSERT INTO usuarios (username, password_hash, nombre_completo, cedula, rol) VALUES (?, ?, ?, ?, ?)";
        Set<String> usernamesArchivo = new HashSet<>();
        Set<String> cedulasArchivo = new HashSet<>();
        List<FilaValidada<String[]>> lote = new ArrayList<>(TAMANO_LOTE);
        String colPassword = indices.containsKey("password_hash") ? "password_hash" : "password";

        try (BufferedReader reader = Files.newBufferedReader(ruta, StandardCharsets.UTF_8);
             PreparedStatement ps = connection.prepareStatement(sql)) {
            boolean headerLeido = false;
            int numFila = 0;
            String linea;
            while ((linea = reader.readLine()) != null) {
                numFila++;
                if (numFila == 1) {
                    linea = CsvParser.limpiarBom(linea);
                }
                if (linea.isBlank()) {
                    continue;
                }
                if (!headerLeido) {
                    headerLeido = true;
                    continue;
                }

                try {
                    List<String> cols = CsvParser.parseLine(linea);
                    String username = obtenerCampo(cols, indices, "username").trim().toLowerCase(Locale.ROOT);
                    String passwordRaw = obtenerCampo(cols, indices, colPassword);
                    String nombre = obtenerCampo(cols, indices, "nombre_completo").trim();
                    String cedulaRaw = obtenerCampo(cols, indices, "cedula");
                    String rolRaw = obtenerCampo(cols, indices, "rol").trim().toUpperCase(Locale.ROOT);

                    if (!username.matches("[a-z0-9._-]{3,50}")) {
                        throw new IllegalArgumentException(
                                "Username inválido ('" + username + "'): use 3-50 caracteres alfanuméricos, punto o guion.");
                    }
                    if (passwordRaw == null || passwordRaw.isBlank() || passwordRaw.length() > 255) {
                        throw new IllegalArgumentException("La contraseña o hash es obligatorio.");
                    }
                    String passwordHash;
                    if (passwordRaw.startsWith("pbkdf2_sha256$")) {
                        if (passwordRaw.split("\\$", -1).length != 4) {
                            throw new IllegalArgumentException("El formato del hash pbkdf2_sha256 es inválido.");
                        }
                        passwordHash = passwordRaw;
                    } else {
                        if (passwordRaw.length() < 6) {
                            throw new IllegalArgumentException("La contraseña debe tener al menos 6 caracteres.");
                        }
                        passwordHash = passwordHasher.hash(passwordRaw);
                    }

                    if (nombre.isBlank() || nombre.length() > 120) {
                        throw new IllegalArgumentException("El nombre completo es obligatorio (máximo 120 caracteres).");
                    }
                    String cedula = CedulaEcuatorianaValidator.validarONormalizar(cedulaRaw);
                    if (!AuthService.ROL_ADMIN.equals(rolRaw) && !AuthService.ROL_VETERINARIO.equals(rolRaw)) {
                        throw new IllegalArgumentException(
                                "Rol inválido ('" + rolRaw + "'). Solo se permite ADMIN o VETERINARIO.");
                    }

                    if (!usernamesArchivo.add(username)) {
                        job.registrarError(numFila, "DUPLICADO",
                                "Username duplicado dentro del archivo CSV: " + username, linea);
                        job.procesados.incrementAndGet();
                        continue;
                    }
                    if (!cedulasArchivo.add(cedula)) {
                        job.registrarError(numFila, "DUPLICADO",
                                "Cédula duplicada dentro del archivo CSV: " + cedula, linea);
                        job.procesados.incrementAndGet();
                        continue;
                    }

                    lote.add(new FilaValidada<>(numFila, linea,
                            new String[]{username, passwordHash, nombre, cedula, rolRaw}));
                    if (lote.size() >= TAMANO_LOTE) {
                        ejecutarLoteConRespaldo(job, connection, ps, lote, (stmt, d) -> {
                            stmt.setString(1, d[0]);
                            stmt.setString(2, d[1]);
                            stmt.setString(3, d[2]);
                            stmt.setString(4, d[3]);
                            stmt.setString(5, d[4]);
                        });
                    }
                } catch (IllegalArgumentException e) {
                    job.registrarError(numFila, "FORMATO", e.getMessage(), linea);
                    job.procesados.incrementAndGet();
                }
            }
            if (!lote.isEmpty()) {
                ejecutarLoteConRespaldo(job, connection, ps, lote, (stmt, d) -> {
                    stmt.setString(1, d[0]);
                    stmt.setString(2, d[1]);
                    stmt.setString(3, d[2]);
                    stmt.setString(4, d[3]);
                    stmt.setString(5, d[4]);
                });
            }
        }
    }

    private <T> void ejecutarLoteConRespaldo(
            JobState job,
            Connection connection,
            PreparedStatement ps,
            List<FilaValidada<T>> lote,
            ParamSetter<T> setter) throws SQLException {

        Savepoint spLote = connection.setSavepoint("lote");
        try {
            ps.clearBatch();
            for (FilaValidada<T> fila : lote) {
                setter.accept(ps, fila.datos());
                ps.addBatch();
            }
            ps.executeBatch();
            connection.releaseSavepoint(spLote);
            connection.commit();
            job.insertados.addAndGet(lote.size());
            job.procesados.addAndGet(lote.size());
        } catch (SQLException ex) {
            connection.rollback(spLote);
            for (FilaValidada<T> fila : lote) {
                Savepoint spFila = connection.setSavepoint("fila");
                try {
                    setter.accept(ps, fila.datos());
                    ps.executeUpdate();
                    connection.releaseSavepoint(spFila);
                    job.insertados.incrementAndGet();
                } catch (SQLException rowEx) {
                    connection.rollback(spFila);
                    if ("23505".equals(rowEx.getSQLState())) {
                        job.registrarError(fila.numeroFila(), "DUPLICADO",
                                describirDuplicadoBd(rowEx), fila.contenidoRaw());
                    } else {
                        job.registrarError(fila.numeroFila(), "BASE_DATOS",
                                "Error al insertar en PostgreSQL: " + limpiarMensajeSql(rowEx), fila.contenidoRaw());
                    }
                }
                job.procesados.incrementAndGet();
            }
            connection.commit();
        } finally {
            lote.clear();
            job.actualizarTiempo();
        }
    }

    private String describirDuplicadoBd(SQLException e) {
        String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase(Locale.ROOT);
        if (msg.contains("cedula")) {
            return "Registro duplicado: la cédula ya existe en la base de datos.";
        }
        if (msg.contains("username")) {
            return "Registro duplicado: el username ya existe en la base de datos.";
        }
        return "Registro duplicado: ya existe en la base de datos.";
    }

    private String limpiarMensajeSql(SQLException e) {
        String msg = e.getMessage();
        if (msg == null) return "violación de restricción";
        int idx = msg.indexOf('\n');
        return idx > 0 ? msg.substring(0, idx) : msg;
    }

    private String obtenerCampo(List<String> cols, Map<String, Integer> indices, String nombreCol) {
        Integer idx = indices.get(nombreCol);
        if (idx == null || idx >= cols.size()) {
            throw new IllegalArgumentException("Falta el campo '" + nombreCol + "' en la fila.");
        }
        return cols.get(idx);
    }

    private String validarTextoConsulta(String valor, String mensajeObligatorio, int maxLen) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensajeObligatorio);
        }
        String limpio = valor.strip().replaceAll("\\s+", " ");
        if (limpio.length() > maxLen) {
            throw new IllegalArgumentException("El campo excede el máximo de " + maxLen + " caracteres.");
        }
        return limpio;
    }

    private long contarRegistros(String tabla) {
        String sql = "SELECT COUNT(*) FROM " + tabla;
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            return 0L;
        }
    }

    private void borrarTemporal(Path ruta) {
        if (ruta != null) {
            try {
                Files.deleteIfExists(ruta);
            } catch (IOException ignored) {
            }
        }
    }

    @FunctionalInterface
    private interface ParamSetter<T> {
        void accept(PreparedStatement ps, T datos) throws SQLException;
    }

    private record EncabezadoInfo(Map<String, Integer> indicesColumnas, long totalRegistros) { }

    private record FilaValidada<T>(int numeroFila, String contenidoRaw, T datos) { }

    private static final class JobState {
        final String jobId;
        final String tabla;
        final String nombreArchivo;
        final long totalRegistros;
        final AtomicLong procesados = new AtomicLong(0);
        final AtomicLong insertados = new AtomicLong(0);
        final AtomicLong errores = new AtomicLong(0);
        final List<ErrorImportacionCsv> detalleErrores = Collections.synchronizedList(new ArrayList<>());

        volatile long inicioNanos = System.nanoTime();
        volatile long tiempoMs = 0;
        volatile String estado = "EN_PROCESO";
        volatile String mensaje = "Procesando archivo CSV...";

        JobState(String jobId, String tabla, String nombreArchivo, long totalRegistros) {
            this.jobId = jobId;
            this.tabla = tabla;
            this.nombreArchivo = nombreArchivo;
            this.totalRegistros = totalRegistros;
        }

        void registrarError(int fila, String tipo, String motivo, String raw) {
            errores.incrementAndGet();
            synchronized (detalleErrores) {
                if (detalleErrores.size() < MAX_ERRORES_DETALLE) {
                    String preview = raw == null ? "" : (raw.length() > 140 ? raw.substring(0, 140) + "..." : raw);
                    detalleErrores.add(new ErrorImportacionCsv(fila, tipo, motivo, preview));
                }
            }
        }

        void actualizarTiempo() {
            this.tiempoMs = Math.max(1L, (System.nanoTime() - inicioNanos) / 1_000_000L);
        }

        void finalizar() {
            actualizarTiempo();
            long ok = insertados.get();
            long err = errores.get();
            if (err == 0) {
                estado = "COMPLETADO";
                mensaje = "Importación completada correctamente: " + ok + " registros ingresados sin errores.";
            } else {
                estado = "COMPLETADO_CON_ERRORES";
                mensaje = "Importación finalizada con errores: " + ok + " ingresados y " + err + " con error.";
            }
        }

        void marcarErrorFatal(String msg) {
            actualizarTiempo();
            estado = "ERROR";
            mensaje = msg;
        }

        EstadoImportacionCsv snapshot() {
            long proc = procesados.get();
            long ins = insertados.get();
            long err = errores.get();
            long ms = "EN_PROCESO".equals(estado)
                    ? Math.max(1L, (System.nanoTime() - inicioNanos) / 1_000_000L)
                    : Math.max(1L, tiempoMs);
            double velocidad = ins > 0 ? Math.round((ins * 1000.0 / ms) * 100.0) / 100.0 : 0.0;
            List<ErrorImportacionCsv> copiaErrores;
            synchronized (detalleErrores) {
                copiaErrores = new ArrayList<>(detalleErrores);
            }
            long omitidos = Math.max(0L, err - copiaErrores.size());
            return new EstadoImportacionCsv(
                    jobId, tabla, nombreArchivo, estado,
                    totalRegistros, proc, ins, err, ms, velocidad,
                    mensaje, omitidos, copiaErrores);
        }
    }
}
