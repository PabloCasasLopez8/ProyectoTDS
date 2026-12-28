package umu.tds.gastos.persistencia.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.Gasto;
import umu.tds.gastos.persistencia.RepositorioGasto;

public class RepositorioGastoSQLite implements RepositorioGasto{
	
	private final BaseDatosSQLite baseDatos;
	
	public RepositorioGastoSQLite() {
		this.baseDatos = BaseDatosSQLite.getInstance();
		crearTabla();
	}
	
	private void crearTabla() {
		String sql = """
				CREATE TABLE IF NOT EXISTS gastos (
					id INTEGER PRIMARY KEY AUTOINCREMENT,
					cantidad REAL NOT NULL CHECK (cantidad > 0),
					categoria_id INTEGER NOT NULL,
					fecha TEXT NOT NULL,
					descripcion TEXT NOT NULL,
					FOREIGN KEY (categoria_id) REFERENCES categorias(id)
				);
				""";
		
		try (Connection conexion = baseDatos.abrirConexion();
			 Statement stmt = conexion.createStatement()) {
				stmt.execute(sql);
			} catch (SQLException e) {
				throw new RuntimeException("Error creando la tabla de gastos.", e);
			}
	}

	@Override
	public Gasto guardar(Gasto gasto) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
		if (gasto.getId() != null) {
			throw new IllegalArgumentException("El gasto ya tiene un identificador asignado; use actualizar.");
		}
		if (gasto.getCategoria().getId() == null) {
			throw new IllegalStateException("La categoría del gasto debe estar guardada antes de guardar el gasto.");
		}
		
		String sql = "INSERT INTO gastos (cantidad, categoria_id, fecha, descripcion) VALUES (?, ?, ?, ?)";
	
		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
			
			pstmt.setDouble(1, gasto.getCantidad());
			pstmt.setInt(2, gasto.getCategoria().getId());
			pstmt.setString(3, gasto.getFecha().toString());
			pstmt.setString(4, gasto.getDescripcion());
			pstmt.executeUpdate();
			
			try (ResultSet rs = pstmt.getGeneratedKeys()) {
				if (rs.next()) {
					gasto.setId(rs.getInt(1));
					return gasto;
				}
				throw new IllegalStateException("No se pudo recuperar el identificador generado del gasto.");
			}	

		} catch (SQLException e) {
			throw new RuntimeException("Error guardando el gasto.", e);
		}
	}

	@Override
	public Optional<Gasto> buscarPorId(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		
		String sql = """
				SELECT g.id, g.cantidad, g.fecha, g.descripcion,
					   c.id AS cat_id, c.nombre AS cat_nombre, c.por_defecto AS cat_por_defecto
				FROM gastos g
				INNER JOIN categorias c ON g.categoria_id = c.id
				WHERE g.id = ?
				""";
		
		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql)) {
				pstmt.setInt(1, id);
				try (ResultSet rs = pstmt.executeQuery()) {
					if (rs.next()) {
						return Optional.of(mapearGasto(rs));
					}
					return Optional.empty();
				}
			} catch (SQLException e) {
				throw new RuntimeException("Error buscando gasto por id.", e);
			}
	}

	private Gasto mapearGasto(ResultSet rs) throws SQLException {
		Categoria categoria = new Categoria(
				rs.getInt("cat_id"),
				rs.getString("cat_nombre"),
				rs.getInt("cat_por_defecto") == 1
		);
		
		return new Gasto(
				rs.getInt("id"),
				rs.getDouble("cantidad"),
				categoria,
				LocalDateTime.parse(rs.getString("fecha")),
				rs.getString("descripcion")
		);
				
	}

	@Override
	public List<Gasto> listarTodos() {
		String sql = """
				SELECT g.id, g.cantidad, g.fecha, g.descripcion,
					   c.id AS cat_id, c.nombre AS cat_nombre, c.por_defecto AS cat_por_defecto
				FROM gastos g
				INNER JOIN categorias c ON g.categoria_id = c.id
				ORDER BY g.fecha DESC, g.id DESC
				""";
		
		List<Gasto> resultado = new ArrayList<>();
		try (Connection conexion = baseDatos.abrirConexion();
			 Statement stmt = conexion.createStatement();
			 ResultSet rs = stmt.executeQuery(sql)) {
				while (rs.next()) {
					resultado.add(mapearGasto(rs));
				}
				return resultado;
		} catch (SQLException e) {
			throw new RuntimeException("Error listando los gastos.", e);
		}
	}

	@Override
	public boolean actualizar(Gasto gasto) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
		if (gasto.getId() == null) {
			throw new IllegalArgumentException("No se puede actualizar un gasto sin identificador.");
		}
		if (gasto.getCategoria().getId() == null) {
			throw new IllegalStateException("La categoría del gasto debe estar guardada.");
		}
		
		String sql = "UPDATE gastos "
				   + "SET cantidad = ?, categoria_id = ?, fecha = ?, descripcion = ? "
				   + "WHERE id = ?";
		
		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql)) {
				 
				 pstmt.setDouble(1, gasto.getCantidad());
				 pstmt.setInt(2, gasto.getCategoria().getId());
				 pstmt.setString(3, gasto.getFecha().toString());
				 pstmt.setString(4, gasto.getDescripcion());
				 pstmt.setInt(5, gasto.getId());
				 return pstmt.executeUpdate() > 0;
			
			} catch (SQLException e) {
				throw new RuntimeException("Error actualizando el gasto.", e);
			}
		
	}

	@Override
	public boolean eliminar(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		
		String sql = "DELETE FROM gastos WHERE id = ?";
		
		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql)) {
				pstmt.setInt(1, id);
				return pstmt.executeUpdate() > 0;
			} catch (SQLException e) {
				throw new RuntimeException("Error eliminando el gasto.", e);
			}
	}

}
