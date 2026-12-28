package umu.tds.gastos.controlador;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.Gasto;
import umu.tds.gastos.model.filtro.FiltroGasto;
import umu.tds.gastos.persistencia.FactoriaRepositorios;
import umu.tds.gastos.persistencia.RepositorioCategoria;
import umu.tds.gastos.persistencia.RepositorioGasto;
import umu.tds.gastos.persistencia.sqlite.FactoriaRepositoriosSQLite;

public class ControladorGastos {
	private static ControladorGastos instancia;
	
	private final RepositorioCategoria repositorioCategoria;
	private final RepositorioGasto repositorioGasto;
	private final List<ObservadorGastos> observadores;
	
	private ControladorGastos(FactoriaRepositorios factoria) {
		Objects.requireNonNull(factoria, "La factoría de repositorios no puede ser nula.");
		this.repositorioCategoria = factoria.crearRepositorioCategoria();
		this.repositorioGasto = factoria.crearRepositorioGasto();
		this.observadores = new ArrayList<>();
		inicializarCategoriasPorDefecto();
	}
	
	public static ControladorGastos getInstance() {
		if (instancia == null) {
			instancia = new ControladorGastos(FactoriaRepositoriosSQLite.getInstance());
		}
		return instancia;
	}
	
	public static void inicializar(FactoriaRepositorios factoria) {
		Objects.requireNonNull(factoria, "La factoría de repositorios no puede ser nula.");
		if (instancia != null) {
			throw new IllegalStateException("ControladorGastos ya ha sido inicializado.");
		}
		
		instancia = new ControladorGastos(factoria);
	}
	
	private void inicializarCategoriasPorDefecto() {
		Categoria.CATEGORIAS_POR_DEFECTO
								.stream()
								.filter(nombre -> repositorioCategoria.buscarPorNombre(nombre).isEmpty())
								.map(nombre -> new Categoria(nombre, true))
								.forEach(repositorioCategoria::guardar);
	}
	
	// -----------OBSERVER-------------
	public void agregarObservador(ObservadorGastos observador) {
		Objects.requireNonNull(observador, "El observador no puede ser nulo.");
		if (!observadores.contains(observador)) {
			observadores.add(observador);
		}
	}
	
	public boolean eliminarObservador(ObservadorGastos observador) {
		Objects.requireNonNull(observador, "El observador no puede ser nulo.");
		return observadores.remove(observador);
	}
	
	// -----------CATEGORÍAS-----------
	public Categoria crearCategoria(String nombre) {
		if (nombre == null || nombre.isBlank()) {
			throw new IllegalArgumentException("El nombre de la categoría no puede estar vacío.");
		}
		if (repositorioCategoria.buscarPorNombre(nombre).isPresent()) {
			throw new IllegalArgumentException("Ya existe una categoría con el nombre: " + nombre.trim());
		}
		
		Categoria nueva = new Categoria(nombre, false);
		return repositorioCategoria.guardar(nueva);
	}
	
	public Categoria obtenerOCrearCategoria(String nombre) {
		if (nombre == null || nombre.isBlank()) {
			throw new IllegalArgumentException("El nombre de la categoría no puede estar vacío.");
		}
		
		return repositorioCategoria.buscarPorNombre(nombre)
				.orElseGet(() -> crearCategoria(nombre));
	}
	
	public Optional<Categoria> buscarCategoriaPorNombre(String nombre) {
		if (nombre == null || nombre.isBlank()) {
			throw new IllegalArgumentException("El nombre de la categoría no puede estar vacío.");
		}
		
		return repositorioCategoria.buscarPorNombre(nombre);
	}
	
	public List<Categoria> listarCategorias() {
		return Collections.unmodifiableList(repositorioCategoria.listarTodos());
	}
	
	//-----------GASTOS------------
	public Gasto registrarGasto(double cantidad, Categoria categoria, LocalDateTime fecha, String descripcion) {
		Objects.requireNonNull(categoria, "La categoría del gasto es obligatoria.");
		
		Categoria categoriaPersistida = repositorioCategoria.buscarPorNombre(categoria.getNombre())
				.orElseThrow(() -> new IllegalArgumentException("La categoría no existe: " + categoria.getNombre()));
		
		Gasto nuevo = new Gasto(cantidad, categoriaPersistida, fecha, descripcion);
		Gasto guardado = repositorioGasto.guardar(nuevo);
		List.copyOf(observadores).forEach(o -> o.onGastoRegistrado(guardado));
		
		return guardado;
	}
	
	public Gasto editarGasto(int id, double cantidad, Categoria categoria, LocalDateTime fecha, String descripcion) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		Objects.requireNonNull(categoria, "La categoría del gasto es obligatoria.");
		
		Gasto existente = repositorioGasto.buscarPorId(id)
				.orElseThrow(() -> new IllegalArgumentException("No existe ningún gasto con id: " + id));
		Categoria categoriaPersistida = repositorioCategoria.buscarPorNombre(categoria.getNombre())
				.orElseThrow(() -> new IllegalArgumentException("La categoría no existe: " + categoria.getNombre()));
		
		Gasto actualizado = new Gasto(existente.getId(), cantidad, categoriaPersistida, fecha, descripcion);
		if (!repositorioGasto.actualizar(actualizado)) {
			throw new IllegalStateException("No se pudo actualizar el gasto con id: " + id);
		}
		List.copyOf(observadores).forEach(o -> o.onGastoEditado(actualizado));
		
		return actualizado;
	}
	
	public boolean eliminarGasto(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		
		Optional<Gasto> existente = repositorioGasto.buscarPorId(id);
		if (existente.isEmpty()) {
			return false;
		}
		
		boolean eliminado = repositorioGasto.eliminar(id);
		if (eliminado) {
			Gasto borrado = existente.get();
			List.copyOf(observadores).forEach(o -> o.onGastoEliminado(borrado));
		}
		
		return eliminado;
	}
	
	public Optional<Gasto> buscarGastoPorId(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		
		return repositorioGasto.buscarPorId(id);
	}
	
	public List<Gasto> listarGastos() {
		return Collections.unmodifiableList(repositorioGasto.listarTodos());
	}
	
	//--------------FILTROS Y CÁLCULOS----------------
	public List<Gasto> filtrarGastos(FiltroGasto filtro) {
		Objects.requireNonNull(filtro, "El filtro no puede ser nulo.");
		return filtro.aplicar(repositorioGasto.listarTodos());
	}
	
	public double calcularTotal(List<Gasto> gastos) {
		Objects.requireNonNull(gastos, "La lista de gastos no puede ser nula.");
		return gastos.stream()
					 .mapToDouble(Gasto::getCantidad)
					 .sum();
	}
	
}
