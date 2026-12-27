package umu.tds.gastos.model;

import java.util.List;
import java.util.Objects;

public class CuentaEquitativa extends CuentaCompartida {

	public CuentaEquitativa(String nombre, List<Persona> personas) {
		this(null, nombre, personas);
	}

	public CuentaEquitativa(Integer id, String nombre, List<Persona> personas) {
		super(id, nombre, crearParticipaciones(personas));
	}

	private static List<Participacion> crearParticipaciones(List<Persona> personas) {
		Objects.requireNonNull(personas, "La lista de personas no puede ser nula.");
		if (personas.size() < 2) {
			throw new IllegalArgumentException("La cuenta compartida debe tener al menos 2 personas.");
		}
		if (personas.stream().anyMatch(Objects::isNull)) {
			throw new IllegalArgumentException("No puede haber personas nulas.");
		}
		double porcentaje = TOTAL_PORCENTAJE / personas.size();
		return personas.stream()
				.map(p -> new Participacion(p, porcentaje))
				.toList();
	}

	@Override
	protected double calcularParte(GastoCompartido gasto, Participacion participacion) {
		return gasto.getCantidad() / getParticipaciones().size();
	}
}
