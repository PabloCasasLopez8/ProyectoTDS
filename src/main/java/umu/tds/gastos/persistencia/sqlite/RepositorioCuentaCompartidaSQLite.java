package umu.tds.gastos.persistencia.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.CuentaCompartida;
import umu.tds.gastos.model.CuentaEquitativa;
import umu.tds.gastos.model.CuentaPorcentual;
import umu.tds.gastos.model.GastoCompartido;
import umu.tds.gastos.model.Participacion;
import umu.tds.gastos.model.Persona;
import umu.tds.gastos.persistencia.RepositorioCategoria;
import umu.tds.gastos.persistencia.RepositorioCuentaCompartida;

public class RepositorioCuentaCompartidaSQLite implements RepositorioCuentaCompartida {

	private static final String TIPO_EQUITATIVA = "EQUITATIVA";
	private static final String TIPO_PORCENTUAL = "PORCENTUAL";

	private final BaseDatosSQLite baseDatos;
	private final RepositorioCategoria repositorioCategoria;

	public RepositorioCuentaCompartidaSQLite() {
		this(new RepositorioCategoriaSQLite());
	}

	public RepositorioCuentaCompartidaSQLite(RepositorioCategoria repositorioCategoria) {
		this.baseDatos = BaseDatosSQLite.getInstance();
		this.repositorioCategoria = Objects.requireNonNull(repositorioCategoria,
				"El repositorio de categorías no puede ser nulo.");
		crearTablas();
	}

	private void crearTablas() {
		String sqlCuentas = """
				CREATE TABLE IF NOT EXISTS cuentas_compartidas (
					id INTEGER PRIMARY KEY AUTOINCREMENT,
					nombre TEXT NOT NULL UNIQUE COLLATE NOCASE,
					tipo TEXT NOT NULL CHECK (tipo IN ('EQUITATIVA', 'PORCENTUAL'))
				);
				""";

		String sqlPersonas = """
				CREATE TABLE IF NOT EXISTS personas (
					id INTEGER PRIMARY KEY AUTOINCREMENT,
					nombre TEXT NOT NULL UNIQUE COLLATE NOCASE
				);
				""";

		String sqlParticipaciones = """
				CREATE TABLE IF NOT EXISTS participaciones (
					cuenta_id INTEGER NOT NULL,
					persona_id INTEGER NOT NULL,
					porcentaje REAL NOT NULL CHECK (porcentaje >= 0 AND porcentaje <= 100),
					PRIMARY KEY (cuenta_id, persona_id),
					FOREIGN KEY (cuenta_id) REFERENCES cuentas_compartidas(id),
					FOREIGN KEY (persona_id) REFERENCES personas(id)
				);
				""";

		String sqlGastos = """
				CREATE TABLE IF NOT EXISTS gastos_compartidos (
					id INTEGER PRIMARY KEY AUTOINCREMENT,
					cuenta_id INTEGER NOT NULL,
					categoria_id INTEGER NOT NULL,
					pagador_id INTEGER NOT NULL,
					cantidad REAL NOT NULL CHECK (cantidad > 0),
					fecha TEXT NOT NULL,
					descripcion TEXT NOT NULL,
					FOREIGN KEY (cuenta_id) REFERENCES cuentas_compartidas(id),
					FOREIGN KEY (categoria_id) REFERENCES categorias(id),
					FOREIGN KEY (pagador_id) REFERENCES personas(id)
				);
				""";

		try (Connection conexion = baseDatos.abrirConexion();
			 Statement stmt = conexion.createStatement()) {
			stmt.executeUpdate(sqlCuentas);
			stmt.executeUpdate(sqlPersonas);
			stmt.executeUpdate(sqlParticipaciones);
			stmt.executeUpdate(sqlGastos);
		} catch (SQLException e) {
			throw new RuntimeException("Error creando las tablas de cuentas compartidas.", e);
		}
	}

