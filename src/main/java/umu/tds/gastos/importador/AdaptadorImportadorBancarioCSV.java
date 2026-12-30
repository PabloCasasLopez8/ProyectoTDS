package umu.tds.gastos.importador;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;

public class AdaptadorImportadorBancarioCSV implements ImportadorGastos {

	private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("M/d/yyyy H:mm[:ss]");
	private static final DateTimeFormatter FORMATO_SOLO_FECHA = DateTimeFormatter.ofPattern("M/d/yyyy");
	private static final String MONEDA_SOPORTADA = "EUR";

	private final LectorCSVBancario lectorBancario;

	public AdaptadorImportadorBancarioCSV() {
		this(new LectorCSVBancario());
	}

	public AdaptadorImportadorBancarioCSV(LectorCSVBancario lectorBancario) {
		this.lectorBancario = Objects.requireNonNull(lectorBancario, "El lector bancario no puede ser nulo.");
	}

	@Override
	public List<GastoImportado> importar(Path rutaFichero) {
		Objects.requireNonNull(rutaFichero, "La ruta del fichero no puede ser nula.");

		return lectorBancario.leerRegistros(rutaFichero)
				.stream()
				.map(this::adaptarRegistro)
				.toList();
	}

	private GastoImportado adaptarRegistro(RegistroBancarioCSV registro) {
		int linea = registro.getNumeroLinea();

		validarMoneda(registro.getCurrency(), linea);
		LocalDateTime fecha = parsearFecha(registro.getDate(), linea);
		double cantidad = parsearCantidad(registro.getAmount(), linea);
		String categoria = extraerCategoria(registro, linea);
		String cuenta = registro.getAccount().isBlank()
				? GastoImportado.CUENTA_PERSONAL
				: registro.getAccount().trim();

		try {
			return new GastoImportado(
					fecha,
					cuenta,
					categoria,
					registro.getNote(),
					registro.getPayer(),
					cantidad
			);
		} catch (IllegalArgumentException e) {
			throw new ImportacionException("Datos inválidos en la línea " + linea + ": " + e.getMessage(), e);
		}
	}

	private void validarMoneda(String moneda, int linea) {
		if (!moneda.isBlank() && !MONEDA_SOPORTADA.equalsIgnoreCase(moneda.trim())) {
			throw new ImportacionException(
					"Moneda no soportada en la línea " + linea + ": " + moneda + " (solo se admite EUR).");
		}
	}

	private LocalDateTime parsearFecha(String textoFecha, int linea) {
		if (textoFecha.isBlank()) {
			throw new ImportacionException("Fecha vacía en la línea " + linea + ".");
		}
		String limpia = textoFecha.trim();
		try {
			return LocalDateTime.parse(limpia, FORMATO_FECHA_HORA);
		} catch (DateTimeParseException e1) {
			try {
				return LocalDate.parse(limpia, FORMATO_SOLO_FECHA).atStartOfDay();
			} catch (DateTimeParseException e2) {
				throw new ImportacionException(
						"Formato de fecha inválido en la línea " + linea + ": " + textoFecha, e1);
			}
		}
	}

	private double parsearCantidad(String textoCantidad, int linea) {
		if (textoCantidad.isBlank()) {
			throw new ImportacionException("Cantidad vacía en la línea " + linea + ".");
		}
		try {
			double valor = Double.parseDouble(textoCantidad.trim().replace(',', '.'));
			if (!Double.isFinite(valor) || valor <= 0) {
				throw new ImportacionException(
						"La cantidad en la línea " + linea + " debe ser mayor que 0: " + textoCantidad);
			}
			return valor;
		} catch (NumberFormatException e) {
			throw new ImportacionException(
					"Formato numérico inválido en la línea " + linea + ": " + textoCantidad, e);
		}
	}

	private String extraerCategoria(RegistroBancarioCSV registro, int linea) {
		if (!registro.getSubcategory().isBlank()) {
			return registro.getSubcategory().trim();
		}
		if (!registro.getCategory().isBlank()) {
			return registro.getCategory().trim();
		}
		throw new ImportacionException("Categoría vacía en la línea " + linea + ".");
	}

}