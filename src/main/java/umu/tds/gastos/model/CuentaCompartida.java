package umu.tds.gastos.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public abstract class CuentaCompartida {

	protected static final double TOTAL_PORCENTAJE = 100.0;
	private static final double EPSILON = 1e-6;

	private Integer id;
	private final String nombre;
	private final List<Participacion> participaciones;
	private final List<GastoCompartido> gastos;

	protected CuentaCompartida(Integer id, String nombre, List<Participacion> participaciones) {
		if (id != null && id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		if (nombre == null || nombre.isBlank()) {
			throw new IllegalArgumentException("La cuenta debe tener un nombre válido.");
		}
		Objects.requireNonNull(participaciones, "La lista de participaciones no puede ser nula.");
		if (participaciones.size() < 2) {
			throw new IllegalArgumentException("La cuenta compartida debe tener al menos 2 personas.");
		}
		if (participaciones.stream().anyMatch(Objects::isNull)) {
			throw new IllegalArgumentException("No puede haber participaciones nulas.");
		}

		long personasDistintas = participaciones.stream()
				.map(Participacion::getPersona)
				.distinct()
				.count();
		if (personasDistintas != participaciones.size()) {
			throw new IllegalArgumentException("No puede haber personas repetidas en la cuenta.");
		}

		double suma = participaciones.stream()
				.mapToDouble(Participacion::getPorcentaje)
				.sum();
		if (Math.abs(suma - TOTAL_PORCENTAJE) > EPSILON) {
			throw new IllegalArgumentException("Los porcentajes deben sumar 100%.");
		}

		this.id = id;
		this.nombre = nombre.trim();
		this.participaciones = List.copyOf(participaciones);
		this.gastos = new ArrayList<>();
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		if (id == null || id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		this.id = id;
	}

	public String getNombre() {
		return nombre;
	}

	public List<Participacion> getParticipaciones() {
		return participaciones;
	}

	public List<Persona> getPersonas() {
		return participaciones.stream()
				.map(Participacion::getPersona)
				.toList();
	}

	public boolean contienePersona(Persona persona) {
		if (persona == null) return false;
		return participaciones.stream()
				.anyMatch(p -> p.correspondeA(persona));
	}

	public Optional<Participacion> getParticipacion(Persona persona) {
		if (persona == null) return Optional.empty();
		return participaciones.stream()
				.filter(p -> p.correspondeA(persona))
				.findFirst();
	}

	public double getSaldo(Persona persona) {
		Objects.requireNonNull(persona, "La persona no puede ser nula.");
		return getParticipacion(persona)
				.map(Participacion::getSaldo)
				.orElseThrow(() -> new IllegalArgumentException("La persona no pertenece a la cuenta."));
	}

	public Map<Persona, Double> getSaldos() {
		return participaciones.stream()
				.collect(Collectors.toMap(
						Participacion::getPersona,
						Participacion::getSaldo,
						(a, b) -> a,
						LinkedHashMap::new));
	}

	public List<GastoCompartido> getGastos() {
		return Collections.unmodifiableList(gastos);
	}

	public Optional<GastoCompartido> buscarGastoPorId(int gastoId) {
		if (gastoId <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		return gastos.stream()
				.filter(g -> Integer.valueOf(gastoId).equals(g.getId()))
				.findFirst();
	}

	public double getTotalGastado() {
		return gastos.stream()
				.mapToDouble(Gasto::getCantidad)
				.sum();
	}

	public double getTotalPagadoPor(Persona persona) {
		Objects.requireNonNull(persona, "La persona no puede ser nula.");
		if (!contienePersona(persona)) {
			throw new IllegalArgumentException("La persona no pertenece a la cuenta.");
		}
		return gastos.stream()
				.filter(g -> g.esPagadoPor(persona))
				.mapToDouble(Gasto::getCantidad)
				.sum();
	}

	public GastoCompartido registrarGasto(double cantidad, Categoria categoria,
			LocalDateTime fecha, String descripcion, Persona pagador) {
		Objects.requireNonNull(pagador, "El pagador es obligatorio.");
		if (!contienePersona(pagador)) {
			throw new IllegalArgumentException("El pagador no pertenece a la cuenta.");
		}
		GastoCompartido gasto = new GastoCompartido(cantidad, categoria, fecha, descripcion, pagador);
		gastos.add(gasto);
		aplicarGasto(gasto);
		return gasto;
	}

	public void registrarGasto(GastoCompartido gasto) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
		if (!contienePersona(gasto.getPagador())) {
			throw new IllegalArgumentException("El pagador no pertenece a la cuenta.");
		}
		gastos.add(gasto);
		aplicarGasto(gasto);
	}

	public boolean eliminarGasto(GastoCompartido gasto) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
		if (gastos.remove(gasto)) {
			recalcularSaldos();
			return true;
		}
		return false;
	}

	public void modificarGasto(GastoCompartido gasto, double cantidad, Categoria categoria,
			LocalDateTime fecha, String descripcion, Persona pagador) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
		if (!gastos.contains(gasto)) {
			throw new IllegalArgumentException("El gasto no pertenece a la cuenta.");
		}
		if (cantidad <= 0) {
			throw new IllegalArgumentException("La cantidad del gasto debe ser mayor que 0.");
		}
		Objects.requireNonNull(categoria, "La categoría del gasto es obligatoria.");
		Objects.requireNonNull(fecha, "La fecha del gasto es obligatoria.");
		Objects.requireNonNull(pagador, "El pagador es obligatorio.");
		if (!contienePersona(pagador)) {
			throw new IllegalArgumentException("El pagador no pertenece a la cuenta.");
		}

		gasto.setCantidad(cantidad);
		gasto.setCategoria(categoria);
		gasto.setFecha(fecha);
		gasto.setDescripcion(descripcion);
		gasto.setPagador(pagador);
		recalcularSaldos();
	}

	public void recalcularSaldos() {
		participaciones.forEach(Participacion::resetearSaldo);
		gastos.forEach(this::aplicarGasto);
	}

	private void aplicarGasto(GastoCompartido gasto) {
		for (Participacion p : participaciones) {
			double parte = calcularParte(gasto, p);
			if (p.correspondeA(gasto.getPagador())) {
				p.sumarSaldo(gasto.getCantidad() - parte);
			} else {
				p.sumarSaldo(-parte);
			}
		}
	}

	protected abstract double calcularParte(GastoCompartido gasto, Participacion participacion);

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof CuentaCompartida other)) return false;
		return nombre.equalsIgnoreCase(other.nombre);
	}

	@Override
	public int hashCode() {
		return Objects.hash(nombre.toLowerCase());
	}

	@Override
	public String toString() {
		return nombre;
	}
}