	@Override
	public CuentaCompartida guardar(CuentaCompartida cuenta) {
		Objects.requireNonNull(cuenta, "La cuenta compartida no puede ser nula.");

		if (cuenta.getId() != null) {
			throw new IllegalArgumentException("La cuenta compartida ya tiene un identificador asignado.");
		}
		if (buscarPorNombre(cuenta.getNombre()).isPresent()) {
			throw new IllegalArgumentException("Ya existe una cuenta compartida con el nombre: " + cuenta.getNombre());
		}

		for (GastoCompartido gasto : cuenta.getGastos()) {
			validarGastoNuevo(gasto);
		}

		String tipo = obtenerTipo(cuenta);
		String sqlCuenta = "INSERT INTO cuentas_compartidas (nombre, tipo) VALUES (?, ?)";
		String sqlParticipacion = "INSERT INTO participaciones (cuenta_id, persona_id, porcentaje) VALUES (?, ?, ?)";

		try (Connection conexion = baseDatos.abrirConexion()) {
			conexion.setAutoCommit(false);
			try {
				int cuentaId;
				try (PreparedStatement pstmt = conexion.prepareStatement(sqlCuenta, Statement.RETURN_GENERATED_KEYS)) {
					pstmt.setString(1, cuenta.getNombre());
					pstmt.setString(2, tipo);
					pstmt.executeUpdate();
					try (ResultSet rs = pstmt.getGeneratedKeys()) {
						if (!rs.next()) {
							throw new IllegalStateException("No se pudo recuperar el identificador de la cuenta compartida.");
						}
						cuentaId = rs.getInt(1);
					}
				}

				Map<Persona, Integer> idsPersonas = new LinkedHashMap<>();
				try (PreparedStatement pstmt = conexion.prepareStatement(sqlParticipacion)) {
					for (Participacion participacion : cuenta.getParticipaciones()) {
						Persona persona = participacion.getPersona();
						int personaId = obtenerOCrearPersona(conexion, persona);
						idsPersonas.put(persona, personaId);

						pstmt.setInt(1, cuentaId);
						pstmt.setInt(2, personaId);
						pstmt.setDouble(3, participacion.getPorcentaje());
						pstmt.executeUpdate();
					}
				}

				Map<GastoCompartido, Integer> idsGastos = new LinkedHashMap<>();
				for (GastoCompartido gasto : cuenta.getGastos()) {
					int pagadorId = idsPersonas.get(gasto.getPagador());
					int gastoId = insertarGasto(conexion, cuentaId, gasto, pagadorId);
					idsGastos.put(gasto, gastoId);
				}

				conexion.commit();

				cuenta.setId(cuentaId);
				idsPersonas.forEach(Persona::setId);
				idsGastos.forEach(GastoCompartido::setId);
				return cuenta;
			} catch (SQLException e) {
				conexion.rollback();
				throw e;
			} finally {
				conexion.setAutoCommit(true);
			}
		} catch (SQLException e) {
			throw new RuntimeException("Error guardando la cuenta compartida.", e);
		}
	}

	@Override
	public Optional<CuentaCompartida> buscarPorId(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}

