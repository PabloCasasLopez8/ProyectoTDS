package umu.tds.gastos.model;

import java.util.Objects;

public class Participacion {

	private final Persona persona;
	private final double porcentaje;
	private double saldo;

	public Participacion(Persona persona, double porcentaje) {
		this.persona = Objects.requireNonNull(persona, "La persona es obligatoria.");
		if (porcentaje < 0.0 || porcentaje > 100.0) {
			throw new IllegalArgumentException("El porcentaje debe estar entre 0 y 100.");
		}
		this.porcentaje = porcentaje;
		this.saldo = 0.0;
	}

	public Persona getPersona() {
		return persona;
	}

	public double getPorcentaje() {
		return porcentaje;
	}

	public double getSaldo() {
		return saldo;
	}

	public boolean correspondeA(Persona persona) {
		return this.persona.equals(persona);
	}

	public double calcularCuota(double importe) {
		return importe * (porcentaje / 100.0);
	}

	void sumarSaldo(double cantidad) {
		this.saldo += cantidad;
	}

	void resetearSaldo() {
		this.saldo = 0.0;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof Participacion other)) return false;
		return Objects.equals(persona, other.persona);
	}

	@Override
	public int hashCode() {
		return Objects.hash(persona);
	}

	@Override
	public String toString() {
		return String.format("%s (%.2f%%): %+.2f €", persona.getNombre(), porcentaje, saldo);
	}
}
