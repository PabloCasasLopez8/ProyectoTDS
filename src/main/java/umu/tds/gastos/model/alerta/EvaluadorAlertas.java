package umu.tds.gastos.model.alerta;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import umu.tds.gastos.model.Gasto;

public class EvaluadorAlertas {

	public boolean yaNotificadaEnPeriodo(Alerta alerta, LocalDate fechaReferencia, List<Notificacion> historial) {
		Objects.requireNonNull(alerta, "La alerta no puede ser nula.");
		Objects.requireNonNull(fechaReferencia, "La fecha de referencia no puede ser nula.");
		validarListaSinNulos(historial, "El historial de notificaciones");

		if (alerta.getId() == null) {
			return false;
		}

		LocalDate inicio = alerta.getInicioPeriodo(fechaReferencia);
		LocalDate fin = alerta.getFinPeriodo(fechaReferencia);

		return historial.stream()
				.anyMatch(n -> alerta.getId().equals(n.getAlertaId()) && n.correspondeAPeriodo(inicio, fin));
	}

	public List<Notificacion> evaluarAlertas(List<Alerta> alertas, List<Gasto> gastos,
			List<Notificacion> historial, LocalDate fechaReferencia) {
		validarListaSinNulos(alertas, "La lista de alertas");
		validarListaSinNulos(gastos, "La lista de gastos");
		validarListaSinNulos(historial, "El historial de notificaciones");
		Objects.requireNonNull(fechaReferencia, "La fecha de referencia no puede ser nula.");

		return alertas.stream()
				.filter(Alerta::isActiva)
				.filter(alerta -> !yaNotificadaEnPeriodo(alerta, fechaReferencia, historial))
				.map(alerta -> alerta.evaluar(gastos, fechaReferencia))
				.flatMap(Optional::stream)
				.toList();
	}

	public List<Notificacion> evaluarParaGasto(Gasto gasto, List<Alerta> alertas,
			List<Gasto> gastos, List<Notificacion> historial) {
		Objects.requireNonNull(gasto, "El gasto no puede ser nulo.");
		validarListaSinNulos(alertas, "La lista de alertas");
		validarListaSinNulos(gastos, "La lista de gastos");
		validarListaSinNulos(historial, "El historial de notificaciones");

		List<Alerta> alertasAfectadas = alertas.stream()
				.filter(alerta -> alerta.aplicaA(gasto))
				.toList();

		return evaluarAlertas(alertasAfectadas, gastos, historial, gasto.getFechaLocal());
	}

	private void validarListaSinNulos(List<?> lista, String nombre) {
		Objects.requireNonNull(lista, nombre + " no puede ser nula.");
		if (lista.stream().anyMatch(Objects::isNull)) {
			throw new IllegalArgumentException(nombre + " no puede contener elementos nulos.");
		}
	}

}