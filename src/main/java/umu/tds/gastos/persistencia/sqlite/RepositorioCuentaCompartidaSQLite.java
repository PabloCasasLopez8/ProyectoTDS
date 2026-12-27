package umu.tds.gastos.persistencia.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import umu.tds.gastos.model.CuentaCompartida;
import umu.tds.gastos.model.CuentaEquitativa;
import umu.tds.gastos.model.CuentaPorcentual;
import umu.tds.gastos.model.Participacion;
import umu.tds.gastos.model.Persona;
import umu.tds.gastos.persistencia.RepositorioCuentaCompartida;

public class RepositorioCuentaCompartidaSQLite implements RepositorioCuentaCompartida {

	private static final String TIPO_EQUITATIVA = "EQUITATIVA";
	private static final String TIPO_PORCENTUAL = "PORCENTUAL";

	private final BaseDatosSQLite baseDatos;

	public RepositorioCuentaCompartidaSQLite() {
		this.baseDatos = BaseDatosSQLite.getInstance();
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

		try (Connection conexion = baseDatos.abrirConexion();
			 Statement stmt = conexion.createStatement()) {
			stmt.executeUpdate(sqlCuentas);
			stmt.executeUpdate(sqlPersonas);
			stmt.executeUpdate(sqlParticipaciones);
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

				conexion.commit();

				cuenta.setId(cuentaId);
				idsPersonas.forEach(Persona::setId);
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

		String sqlParticipaciones = "DELETE FROM participaciones WHERE cuenta_id = ?";
		String sqlCuenta = "DELETE FROM cuentas_compartidas WHERE id = ?";

		try (Connection conexion = baseDatos.abrirConexion()) {
			conexion.setAutoCommit(false);
			try {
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
		if (TIPO_EQUITATIVA.equals(tipo)) {
			return new CuentaEquitativa(id, nombre, new ArrayList<>(participaciones.keySet()));
		}
		if (TIPO_PORCENTUAL.equals(tipo)) {
			return new CuentaPorcentual(id, nombre, participaciones);
		}
		throw new IllegalStateException("Tipo de cuenta desconocido en base de datos: " + tipo);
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
