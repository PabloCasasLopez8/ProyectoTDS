package umu.tds.gastos.controlador;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.Gasto;
import umu.tds.gastos.model.alerta.Alerta;
import umu.tds.gastos.model.alerta.EstrategiaAlerta;
import umu.tds.gastos.model.alerta.EstrategiaAlertaMensual;
import umu.tds.gastos.model.alerta.EstrategiaAlertaSemanal;
import umu.tds.gastos.model.alerta.EvaluadorAlertas;
import umu.tds.gastos.model.alerta.Notificacion;
import umu.tds.gastos.model.alerta.TipoAlerta;
import umu.tds.gastos.persistencia.FactoriaRepositorios;
import umu.tds.gastos.persistencia.RepositorioAlerta;
import umu.tds.gastos.persistencia.RepositorioNotificacion;
import umu.tds.gastos.persistencia.sqlite.FactoriaRepositoriosSQLite;


public class ControladorAlertas implements ObservadorGastos {

	private static ControladorAlertas instancia;

	private final RepositorioAlerta repositorioAlerta;
	private final RepositorioNotificacion repositorioNotificacion;
	private final ControladorGastos controladorGastos;
	private final EvaluadorAlertas evaluadorAlertas;
	private final List<ObservadorAlertas> observadores;

	private ControladorAlertas(FactoriaRepositorios factoria) {
		Objects.requireNonNull(factoria, "La factoría de repositorios no puede ser nula.");
		this.repositorioAlerta = factoria.crearRepositorioAlerta();
		this.repositorioNotificacion = factoria.crearRepositorioNotificacion();
		this.controladorGastos = ControladorGastos.getInstance();
		this.evaluadorAlertas = new EvaluadorAlertas();
		this.observadores = new ArrayList<>();
		this.controladorGastos.agregarObservador(this);
	}

	public static ControladorAlertas getInstance() {
		if (instancia == null) {
			instancia = new ControladorAlertas(FactoriaRepositoriosSQLite.getInstance());
		}
		return instancia;
	}

	public static void inicializar(FactoriaRepositorios factoria) {
		Objects.requireNonNull(factoria, "La factoría de repositorios no puede ser nula.");
		if (instancia != null) {
			throw new IllegalStateException("ControladorAlertas ya ha sido inicializado.");
		}
		instancia = new ControladorAlertas(factoria);
	}

	public void agregarObservador(ObservadorAlertas observador) {
		Objects.requireNonNull(observador, "El observador no puede ser nulo.");
		if (!observadores.contains(observador)) {
			observadores.add(observador);
		}
	}

	public boolean eliminarObservador(ObservadorAlertas observador) {
		Objects.requireNonNull(observador, "El observador no puede ser nulo.");
		return observadores.remove(observador);
	}

