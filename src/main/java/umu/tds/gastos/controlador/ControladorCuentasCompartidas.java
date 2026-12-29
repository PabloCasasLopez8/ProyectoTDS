package umu.tds.gastos.controlador;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.CuentaCompartida;
import umu.tds.gastos.model.CuentaEquitativa;
import umu.tds.gastos.model.CuentaPorcentual;
import umu.tds.gastos.model.EstadisticasGastos;
import umu.tds.gastos.model.GastoCompartido;
import umu.tds.gastos.model.Persona;
import umu.tds.gastos.model.filtro.FiltroGasto;
import umu.tds.gastos.persistencia.FactoriaRepositorios;
import umu.tds.gastos.persistencia.RepositorioCategoria;
import umu.tds.gastos.persistencia.RepositorioCuentaCompartida;
import umu.tds.gastos.persistencia.sqlite.FactoriaRepositoriosSQLite;

public class ControladorCuentasCompartidas {

	private static ControladorCuentasCompartidas instancia;

	private final RepositorioCategoria repositorioCategoria;
	private final RepositorioCuentaCompartida repositorioCuenta;
	private final List<ObservadorCuentas> observadores;

	private ControladorCuentasCompartidas(FactoriaRepositorios factoria) {
		Objects.requireNonNull(factoria, "La factoría de repositorios no puede ser nula.");
		this.repositorioCategoria = factoria.crearRepositorioCategoria();
		this.repositorioCuenta = factoria.crearRepositorioCuentaCompartida();
		this.observadores = new ArrayList<>();
	}

	public static ControladorCuentasCompartidas getInstance() {
		if (instancia == null) {
			instancia = new ControladorCuentasCompartidas(FactoriaRepositoriosSQLite.getInstance());
		}
		return instancia;
	}

	public static void inicializar(FactoriaRepositorios factoria) {
		Objects.requireNonNull(factoria, "La factoría de repositorios no puede ser nula.");
		if (instancia != null) {
			throw new IllegalStateException("ControladorCuentasCompartidas ya ha sido inicializado.");
		}
		instancia = new ControladorCuentasCompartidas(factoria);
	}

	public void agregarObservador(ObservadorCuentas observador) {
		Objects.requireNonNull(observador, "El observador no puede ser nulo.");
		if (!observadores.contains(observador)) {
			observadores.add(observador);
		}
	}

	public boolean eliminarObservador(ObservadorCuentas observador) {
		Objects.requireNonNull(observador, "El observador no puede ser nulo.");
		return observadores.remove(observador);
	}

	public CuentaCompartida crearCuentaEquitativa(String nombre, List<String> nombresPersonas) {
		Objects.requireNonNull(nombresPersonas, "La lista de personas no puede ser nula.");
		List<Persona> personas = nombresPersonas.stream()
				.map(Persona::new)
				.toList();

		CuentaCompartida nueva = new CuentaEquitativa(nombre, personas);
		return guardarCuentaNueva(nueva);
	}

	public CuentaCompartida crearCuentaPorcentual(String nombre, Map<String, Double> porcentajesPorPersona) {
		Objects.requireNonNull(porcentajesPorPersona, "El mapa de porcentajes no puede ser nulo.");
		Map<Persona, Double> porcentajes = new LinkedHashMap<>();
		for (Map.Entry<String, Double> entry : porcentajesPorPersona.entrySet()) {
			Persona persona = new Persona(entry.getKey());
			Double porcentaje = Objects.requireNonNull(entry.getValue(), "El porcentaje no puede ser nulo.");
			if (porcentajes.put(persona, porcentaje) != null) {
				throw new IllegalArgumentException("No puede haber personas repetidas en la cuenta.");
			}
		}

		CuentaCompartida nueva = new CuentaPorcentual(nombre, porcentajes);
		return guardarCuentaNueva(nueva);
	}

	private CuentaCompartida guardarCuentaNueva(CuentaCompartida nueva) {
		if (repositorioCuenta.buscarPorNombre(nueva.getNombre()).isPresent()) {
			throw new IllegalArgumentException("Ya existe una cuenta compartida con el nombre: " + nueva.getNombre());
		}

		CuentaCompartida guardada = repositorioCuenta.guardar(nueva);
		List.copyOf(observadores).forEach(o -> o.onCuentaCreada(guardada));
		return guardada;
	}

	public Optional<CuentaCompartida> buscarCuentaPorId(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		return repositorioCuenta.buscarPorId(id);
	}

	public Optional<CuentaCompartida> buscarCuentaPorNombre(String nombre) {
		if (nombre == null || nombre.isBlank()) {
			throw new IllegalArgumentException("El nombre de la cuenta compartida no puede estar vacío.");
		}
		return repositorioCuenta.buscarPorNombre(nombre);
	}

	public List<CuentaCompartida> listarCuentas() {
		return Collections.unmodifiableList(repositorioCuenta.listarTodos());
	}

	public boolean eliminarCuenta(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}