		String sql = "SELECT id, nombre, tipo FROM cuentas_compartidas WHERE id = ?";

		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql)) {
			pstmt.setInt(1, id);
			try (ResultSet rs = pstmt.executeQuery()) {
				if (rs.next()) {
					return Optional.of(mapearCuenta(conexion, rs));
				}
				return Optional.empty();
			}
		} catch (SQLException e) {
			throw new RuntimeException("Error buscando cuenta compartida por id.", e);
		}
	}

	@Override
	public Optional<CuentaCompartida> buscarPorNombre(String nombre) {
		if (nombre == null || nombre.isBlank()) {
			throw new IllegalArgumentException("El nombre de la cuenta compartida no puede estar vacío.");
		}

		String sql = "SELECT id, nombre, tipo FROM cuentas_compartidas WHERE nombre = ? COLLATE NOCASE";

		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql)) {
			pstmt.setString(1, nombre.trim());
			try (ResultSet rs = pstmt.executeQuery()) {
				if (rs.next()) {
					return Optional.of(mapearCuenta(conexion, rs));
				}
				return Optional.empty();
			}
		} catch (SQLException e) {
			throw new RuntimeException("Error buscando cuenta compartida por nombre.", e);
		}
	}

	@Override
	public List<CuentaCompartida> listarTodos() {
		String sql = "SELECT id, nombre, tipo FROM cuentas_compartidas ORDER BY nombre ASC";
		List<CuentaCompartida> resultado = new ArrayList<>();

		try (Connection conexion = baseDatos.abrirConexion();
			 Statement stmt = conexion.createStatement();
			 ResultSet rs = stmt.executeQuery(sql)) {
			while (rs.next()) {
				resultado.add(mapearCuenta(conexion, rs));
			}
			return resultado;
		} catch (SQLException e) {
			throw new RuntimeException("Error listando las cuentas compartidas.", e);
		}
	}

	@Override
	public boolean eliminar(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}

		String sqlGastos = "DELETE FROM gastos_compartidos WHERE cuenta_id = ?";
		String sqlParticipaciones = "DELETE FROM participaciones WHERE cuenta_id = ?";
		String sqlCuenta = "DELETE FROM cuentas_compartidas WHERE id = ?";

		try (Connection conexion = baseDatos.abrirConexion()) {
			conexion.setAutoCommit(false);
			try {
				try (PreparedStatement pstmt = conexion.prepareStatement(sqlGastos)) {
					pstmt.setInt(1, id);
					pstmt.executeUpdate();
				}

				try (PreparedStatement pstmt = conexion.prepareStatement(sqlParticipaciones)) {
					pstmt.setInt(1, id);
					pstmt.executeUpdate();
				}

				int filasBorradas;
				try (PreparedStatement pstmt = conexion.prepareStatement(sqlCuenta)) {
					pstmt.setInt(1, id);
					filasBorradas = pstmt.executeUpdate();
				}

				conexion.commit();
				return filasBorradas > 0;
			} catch (SQLException e) {
				conexion.rollback();
				throw e;
			} finally {
				conexion.setAutoCommit(true);
			}
		} catch (SQLException e) {
			throw new RuntimeException("Error eliminando la cuenta compartida.", e);
		}
	}

	@Override
	public GastoCompartido guardarGasto(int cuentaId, GastoCompartido gasto) {
		if (cuentaId <= 0) {
			throw new IllegalArgumentException("El identificador de la cuenta debe ser positivo.");
		}
		validarGastoNuevo(gasto);

		try (Connection conexion = baseDatos.abrirConexion()) {
			int pagadorId = buscarPagadorEnCuenta(conexion, cuentaId, gasto.getPagador())
					.orElseThrow(() -> new IllegalArgumentException(
							"El pagador no pertenece a la cuenta compartida indicada."));

			int gastoId = insertarGasto(conexion, cuentaId, gasto, pagadorId);
			gasto.getPagador().setId(pagadorId);
			gasto.setId(gastoId);
			return gasto;
		} catch (SQLException e) {
			throw new RuntimeException("Error guardando el gasto compartido.", e);
		}
	}

	@Override
	public boolean actualizarGasto(GastoCompartido gasto) {
		Objects.requireNonNull(gasto, "El gasto compartido no puede ser nulo.");
		if (gasto.getId() == null || gasto.getId() <= 0) {
			throw new IllegalArgumentException("El gasto compartido debe tener un identificador válido.");
		}
		if (gasto.getCategoria().getId() == null) {
			throw new IllegalArgumentException("La categoría del gasto debe estar guardada en la base de datos.");
		}

		String sqlCuenta = "SELECT cuenta_id FROM gastos_compartidos WHERE id = ?";
		String sqlUpdate = """
				UPDATE gastos_compartidos
				SET categoria_id = ?, pagador_id = ?, cantidad = ?, fecha = ?, descripcion = ?
				WHERE id = ?
				""";

		try (Connection conexion = baseDatos.abrirConexion()) {
			Integer cuentaId = null;
			try (PreparedStatement pstmt = conexion.prepareStatement(sqlCuenta)) {
				pstmt.setInt(1, gasto.getId());
				try (ResultSet rs = pstmt.executeQuery()) {
					if (rs.next()) {
						cuentaId = rs.getInt("cuenta_id");
					}
				}
			}
			if (cuentaId == null) {
				return false;
			}

			int pagadorId = buscarPagadorEnCuenta(conexion, cuentaId, gasto.getPagador())
					.orElseThrow(() -> new IllegalArgumentException(
							"El pagador no pertenece a la cuenta compartida."));

			try (PreparedStatement pstmt = conexion.prepareStatement(sqlUpdate)) {
				pstmt.setInt(1, gasto.getCategoria().getId());
				pstmt.setInt(2, pagadorId);
				pstmt.setDouble(3, gasto.getCantidad());
				pstmt.setString(4, gasto.getFecha().toString());
				pstmt.setString(5, gasto.getDescripcion());
				pstmt.setInt(6, gasto.getId());
				int filas = pstmt.executeUpdate();
				if (filas > 0) {
					gasto.getPagador().setId(pagadorId);
					return true;
				}
				return false;
			}
		} catch (SQLException e) {
			throw new RuntimeException("Error actualizando el gasto compartido.", e);
		}
	}

	@Override
	public boolean eliminarGasto(int gastoId) {
		if (gastoId <= 0) {
			throw new IllegalArgumentException("El identificador del gasto debe ser positivo.");
		}

		String sql = "DELETE FROM gastos_compartidos WHERE id = ?";

		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql)) {
			pstmt.setInt(1, gastoId);
			return pstmt.executeUpdate() > 0;
		} catch (SQLException e) {
			throw new RuntimeException("Error eliminando el gasto compartido.", e);
		}
	}

	private void validarGastoNuevo(GastoCompartido gasto) {
		Objects.requireNonNull(gasto, "El gasto compartido no puede ser nulo.");
		if (gasto.getId() != null) {
			throw new IllegalArgumentException("El gasto compartido ya tiene un identificador asignado.");
		}
		if (gasto.getCategoria().getId() == null) {
			throw new IllegalArgumentException("La categoría del gasto debe estar guardada en la base de datos.");
		}
	}

	private int insertarGasto(Connection conexion, int cuentaId, GastoCompartido gasto, int pagadorId)
			throws SQLException {
		String sql = """
				INSERT INTO gastos_compartidos (cuenta_id, categoria_id, pagador_id, cantidad, fecha, descripcion)
				VALUES (?, ?, ?, ?, ?, ?)
				""";

		try (PreparedStatement pstmt = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
			pstmt.setInt(1, cuentaId);
			pstmt.setInt(2, gasto.getCategoria().getId());
			pstmt.setInt(3, pagadorId);
			pstmt.setDouble(4, gasto.getCantidad());
			pstmt.setString(5, gasto.getFecha().toString());
			pstmt.setString(6, gasto.getDescripcion());
			pstmt.executeUpdate();

			try (ResultSet rs = pstmt.getGeneratedKeys()) {
				if (rs.next()) {
					return rs.getInt(1);
				}
				throw new IllegalStateException("No se pudo recuperar el identificador del gasto compartido.");
			}
		}
	}

	private Optional<Integer> buscarPagadorEnCuenta(Connection conexion, int cuentaId, Persona pagador)
			throws SQLException {
		String sql = """
				SELECT p.id
				FROM participaciones pa
				JOIN personas p ON pa.persona_id = p.id
				WHERE pa.cuenta_id = ? AND p.nombre = ? COLLATE NOCASE
				""";

		try (PreparedStatement pstmt = conexion.prepareStatement(sql)) {
			pstmt.setInt(1, cuentaId);
			pstmt.setString(2, pagador.getNombre());
			try (ResultSet rs = pstmt.executeQuery()) {
				if (rs.next()) {
					return Optional.of(rs.getInt("id"));
				}
				return Optional.empty();
			}
		}
	}

	private int obtenerOCrearPersona(Connection conexion, Persona persona) throws SQLException {
		String sqlInsert = "INSERT OR IGNORE INTO personas (nombre) VALUES (?)";
		try (PreparedStatement pstmt = conexion.prepareStatement(sqlInsert)) {
			pstmt.setString(1, persona.getNombre());
			pstmt.executeUpdate();
		}

		String sqlSelect = "SELECT id FROM personas WHERE nombre = ? COLLATE NOCASE";
		try (PreparedStatement pstmt = conexion.prepareStatement(sqlSelect)) {
			pstmt.setString(1, persona.getNombre());
			try (ResultSet rs = pstmt.executeQuery()) {
				if (rs.next()) {
					return rs.getInt("id");
				}
				throw new IllegalStateException("No se pudo recuperar el identificador de la persona: " + persona.getNombre());
			}
		}
	}

	private CuentaCompartida mapearCuenta(Connection conexion, ResultSet rs) throws SQLException {
		int id = rs.getInt("id");
		String nombre = rs.getString("nombre");
		String tipo = rs.getString("tipo");

		Map<Persona, Double> participaciones = cargarParticipaciones(conexion, id);
		CuentaCompartida cuenta;
		if (TIPO_EQUITATIVA.equals(tipo)) {
			cuenta = new CuentaEquitativa(id, nombre, new ArrayList<>(participaciones.keySet()));
		} else if (TIPO_PORCENTUAL.equals(tipo)) {
			cuenta = new CuentaPorcentual(id, nombre, participaciones);
		} else {
			throw new IllegalStateException("Tipo de cuenta desconocido en base de datos: " + tipo);
		}

		cargarGastos(conexion, cuenta);
		return cuenta;
	}

	private Map<Persona, Double> cargarParticipaciones(Connection conexion, int cuentaId) throws SQLException {
		String sql = """
				SELECT p.id, p.nombre, pa.porcentaje
				FROM participaciones pa
				JOIN personas p ON pa.persona_id = p.id
				WHERE pa.cuenta_id = ?
				ORDER BY p.nombre ASC
				""";

		Map<Persona, Double> resultado = new LinkedHashMap<>();
		try (PreparedStatement pstmt = conexion.prepareStatement(sql)) {
			pstmt.setInt(1, cuentaId);
			try (ResultSet rs = pstmt.executeQuery()) {
				while (rs.next()) {
					Persona persona = new Persona(rs.getInt("id"), rs.getString("nombre"));
					resultado.put(persona, rs.getDouble("porcentaje"));
				}
			}
		}
		return resultado;
	}

	private void cargarGastos(Connection conexion, CuentaCompartida cuenta) throws SQLException {
		String sql = """
				SELECT g.id, g.categoria_id, g.cantidad, g.fecha, g.descripcion,
				       p.id AS pagador_id, p.nombre AS pagador_nombre
				FROM gastos_compartidos g
				JOIN personas p ON g.pagador_id = p.id
				WHERE g.cuenta_id = ?
				ORDER BY g.fecha ASC, g.id ASC
				""";

		try (PreparedStatement pstmt = conexion.prepareStatement(sql)) {
			pstmt.setInt(1, cuenta.getId());
			try (ResultSet rs = pstmt.executeQuery()) {
				while (rs.next()) {
					int categoriaId = rs.getInt("categoria_id");
					Categoria categoria = repositorioCategoria.buscarPorId(categoriaId)
							.orElseThrow(() -> new IllegalStateException(
									"Categoría no encontrada en base de datos: " + categoriaId));
					Persona pagador = new Persona(rs.getInt("pagador_id"), rs.getString("pagador_nombre"));
					GastoCompartido gasto = new GastoCompartido(
							rs.getInt("id"),
							rs.getDouble("cantidad"),
							categoria,
							LocalDateTime.parse(rs.getString("fecha")),
							rs.getString("descripcion"),
							pagador
					);
					cuenta.registrarGasto(gasto);
				}
			}
		}
	}

	private String obtenerTipo(CuentaCompartida cuenta) {
		if (cuenta instanceof CuentaEquitativa) {
			return TIPO_EQUITATIVA;
		}
		if (cuenta instanceof CuentaPorcentual) {
			return TIPO_PORCENTUAL;
		}
		throw new IllegalArgumentException("Tipo de cuenta compartida no soportado.");
	}
}
