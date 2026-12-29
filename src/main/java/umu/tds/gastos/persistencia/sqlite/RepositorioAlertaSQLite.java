package umu.tds.gastos.persistencia.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.alerta.Alerta;
import umu.tds.gastos.model.alerta.EstrategiaAlerta;
import umu.tds.gastos.model.alerta.EstrategiaAlertaMensual;
import umu.tds.gastos.model.alerta.EstrategiaAlertaSemanal;
import umu.tds.gastos.model.alerta.TipoAlerta;
import umu.tds.gastos.persistencia.RepositorioAlerta;

public class RepositorioAlertaSQLite implements RepositorioAlerta {

	private final BaseDatosSQLite baseDatos;

	public RepositorioAlertaSQLite() {
		this.baseDatos = BaseDatosSQLite.getInstance();
		crearTabla();
	}

	private void crearTabla() {
		String sql = """
				CREATE TABLE IF NOT EXISTS alertas (
					id INTEGER PRIMARY KEY AUTOINCREMENT,
					limite REAL NOT NULL CHECK (limite > 0),
					categoria_id INTEGER,
					tipo TEXT NOT NULL CHECK (tipo IN ('SEMANAL', 'MENSUAL')),
					activa INTEGER NOT NULL CHECK (activa IN (0, 1)),
					FOREIGN KEY (categoria_id) REFERENCES categorias(id)
				);
				""";

		try (Connection conexion = baseDatos.abrirConexion();
			 Statement stmt = conexion.createStatement()) {
			stmt.execute(sql);
		} catch (SQLException e) {
			throw new RuntimeException("Error creando la tabla de alertas.", e);
		}
	}

