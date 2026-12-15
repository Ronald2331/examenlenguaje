<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="edu.uio.clinicaveterinaria.model.ConsultaVeterinaria" %>
<%!
    private String h(Object valor) {
        if (valor == null) return "";
        return valor.toString().replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
    private String selected(String actual, String valor) {
        return valor.equalsIgnoreCase(actual) ? " selected" : "";
    }
%>
<%
    @SuppressWarnings("unchecked")
    List<ConsultaVeterinaria> consultas = (List<ConsultaVeterinaria>) request.getAttribute("consultas");
    ConsultaVeterinaria edicion = (ConsultaVeterinaria) request.getAttribute("edicion");
    boolean editando = edicion != null;
    String contexto = request.getContextPath();
    String formMascota = request.getAttribute("formMascota") == null ? (editando ? edicion.getMascota() : "") : request.getAttribute("formMascota").toString();
    String formDueno = request.getAttribute("formDueno") == null ? (editando ? edicion.getDueno() : "") : request.getAttribute("formDueno").toString();
    String formEspecie = request.getAttribute("formEspecie") == null ? (editando ? edicion.getEspecie() : "") : request.getAttribute("formEspecie").toString();
    String formMotivo = request.getAttribute("formMotivo") == null ? (editando ? edicion.getMotivo() : "") : request.getAttribute("formMotivo").toString();
    String filtro = request.getAttribute("filtro") == null ? "" : request.getAttribute("filtro").toString();
    String exito = request.getAttribute("exito") == null ? "" : request.getAttribute("exito").toString();
%>
<!doctype html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Clínica Veterinaria | CRUD PostgreSQL</title>
  <style>
    :root {color-scheme:light;--navy:#163d47;--teal:#087e80;--pale:#f3f8f7;--line:#d9e8e6;--muted:#627982;}
    *{box-sizing:border-box}body{margin:0;background:var(--pale);color:#203c45;font-family:system-ui,-apple-system,Segoe UI,Arial,sans-serif}
    header{background:linear-gradient(115deg,#163943,#087e80);color:#fff;padding:30px max(20px,calc((100vw - 1120px)/2))}
    header h1{margin:0;font-size:28px}header p{margin:7px 0 0;opacity:.9}
    main{max-width:1120px;margin:auto;padding:26px 18px 52px}
    .seccion{background:#fff;border:1px solid var(--line);border-radius:15px;margin-bottom:20px;padding:24px;box-shadow:0 4px 18px #143d4610}
    h2{margin:0 0 8px;font-size:21px}.ayuda{margin:0 0 20px;color:var(--muted);font-size:14px}
    .campos{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:16px}.ancho{grid-column:1/-1}
    label{display:block;font-weight:650;font-size:14px;margin:0 0 7px}
    input,select,textarea{width:100%;padding:11px 12px;border:1px solid #bfd0cd;border-radius:8px;font:inherit;color:#213e47;background:white}
    textarea{min-height:90px;resize:vertical}input:focus,select:focus,textarea:focus{outline:2px solid #8acdcc}
    .acciones{display:flex;align-items:center;gap:10px;flex-wrap:wrap;margin-top:18px}
    button,.boton{font:inherit;display:inline-block;padding:10px 15px;border:0;border-radius:8px;background:var(--teal);color:white;text-decoration:none;cursor:pointer;font-weight:650}
    button:hover,.boton:hover{background:#056769}.secundario{color:#27565d;background:#e7f0ef;text-decoration:none;padding:10px 15px;border-radius:8px}
    .fila{display:flex;gap:8px;align-items:center;flex-wrap:wrap}.mini{font-size:12px;padding:7px 11px;border-radius:7px}
    .borrar{background:#b53d3e}.borrar:hover{background:#922c2d}.editar{background:#286b87}
    .aviso{border-radius:9px;margin-bottom:17px;padding:12px 14px;font-size:14px}.error{color:#8a2520;border:1px solid #efc1ba;background:#fff4f1}
    .exito{color:#1c6c43;border:1px solid #b7dfc4;background:#edfaf0}.busqueda{display:flex;gap:12px;align-items:end;flex-wrap:wrap}
    .busqueda .campo{flex:1;min-width:170px}.tabla{overflow-x:auto}table{width:100%;border-collapse:collapse;min-width:750px}
    td,th{text-align:left;padding:12px 10px;border-bottom:1px solid #e6efed;vertical-align:top}th{background:#f0f7f5;color:#36545b;font-size:13px}
    .especie{background:#e4f5f3;color:#086e70;border-radius:30px;font-size:12px;font-weight:700;padding:5px 9px;display:inline-block}
    .tag{font-size:12px;display:inline-block;border-radius:6px;padding:5px 9px;background:#eef5f9;color:#315a73;font-weight:600}
    .conteo{font-size:14px;color:var(--muted);margin:18px 0 10px}.pie{color:#67818b;font-size:12px;text-align:center}
    @media(max-width:640px){.campos{grid-template-columns:1fr}.seccion{padding:17px}.busqueda .campo{flex-basis:100%}header h1{font-size:24px}}
  </style>
</head>
<body>
<header>
  <h1>🐾 Clínica Veterinaria</h1>
  <p>Gestión de consultas · Java 21 · Spring Boot · Servlets · JDBC · PostgreSQL</p>
</header>
<main>
  <section class="seccion">
    <div class="fila" style="justify-content:space-between">
      <h2><%= editando ? "Editar consulta #" + edicion.getId() : "Registrar consulta veterinaria" %></h2>
      <span class="tag">CRUD persistente</span>
    </div>
    <p class="ayuda">Completa los datos de la mascota y su consulta. Ahora permanecen guardados después de reiniciar la aplicación.</p>
    <% if (request.getAttribute("error") != null) { %>
      <div class="aviso error" role="alert"><b>Error HTTP <%= h(request.getAttribute("estadoError")) %>:</b> <%= h(request.getAttribute("error")) %></div>
    <% } %>
    <% if ("creado".equals(exito) || "actualizado".equals(exito) || "eliminado".equals(exito)) { %>
      <div class="aviso exito" role="status">Registro <%= "creado".equals(exito) ? "creado" : "actualizado".equals(exito) ? "actualizado" : "eliminado" %> correctamente en PostgreSQL.</div>
    <% } %>
    <form action="<%= h(contexto) %>/consultas" method="post" accept-charset="UTF-8">
      <input type="hidden" name="operacion" value="<%= editando ? "actualizar" : "crear" %>">
      <% if (editando) { %><input type="hidden" name="id" value="<%= edicion.getId() %>"><% } %>
      <div class="campos">
        <div><label for="mascota">Nombre de la mascota</label>
          <input id="mascota" name="mascota" required maxlength="60" value="<%= h(formMascota) %>" placeholder="Ejemplo: Luna"></div>
        <div><label for="dueno">Nombre del dueño</label>
          <input id="dueno" name="dueno" required maxlength="80" value="<%= h(formDueno) %>" placeholder="Ejemplo: María Torres"></div>
        <div><label for="especie">Especie</label><select id="especie" name="especie" required>
          <option value="">Seleccionar...</option>
          <option value="Perro"<%= selected(formEspecie,"Perro") %>>Perro</option>
          <option value="Gato"<%= selected(formEspecie,"Gato") %>>Gato</option>
          <option value="Ave"<%= selected(formEspecie,"Ave") %>>Ave</option>
          <option value="Conejo"<%= selected(formEspecie,"Conejo") %>>Conejo</option>
          <option value="Otro"<%= selected(formEspecie,"Otro") %>>Otro</option>
        </select></div>
        <div class="ancho"><label for="motivo">Motivo de consulta</label>
          <textarea id="motivo" name="motivo" maxlength="250" minlength="5" required placeholder="Ejemplo: Vacunación anual"><%= h(formMotivo) %></textarea></div>
      </div>
      <div class="acciones">
        <button type="submit"><%= editando ? "Guardar cambios" : "Registrar consulta" %></button>
        <% if (editando) { %><a class="secundario" href="<%= h(contexto) %>/consultas">Cancelar edición</a><% } %>
      </div>
    </form>
  </section>
  <section class="seccion">
    <h2>Consultas registradas</h2>
    <p class="ayuda">Puedes listar, filtrar, editar y eliminar. La API JSON también está disponible en <code>/api/consultas</code>.</p>
    <form action="<%= h(contexto) %>/consultas" method="get" class="busqueda">
      <div class="campo"><label for="filtrar">Filtrar por especie</label><select id="filtrar" name="especie">
        <option value="">Todas</option>
        <option value="Perro"<%= selected(filtro,"Perro") %>>Perro</option>
        <option value="Gato"<%= selected(filtro,"Gato") %>>Gato</option>
        <option value="Ave"<%= selected(filtro,"Ave") %>>Ave</option>
        <option value="Conejo"<%= selected(filtro,"Conejo") %>>Conejo</option>
        <option value="Otro"<%= selected(filtro,"Otro") %>>Otro</option>
      </select></div>
      <button type="submit">Buscar (GET)</button>
      <a class="secundario" href="<%= h(contexto) %>/consultas">Mostrar todo</a>
    </form>
    <p class="conteo">Registros encontrados: <b><%= consultas.size() %></b></p>
    <div class="tabla"><table>
      <thead><tr><th>ID</th><th>Mascota</th><th>Dueño</th><th>Especie</th><th>Motivo</th><th>Acciones</th></tr></thead>
      <tbody>
      <% if (consultas.isEmpty()) { %><tr><td colspan="6">No hay consultas. Registra la primera para comenzar.</td></tr><% }
         else { for (ConsultaVeterinaria consulta : consultas) { %>
        <tr>
          <td><%= consulta.getId() %></td>
          <td><strong><%= h(consulta.getMascota()) %></strong></td>
          <td><%= h(consulta.getDueno()) %></td>
          <td><span class="especie"><%= h(consulta.getEspecie()) %></span></td>
          <td><%= h(consulta.getMotivo()) %></td>
          <td>
            <div class="fila">
              <a class="boton editar mini" href="<%= h(contexto) %>/consultas?editar=<%= consulta.getId() %>">Editar</a>
              <form method="post" action="<%= h(contexto) %>/consultas" onsubmit="return confirm('¿Eliminar esta consulta?');" style="margin:0">
                <input type="hidden" name="operacion" value="eliminar">
                <input type="hidden" name="id" value="<%= consulta.getId() %>">
                <button class="borrar mini" type="submit">Eliminar</button>
              </form>
            </div>
          </td>
        </tr>
      <% } } %>
      </tbody>
    </table></div>
  </section>
  <p class="pie">Clínica Veterinaria · Taller CRUD · Estudiante: Collaguazo Ronald</p>
</main>
</body>
</html>
