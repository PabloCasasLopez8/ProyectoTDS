package umu.tds.gastos.persistencia.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import umu.tds.gastos.model.alerta.Notificacion;
import umu.tds.gastos.persistencia.RepositorioNotificacion;

public class RepositorioNotificacionSQLite implements RepositorioNotificacion {

	private final BaseDatosSQLite baseDatos;

	public RepositorioNotificacionSQLite() {
		this.baseDatos = BaseDatosSQLite.getInstance();
		crearTabla();
	}

	private void crearTabla() {
		String sql = """
				CREATE TABLE IF NOT EXISTS notificaciones (
					id INTEGER PRIMARY KEY AUTOINCREMENT,
					alerta_id INTEGER,
					fecha TEXT NOT NULL,
					mensaje TEXT NOT NULL,
					leida INTEGER NOT NULL CHECK (leida IN (0, 1)),
					inicio_periodo TEXT NOT NULL,
					fin_periodo TEXT NOT NULL,
					FOREIGN KEY (alerta_id) REFERENCES alertas(id) ON DELETE SET NULL
				);
				""";

		try (Connection conexion = baseDatos.abrirConexion();
			 Statement stmt = conexion.createStatement()) {
			stmt.execute(sql);
		} catch (SQLException e) {
			throw new RuntimeException("Error creando la tabla de notificaciones.", e);
		}
	}

	@Override
	public Notificacion guardar(Notificacion notificacion) {
		Objects.requireNonNull(notificacion, "La notificación no puede ser nula.");
		if (notificacion.getId() != null) {
			throw new IllegalArgumentException("La notificación ya tiene un identificador asignado.");
		}

		String sql = "INSERT INTO notificaciones (alerta_id, fecha, mensaje, leida, inicio_periodo, fin_periodo) "
				   + "VALUES (?, ?, ?, ?, ?, ?)";

		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

			if (notificacion.getAlertaId() != null) {
				pstmt.setInt(1, notificacion.getAlertaId());
			} else {
				pstmt.setNull(1, Types.INTEGER);
			}
			pstmt.setString(2, notificacion.getFecha().toString());
			pstmt.setString(3, notificacion.getMensaje());
			pstmt.setInt(4, notificacion.isLeida() ? 1 : 0);
			pstmt.setString(5, notificacion.getInicioPeriodo().toString());
			pstmt.setString(6, notificacion.getFinPeriodo().toString());
			pstmt.executeUpdate();

			try (ResultSet rs = pstmt.getGeneratedKeys()) {
				if (rs.next()) {
					notificacion.setId(rs.getInt(1));
					return notificacion;
				}
				throw new IllegalStateException("No se pudo recuperar el identificador generado de la notificación.");
			}

		} catch (SQLException e) {
			throw new RuntimeException("Error guardando la notificación.", e);
		}
	}

	@Override
	public Optional<Notificacion> buscarPorId(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}

		String sql = """
				SELECT id, alerta_id, fecha, mensaje, leida, inicio_periodo, fin_periodo
				FROM notificaciones
				WHERE id = ?
				""";

		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql)) {
			pstmt.setInt(1, id);
			try (ResultSet rs = pstmt.executeQuery()) {
				if (rs.next()) {
					return Optional.of(mapearNotificacion(rs));
				}
				return Optional.empty();
			}
		} catch (SQLException e) {
			throw new RuntimeException("Error buscando notificación por id.", e);
		}
	}

	@Override
	public List<Notificacion> listarTodas() {
		String sql = """
				SELECT id, alerta_id, fecha, mensaje, leida, inicio_periodo, fin_periodo
				FROM notificaciones
				ORDER BY fecha DESC, id DESC
				""";

		List<Notificacion> resultado = new ArrayList<>();
		try (Connection conexion = baseDatos.abrirConexion();
			 Statement stmt = conexion.createStatement();
			 ResultSet rs = stmt.executeQuery(sql)) {
			while (rs.next()) {
				resultado.add(mapearNotificacion(rs));
			}
			return resultado;
		} catch (SQLException e) {
			throw new RuntimeException("Error listando las notificaciones.", e);
		}
	}

	@Override
	public List<Notificacion> listarNoLeidas() {
		String sql = """
				SELECT id, alerta_id, fecha, mensaje, leida, inicio_periodo, fin_periodo
				FROM notificaciones
				WHERE leida = 0
				ORDER BY fecha DESC, id DESC
				""";

		List<Notificacion> resultado = new ArrayList<>();
		try (Connection conexion = baseDatos.abrirConexion();
			 Statement stmt = conexion.createStatement();
			 ResultSet rs = stmt.executeQuery(sql)) {
			while (rs.next()) {
				resultado.add(mapearNotificacion(rs));
			}
			return resultado;
		} catch (SQLException e) {
			throw new RuntimeException("Error listando las notificaciones no leídas.", e);
		}
	}

	@Override
	public boolean marcarComoLeida(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}

		String sql = "UPDATE notificaciones SET leida = 1 WHERE id = ?";

		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql)) {
			pstmt.setInt(1, id);
			return pstmt.executeUpdate() > 0;
		} catch (SQLException e) {
			throw new RuntimeException("Error marcando la notificación como leída.", e);
		}
	}

	@Override
	public boolean existeParaAlertaEnPeriodo(int alertaId, LocalDate inicioPeriodo, LocalDate finPeriodo) {
		if (alertaId <= 0) {
			throw new IllegalArgumentException("El identificador de la alerta debe ser positivo.");
		}
		Objects.requireNonNull(inicioPeriodo, "La fecha de inicio del periodo no puede ser nula.");
		Objects.requireNonNull(finPeriodo, "La fecha de fin del periodo no puede ser nula.");
		if (inicioPeriodo.isAfter(finPeriodo)) {
			throw new IllegalArgumentException("El inicio del periodo no puede ser posterior al fin.");
		}

		String sql = """
				SELECT 1
				FROM notificaciones
				WHERE alerta_id = ? AND inicio_periodo = ? AND fin_periodo = ?
				LIMIT 1
				""";

		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql)) {
			pstmt.setInt(1, alertaId);
			pstmt.setString(2, inicioPeriodo.toString());
			pstmt.setString(3, finPeriodo.toString());
			try (ResultSet rs = pstmt.executeQuery()) {
				return rs.next();
			}
		} catch (SQLException e) {
			throw new RuntimeException("Error comprobando si existe notificación en el periodo.", e);
		}
	}

	@Override
	public boolean eliminar(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}

		String sql = "DELETE FROM notificaciones WHERE id = ?";

		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql)) {
			pstmt.setInt(1, id);
			return pstmt.executeUpdate() > 0;
		} catch (SQLException e) {
			throw new RuntimeException("Error eliminando la notificación.", e);
		}
	}

	private Notificacion mapearNotificacion(ResultSet rs) throws SQLException {
		int alertaIdValor = rs.getInt("alerta_id");
		Integer alertaId = rs.wasNull() ? null : alertaIdValor;

		return new Notificacion(
				rs.getInt("id"),
				alertaId,
				LocalDateTime.parse(rs.getString("fecha")),
				rs.getString("mensaje"),
				rs.getInt("leida") == 1,
				LocalDate.parse(rs.getString("inicio_periodo")),
				LocalDate.parse(rs.getString("fin_periodo"))
		);
	}

}