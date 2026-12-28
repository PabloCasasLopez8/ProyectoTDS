package umu.tds.gastos.model.alerta;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

public class Notificacion {

	private Integer id;
	private final Integer alertaId;
	private final LocalDateTime fecha;
	private final String mensaje;
	private boolean leida;
	private final LocalDate inicioPeriodo;
	private final LocalDate finPeriodo;

	public Notificacion(Integer alertaId, String mensaje, LocalDate inicioPeriodo, LocalDate finPeriodo) {
		this(null, alertaId, LocalDateTime.now(), mensaje, false, inicioPeriodo, finPeriodo);
	}

	public Notificacion(Integer id, Integer alertaId, LocalDateTime fecha, String mensaje, boolean leida,
			LocalDate inicioPeriodo, LocalDate finPeriodo) {
		if (id != null && id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		if (alertaId != null && alertaId <= 0) {
			throw new IllegalArgumentException("El identificador de la alerta debe ser positivo.");
		}
		Objects.requireNonNull(fecha, "La fecha de la notificación es obligatoria.");
		if (mensaje == null || mensaje.isBlank()) {
			throw new IllegalArgumentException("El mensaje de la notificación no puede estar vacío.");
		}
		Objects.requireNonNull(inicioPeriodo, "La fecha de inicio del periodo es obligatoria.");
		Objects.requireNonNull(finPeriodo, "La fecha de fin del periodo es obligatoria.");
		if (inicioPeriodo.isAfter(finPeriodo)) {
			throw new IllegalArgumentException("El inicio del periodo no puede ser posterior al fin.");
		}

		this.id = id;
		this.alertaId = alertaId;
		this.fecha = fecha;
		this.mensaje = mensaje.trim();
		this.leida = leida;
		this.inicioPeriodo = inicioPeriodo;
		this.finPeriodo = finPeriodo;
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

	public Integer getAlertaId() {
		return alertaId;
	}

	public LocalDateTime getFecha() {
		return fecha;
	}

	public String getMensaje() {
		return mensaje;
	}

	public boolean isLeida() {
		return leida;
	}

	public void marcarComoLeida() {
		this.leida = true;
	}

	public LocalDate getInicioPeriodo() {
		return inicioPeriodo;
	}

	public LocalDate getFinPeriodo() {
		return finPeriodo;
	}

	public boolean correspondeAPeriodo(LocalDate inicio, LocalDate fin) {
		Objects.requireNonNull(inicio, "La fecha de inicio no puede ser nula.");
		Objects.requireNonNull(fin, "La fecha de fin no puede ser nula.");
		return inicioPeriodo.equals(inicio) && finPeriodo.equals(fin);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		Notificacion other = (Notificacion) o;

		if (this.id != null || other.id != null) {
			return Objects.equals(this.id, other.id);
		}

		return Objects.equals(alertaId, other.alertaId)
				&& Objects.equals(fecha, other.fecha)
				&& Objects.equals(mensaje, other.mensaje)
				&& Objects.equals(inicioPeriodo, other.inicioPeriodo)
				&& Objects.equals(finPeriodo, other.finPeriodo);
	}

	@Override
	public int hashCode() {
		return (id != null)
				? Objects.hash(getClass(), id)
				: Objects.hash(getClass(), alertaId, fecha, mensaje, inicioPeriodo, finPeriodo);
	}

	@Override
	public String toString() {
		String estado = leida ? "LEÍDA" : "NUEVA";
		return String.format("[%s] %s | %s", estado, fecha.toLocalDate(), mensaje);
	}

}