	@Override
	public void onGastoRegistrado(Gasto gasto) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
		evaluarYRegistrarParaGasto(gasto);
	}

	@Override
	public void onGastoEditado(Gasto gasto) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
		evaluarYRegistrarParaGasto(gasto);
	}

	@Override
	public void onGastoEliminado(Gasto gasto) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
	}

	public Alerta crearAlertaGlobal(double limite, TipoAlerta tipo) {
		return crearAlerta(limite, null, tipo);
	}

	public Alerta crearAlerta(double limite, Categoria categoria, TipoAlerta tipo) {
		Objects.requireNonNull(tipo, "El tipo de alerta es obligatorio.");
		return crearAlerta(limite, categoria, crearEstrategia(tipo));
	}

	public Alerta crearAlerta(double limite, Categoria categoria, EstrategiaAlerta estrategia) {
		Objects.requireNonNull(estrategia, "La estrategia de la alerta es obligatoria.");
		Categoria categoriaPersistida = obtenerCategoriaPersistida(categoria);

		Alerta nueva = new Alerta(limite, categoriaPersistida, estrategia);
		return repositorioAlerta.guardar(nueva);
	}

	public Alerta editarAlerta(int id, double limite, Categoria categoria, TipoAlerta tipo, boolean activa) {
		Objects.requireNonNull(tipo, "El tipo de alerta es obligatorio.");
		return editarAlerta(id, limite, categoria, crearEstrategia(tipo), activa);
	}

	public Alerta editarAlerta(int id, double limite, Categoria categoria, EstrategiaAlerta estrategia, boolean activa) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		Objects.requireNonNull(estrategia, "La estrategia de la alerta es obligatoria.");

		Alerta existente = repositorioAlerta.buscarPorId(id)
				.orElseThrow(() -> new IllegalArgumentException("No existe ninguna alerta con id: " + id));
		Categoria categoriaPersistida = obtenerCategoriaPersistida(categoria);

		Alerta actualizada = new Alerta(existente.getId(), limite, categoriaPersistida, estrategia, activa);
		if (!repositorioAlerta.actualizar(actualizada)) {
			throw new IllegalStateException("No se pudo actualizar la alerta con id: " + id);
		}
		return actualizada;
	}

	public Alerta cambiarEstadoAlerta(int id, boolean activa) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}

		Alerta existente = repositorioAlerta.buscarPorId(id)
				.orElseThrow(() -> new IllegalArgumentException("No existe ninguna alerta con id: " + id));
		existente.setActiva(activa);

		if (!repositorioAlerta.actualizar(existente)) {
			throw new IllegalStateException("No se pudo actualizar el estado de la alerta con id: " + id);
		}
		return existente;
	}

	public boolean eliminarAlerta(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		return repositorioAlerta.eliminar(id);
	}

	public Optional<Alerta> buscarAlertaPorId(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		return repositorioAlerta.buscarPorId(id);
	}

	public List<Alerta> listarAlertas() {
		return Collections.unmodifiableList(repositorioAlerta.listarTodas());
	}

	public List<Alerta> listarAlertasActivas() {
		return Collections.unmodifiableList(repositorioAlerta.listarActivas());
	}

	public List<Notificacion> listarNotificaciones() {
		return Collections.unmodifiableList(repositorioNotificacion.listarTodas());
	}

	public List<Notificacion> listarNotificacionesNoLeidas() {
		return Collections.unmodifiableList(repositorioNotificacion.listarNoLeidas());
	}

	public Optional<Notificacion> buscarNotificacionPorId(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		return repositorioNotificacion.buscarPorId(id);
	}

	public boolean marcarNotificacionComoLeida(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		return repositorioNotificacion.marcarComoLeida(id);
	}

	public void marcarTodasComoLeidas() {
		repositorioNotificacion.listarNoLeidas()
				.stream()
				.map(Notificacion::getId)
				.filter(Objects::nonNull)
				.forEach(repositorioNotificacion::marcarComoLeida);
	}

	public boolean eliminarNotificacion(int id) {
		if (id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		return repositorioNotificacion.eliminar(id);
	}

	public List<Notificacion> evaluarAlertas(LocalDate fechaReferencia) {
		Objects.requireNonNull(fechaReferencia, "La fecha de referencia no puede ser nula.");

		List<Alerta> alertasActivas = repositorioAlerta.listarActivas();
		if (alertasActivas.isEmpty()) {
			return List.of();
		}

		List<Gasto> gastos = controladorGastos.listarGastos();
		List<Notificacion> historial = repositorioNotificacion.listarTodas();

		List<Notificacion> generadas = evaluadorAlertas.evaluarAlertas(
				alertasActivas, gastos, historial, fechaReferencia);
		return guardarYNotificar(generadas);
	}

	private List<Notificacion> evaluarYRegistrarParaGasto(Gasto gasto) {
		List<Alerta> alertasActivas = repositorioAlerta.listarActivas();
		if (alertasActivas.isEmpty()) {
			return List.of();
		}

		List<Gasto> gastos = controladorGastos.listarGastos();
		List<Notificacion> historial = repositorioNotificacion.listarTodas();

		List<Notificacion> generadas = evaluadorAlertas.evaluarParaGasto(
				gasto, alertasActivas, gastos, historial);
		return guardarYNotificar(generadas);
	}

	private List<Notificacion> guardarYNotificar(List<Notificacion> nuevas) {
		List<Notificacion> guardadas = nuevas.stream()
				.map(repositorioNotificacion::guardar)
				.toList();

		List<ObservadorAlertas> copiaObservadores = List.copyOf(observadores);
		guardadas.forEach(notif -> copiaObservadores.forEach(o -> o.onNotificacionGenerada(notif)));

		return guardadas;
	}

	private Categoria obtenerCategoriaPersistida(Categoria categoria) {
		if (categoria == null) {
			return null;
		}
		return controladorGastos.buscarCategoriaPorNombre(categoria.getNombre())
				.orElseThrow(() -> new IllegalArgumentException("La categoría no existe: " + categoria.getNombre()));
	}

	private EstrategiaAlerta crearEstrategia(TipoAlerta tipo) {
		return switch (tipo) {
			case SEMANAL -> new EstrategiaAlertaSemanal();
			case MENSUAL -> new EstrategiaAlertaMensual();
		};
	}

}