	@Override
	public Alerta guardar(Alerta alerta) {
		Objects.requireNonNull(alerta, "La alerta no puede ser nula.");
		if (alerta.getId() != null) {
			throw new IllegalArgumentException("La alerta ya tiene un identificador asignado; use actualizar.");
		}
		if (alerta.getCategoria().isPresent() && alerta.getCategoria().get().getId() == null) {
			throw new IllegalStateException("La categoría de la alerta debe estar guardada antes de guardar la alerta.");
		}

		String sql = "INSERT INTO alertas (limite, categoria_id, tipo, activa) VALUES (?, ?, ?, ?)";

		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

			pstmt.setDouble(1, alerta.getLimite());
			if (alerta.getCategoria().isPresent()) {
				pstmt.setInt(2, alerta.getCategoria().get().getId());
			} else {
				pstmt.setNull(2, Types.INTEGER);
			}
			pstmt.setString(3, alerta.getTipo().name());
			pstmt.setInt(4, alerta.isActiva() ? 1 : 0);
			pstmt.executeUpdate();

			try (ResultSet rs = pstmt.getGeneratedKeys()) {
				if (rs.next()) {
					alerta.setId(rs.getInt(1));
					return alerta;
				}
				throw new IllegalStateException("No se pudo recuperar el identificador generado de la alerta.");
			}

		} catch (SQLException e) {
			throw new RuntimeException("Error guardando la alerta.", e);
		}
	}

	@Override
	public Optional<Alerta> buscarPorId(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}

		String sql = """
				SELECT a.id, a.limite, a.tipo, a.activa,
					   c.id AS cat_id, c.nombre AS cat_nombre, c.por_defecto AS cat_por_defecto
				FROM alertas a
				LEFT JOIN categorias c ON a.categoria_id = c.id
				WHERE a.id = ?
				""";

		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql)) {
			pstmt.setInt(1, id);
			try (ResultSet rs = pstmt.executeQuery()) {
				if (rs.next()) {
					return Optional.of(mapearAlerta(rs));
				}
				return Optional.empty();
			}
		} catch (SQLException e) {
			throw new RuntimeException("Error buscando alerta por id.", e);
		}
	}

	@Override
	public List<Alerta> listarTodas() {
		String sql = """
				SELECT a.id, a.limite, a.tipo, a.activa,
					   c.id AS cat_id, c.nombre AS cat_nombre, c.por_defecto AS cat_por_defecto
				FROM alertas a
				LEFT JOIN categorias c ON a.categoria_id = c.id
				ORDER BY a.id ASC
				""";

		List<Alerta> resultado = new ArrayList<>();
		try (Connection conexion = baseDatos.abrirConexion();
			 Statement stmt = conexion.createStatement();
			 ResultSet rs = stmt.executeQuery(sql)) {
			while (rs.next()) {
				resultado.add(mapearAlerta(rs));
			}
			return resultado;
		} catch (SQLException e) {
			throw new RuntimeException("Error listando las alertas.", e);
		}
	}

	@Override
	public List<Alerta> listarActivas() {
		String sql = """
				SELECT a.id, a.limite, a.tipo, a.activa,
					   c.id AS cat_id, c.nombre AS cat_nombre, c.por_defecto AS cat_por_defecto
				FROM alertas a
				LEFT JOIN categorias c ON a.categoria_id = c.id
				WHERE a.activa = 1
				ORDER BY a.id ASC
				""";

		List<Alerta> resultado = new ArrayList<>();
		try (Connection conexion = baseDatos.abrirConexion();
			 Statement stmt = conexion.createStatement();
			 ResultSet rs = stmt.executeQuery(sql)) {
			while (rs.next()) {
				resultado.add(mapearAlerta(rs));
			}
			return resultado;
		} catch (SQLException e) {
			throw new RuntimeException("Error listando las alertas activas.", e);
		}
	}

	@Override
	public boolean actualizar(Alerta alerta) {
		Objects.requireNonNull(alerta, "La alerta no puede ser nula.");
		if (alerta.getId() == null) {
			throw new IllegalArgumentException("No se puede actualizar una alerta sin identificador.");
		}
		if (alerta.getCategoria().isPresent() && alerta.getCategoria().get().getId() == null) {
			throw new IllegalStateException("La categoría de la alerta debe estar guardada.");
		}

		String sql = "UPDATE alertas "
				   + "SET limite = ?, categoria_id = ?, tipo = ?, activa = ? "
				   + "WHERE id = ?";

		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql)) {

			pstmt.setDouble(1, alerta.getLimite());
			if (alerta.getCategoria().isPresent()) {
				pstmt.setInt(2, alerta.getCategoria().get().getId());
			} else {
				pstmt.setNull(2, Types.INTEGER);
			}
			pstmt.setString(3, alerta.getTipo().name());
			pstmt.setInt(4, alerta.isActiva() ? 1 : 0);
			pstmt.setInt(5, alerta.getId());
			return pstmt.executeUpdate() > 0;

		} catch (SQLException e) {
			throw new RuntimeException("Error actualizando la alerta.", e);
		}
	}

	@Override
	public boolean eliminar(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}

		String sql = "DELETE FROM alertas WHERE id = ?";

		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql)) {
			pstmt.setInt(1, id);
			return pstmt.executeUpdate() > 0;
		} catch (SQLException e) {
			throw new RuntimeException("Error eliminando la alerta.", e);
		}
	}

	private Alerta mapearAlerta(ResultSet rs) throws SQLException {
		int catId = rs.getInt("cat_id");
		Categoria categoria = rs.wasNull()
				? null
				: new Categoria(
						catId,
						rs.getString("cat_nombre"),
						rs.getInt("cat_por_defecto") == 1
				);

		TipoAlerta tipo = TipoAlerta.valueOf(rs.getString("tipo"));
		EstrategiaAlerta estrategia = crearEstrategia(tipo);

		return new Alerta(
				rs.getInt("id"),
				rs.getDouble("limite"),
				categoria,
				estrategia,
				rs.getInt("activa") == 1
		);
	}

	private EstrategiaAlerta crearEstrategia(TipoAlerta tipo) {
		return switch (tipo) {
			case SEMANAL -> new EstrategiaAlertaSemanal();
			case MENSUAL -> new EstrategiaAlertaMensual();
		};
	}

}