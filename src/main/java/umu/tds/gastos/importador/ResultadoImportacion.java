package umu.tds.gastos.importador;

import java.util.List;
import java.util.Objects;

public class ResultadoImportacion {

	private final String formatoUtilizado;
	private final int gastosPersonalesImportados;
	private final int gastosCompartidosImportados;
	private final int cuentasCompartidasCreadas;
	private final List<String> avisos;

	public ResultadoImportacion(String formatoUtilizado, int gastosPersonalesImportados,
			int gastosCompartidosImportados, int cuentasCompartidasCreadas, List<String> avisos) {
		if (formatoUtilizado == null || formatoUtilizado.isBlank()) {
			throw new IllegalArgumentException("El formato utilizado no puede estar vacío.");
		}
		if (gastosPersonalesImportados < 0 || gastosCompartidosImportados < 0 || cuentasCompartidasCreadas < 0) {
			throw new IllegalArgumentException("Los contadores de importación no pueden ser negativos.");
		}
		Objects.requireNonNull(avisos, "La lista de avisos no puede ser nula.");
		if (avisos.stream().anyMatch(Objects::isNull)) {
			throw new IllegalArgumentException("La lista de avisos no puede contener elementos nulos.");
		}

		this.formatoUtilizado = formatoUtilizado.trim();
		this.gastosPersonalesImportados = gastosPersonalesImportados;
		this.gastosCompartidosImportados = gastosCompartidosImportados;
		this.cuentasCompartidasCreadas = cuentasCompartidasCreadas;
		this.avisos = List.copyOf(avisos);
	}

	public String getFormatoUtilizado() {
		return formatoUtilizado;
	}

	public int getGastosPersonalesImportados() {
		return gastosPersonalesImportados;
	}

	public int getGastosCompartidosImportados() {
		return gastosCompartidosImportados;
	}

	public int getTotalGastosImportados() {
		return gastosPersonalesImportados + gastosCompartidosImportados;
	}

	public int getCuentasCompartidasCreadas() {
		return cuentasCompartidasCreadas;
	}

	public List<String> getAvisos() {
		return avisos;
	}

	public boolean tieneAvisos() {
		return !avisos.isEmpty();
	}

	@Override
	public String toString() {
		return String.format(
				"Importación (%s): %d gastos (%d personales, %d compartidos), %d cuentas nuevas, %d avisos.",
				formatoUtilizado, getTotalGastosImportados(), gastosPersonalesImportados,
				gastosCompartidosImportados, cuentasCompartidasCreadas, avisos.size());
	}

}