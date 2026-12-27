package umu.tds.gastos.model;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public class CuentaPorcentual extends CuentaCompartida {

	public CuentaPorcentual(String nombre, Map<Persona, Double> porcentajes) {
		this(null, nombre, porcentajes);
	}

	public CuentaPorcentual(Integer id, String nombre, Map<Persona, Double> porcentajes) {
		super(id, nombre, crearParticipaciones(porcentajes));
	}

	private static List<Participacion> crearParticipaciones(Map<Persona, Double> porcentajes) {
		Objects.requireNonNull(porcentajes, "El mapa de porcentajes no puede ser nulo.");
		if (porcentajes.size() < 2) {
			throw new IllegalArgumentException("La cuenta compartida debe tener al menos 2 personas.");
		}
		return porcentajes.entrySet().stream()
				.map(e -> {
					Persona persona = Objects.requireNonNull(e.getKey(), "La persona no puede ser nula.");
					Double porcentaje = Objects.requireNonNull(e.getValue(), "El porcentaje no puede ser nulo.");
					return new Participacion(persona, porcentaje);
				})
				.toList();
	}

	@Override
	protected double calcularParte(GastoCompartido gasto, Participacion participacion) {
		return gasto.getCantidad() * (participacion.getPorcentaje() / TOTAL_PORCENTAJE);
	}
}
