package umu.tds.gastos.persistencia.sqlite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.persistencia.RepositorioCategoria;

public class RepositorioCategoriaSQLite implements RepositorioCategoria {
	
	private final BaseDatosSQLite baseDatos;
	
	public RepositorioCategoriaSQLite() {
		this.baseDatos = BaseDatosSQLite.getInstance();
		crearTabla();
		inicializarCategoriasPorDefecto();
	}
	
	private void inicializarCategoriasPorDefecto() {
		String sql = "INSERT OR IGNORE INTO categorias (nombre, por_defecto) VALUES (?, 1)";
		try (Connection conexion = baseDatos.abrirConexion()) {
			conexion.setAutoCommit(false);
			try (PreparedStatement pstmt = conexion.prepareStatement(sql)) {
				for (String nombre : Categoria.CATEGORIAS_POR_DEFECTO) {
					pstmt.setString(1, nombre);
					pstmt.executeUpdate();
				}
				conexion.commit();
			} catch (SQLException e) {
				conexion.rollback();
				throw e;
			} finally {
				conexion.setAutoCommit(true);
			}
		} catch (SQLException e) {
			throw new RuntimeException("Error inicializando las categorías por defecto.", e);
		}
	}

	private void crearTabla() {
		String sql = """
				CREATE TABLE IF NOT EXISTS categorias (
					id INTEGER PRIMARY KEY AUTOINCREMENT,
					nombre TEXT NOT NULL UNIQUE COLLATE NOCASE,
					por_defecto INTEGER NOT NULL CHECK (por_defecto IN (0, 1))
				);
				""";
		
		try {
			Connection conexion = baseDatos.abrirConexion();
			Statement stmt = conexion.createStatement();
			stmt.executeUpdate(sql);
			conexion.close();
		} catch (SQLException e) {
			throw new RuntimeException("Error creando la tabla de categorías", e);
		}
		
	}
	@Override
	public Categoria guardar(Categoria categoria) {
		Objects.requireNonNull(categoria, "La categoría no puede ser nula.");
		
		if (categoria.getId() != null) {
			throw new IllegalArgumentException("La categoría ya tiene un identificador asignado.");
		}
		if (buscarPorNombre(categoria.getNombre()).isPresent()) {
			throw new IllegalArgumentException("Ya existe una categoría con el nombre: " + categoria.getNombre());
		}
		
		String sql = "INSERT INTO categorias (nombre, por_defecto) VALUES (?, ?)";
		try (Connection conexion = baseDatos.abrirConexion();
			 PreparedStatement pstmt = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
				pstmt.setString(1, categoria.getNombre());
				pstmt.setInt(2, categoria.isPorDefecto() ? 1 : 0);
				pstmt.executeUpdate();
				try (ResultSet rs = pstmt.getGeneratedKeys()) {
					if (rs.next()) {
						categoria.setId(rs.getInt(1));
						return categoria;
					} 
					throw new IllegalStateException("No se pudo recuperar el identificador generado de la categoría.");
			}
		} catch (SQLException e) {
			throw new RuntimeException("Error guardando la categoría.", e);
		}
	
	}

	@Override
	public Optional<Categoria> buscarPorId(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		
		String sql = "SELECT id, nombre, por_defecto "
				   + "FROM categorias "
				   + "WHERE id = ?";
		
		try (Connection conexion = baseDatos.abrirConexion();
		     PreparedStatement pstmt = conexion.prepareStatement(sql)) {
				pstmt.setInt(1, id);
				try (ResultSet rs = pstmt.executeQuery()) {
					if (rs.next()) {
						return Optional.of(mapearCategoria(rs));
					}
					return Optional.empty();
				}
			} catch (SQLException e) {
				throw new RuntimeException("Error buscando categoría por id.", e);
			}
		
	}

	@Override
	public Optional<Categoria> buscarPorNombre(String nombre) {
		if (nombre == null || nombre.isBlank()) {
			throw new IllegalArgumentException("El nombre de la categoría no puede estar vacío.");
		}
		
		String sql = "SELECT id, nombre, por_defecto "
				   + "FROM categorias "
				   + "WHERE nombre = ? COLLATE NOCASE";
		
		try (Connection conexion = baseDatos.abrirConexion();
		     PreparedStatement pstmt = conexion.prepareStatement(sql)) {
				pstmt.setString(1, nombre.trim());
				try (ResultSet rs = pstmt.executeQuery()) {
					if (rs.next()) {
						return Optional.of(mapearCategoria(rs));
					}
					return Optional.empty();
				}
			} catch (SQLException e) {
				throw new RuntimeException("Error buscando categoría por nombre.", e);
			}
	}

	@Override
	public List<Categoria> listarTodos() {
		String sql = "SELECT id, nombre, por_defecto "
				   + "FROM categorias "
				   + "ORDER BY por_defecto DESC, nombre ASC";
		
		List<Categoria> resultado = new ArrayList<>();
		try (Connection conexion = baseDatos.abrirConexion();
			 Statement stmt = conexion.createStatement();
			 ResultSet rs = stmt.executeQuery(sql)) {
				while (rs.next()) {
					resultado.add(mapearCategoria(rs));
				}
				return resultado;
		} catch (SQLException e) {
			throw new RuntimeException("Error listando las categorías.", e);
		}
	}
	

	private Categoria mapearCategoria(ResultSet rs) throws SQLException {
		return new Categoria(
				rs.getInt("id"),
				rs.getString("nombre"),
				rs.getInt("por_defecto") == 1
		);
	}

}