		Optional<CuentaCompartida> existente = repositorioCuenta.buscarPorId(id);
		if (existente.isEmpty()) {
			return false;
		}

		boolean eliminada = repositorioCuenta.eliminar(id);
		if (eliminada) {
			CuentaCompartida borrada = existente.get();
			List.copyOf(observadores).forEach(o -> o.onCuentaEliminada(borrada));
		}
		return eliminada;
	}

	public GastoCompartido registrarGastoCompartido(int cuentaId, double cantidad, Categoria categoria,
			LocalDateTime fecha, String descripcion, Persona pagador) {
		Objects.requireNonNull(categoria, "La categoría del gasto es obligatoria.");
		Objects.requireNonNull(pagador, "El pagador es obligatorio.");

		CuentaCompartida cuenta = obtenerCuentaExistente(cuentaId);
		Categoria categoriaExistente = obtenerCategoriaExistente(categoria);

		GastoCompartido nuevo = cuenta.registrarGasto(cantidad, categoriaExistente, fecha, descripcion, pagador);
		GastoCompartido guardado = repositorioCuenta.guardarGasto(cuentaId, nuevo);
		List.copyOf(observadores).forEach(o -> o.onCuentaActualizada(cuenta));
		return guardado;
	}

	public GastoCompartido editarGastoCompartido(int cuentaId, int gastoId, double cantidad, Categoria categoria,
			LocalDateTime fecha, String descripcion, Persona pagador) {
		if (gastoId <= 0) {
			throw new IllegalArgumentException("El identificador del gasto debe ser positivo.");
		}
		Objects.requireNonNull(categoria, "La categoría del gasto es obligatoria.");
		Objects.requireNonNull(pagador, "El pagador es obligatorio.");

		CuentaCompartida cuenta = obtenerCuentaExistente(cuentaId);
		GastoCompartido existente = cuenta.buscarGastoPorId(gastoId)
				.orElseThrow(() -> new IllegalArgumentException("No existe ningún gasto compartido con id: " + gastoId));
		Categoria categoriaExistente = obtenerCategoriaExistente(categoria);

		cuenta.modificarGasto(existente, cantidad, categoriaExistente, fecha, descripcion, pagador);
		if (!repositorioCuenta.actualizarGasto(existente)) {
			throw new IllegalStateException("No se pudo actualizar el gasto compartido con id: " + gastoId);
		}

		List.copyOf(observadores).forEach(o -> o.onCuentaActualizada(cuenta));
		return existente;
	}

	public boolean eliminarGastoCompartido(int cuentaId, int gastoId) {
		if (gastoId <= 0) {
			throw new IllegalArgumentException("El identificador del gasto debe ser positivo.");
		}

		CuentaCompartida cuenta = obtenerCuentaExistente(cuentaId);
		Optional<GastoCompartido> existente = cuenta.buscarGastoPorId(gastoId);
		if (existente.isEmpty()) {
			return false;
		}

		boolean eliminado = repositorioCuenta.eliminarGasto(gastoId);
		if (eliminado) {
			cuenta.eliminarGasto(existente.get());
			List.copyOf(observadores).forEach(o -> o.onCuentaActualizada(cuenta));
		}
		return eliminado;
	}

	public Map<Persona, Double> obtenerSaldos(int cuentaId) {
		CuentaCompartida cuenta = obtenerCuentaExistente(cuentaId);
		return Collections.unmodifiableMap(cuenta.getSaldos());
	}

	public List<GastoCompartido> filtrarGastosCuenta(int cuentaId, FiltroGasto filtro) {
		Objects.requireNonNull(filtro, "El filtro no puede ser nulo.");
		CuentaCompartida cuenta = obtenerCuentaExistente(cuentaId);
		return filtro.aplicar(cuenta.getGastos());
	}

	public EstadisticasGastos obtenerEstadisticasCuenta(int cuentaId) {
		CuentaCompartida cuenta = obtenerCuentaExistente(cuentaId);
		return new EstadisticasGastos(cuenta.getGastos());
	}

	public EstadisticasGastos obtenerEstadisticasCuenta(int cuentaId, FiltroGasto filtro) {
		Objects.requireNonNull(filtro, "El filtro no puede ser nulo.");
		CuentaCompartida cuenta = obtenerCuentaExistente(cuentaId);
		return new EstadisticasGastos(filtro.aplicar(cuenta.getGastos()));
	}

	private CuentaCompartida obtenerCuentaExistente(int cuentaId) {
		if (cuentaId <= 0) {
			throw new IllegalArgumentException("El identificador de la cuenta debe ser positivo.");
		}
		return repositorioCuenta.buscarPorId(cuentaId)
				.orElseThrow(() -> new IllegalArgumentException("No existe ninguna cuenta compartida con id: " + cuentaId));
	}

	private Categoria obtenerCategoriaExistente(Categoria categoria) {
		return repositorioCategoria.buscarPorNombre(categoria.getNombre())
				.orElseThrow(() -> new IllegalArgumentException("La categoría no existe: " + categoria.getNombre()));
	}
}
