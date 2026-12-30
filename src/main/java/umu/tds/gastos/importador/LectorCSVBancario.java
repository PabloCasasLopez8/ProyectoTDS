package umu.tds.gastos.importador;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class LectorCSVBancario {

	public static final String CABECERA_ESPERADA = "Date,Account,Category,Subcategory,Note,Payer,Amount,Currency";
	private static final int NUM_COLUMNAS = 8;

	public List<RegistroBancarioCSV> leerRegistros(Path rutaFichero) {
		Objects.requireNonNull(rutaFichero, "La ruta del fichero no puede ser nula.");
		if (!Files.exists(rutaFichero) || !Files.isRegularFile(rutaFichero)) {
			throw new ImportacionException("El fichero indicado no existe o no es válido: " + rutaFichero);
		}

		List<String> lineas;
		try {
			lineas = Files.readAllLines(rutaFichero, StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new ImportacionException("No se pudo leer el fichero bancario: " + rutaFichero, e);
		}

		List<RegistroBancarioCSV> registros = new ArrayList<>();
		boolean cabeceraLeida = false;

		for (int i = 0; i < lineas.size(); i++) {
			int numeroLinea = i + 1;
			String linea = lineas.get(i).replace("\uFEFF", "").trim();
			if (linea.isEmpty()) {
				continue;
			}

			if (!cabeceraLeida) {
				if (!linea.equalsIgnoreCase(CABECERA_ESPERADA)) {
					throw new ImportacionException(
							"Cabecera CSV bancaria no válida en la línea " + numeroLinea + ": " + linea);
				}
				cabeceraLeida = true;
				continue;
			}

			List<String> campos = dividirCamposCSV(linea);
			if (campos.size() != NUM_COLUMNAS) {
				throw new ImportacionException(String.format(
						"Número de columnas incorrecto en la línea %d: se esperaban %d y hay %d.",
						numeroLinea, NUM_COLUMNAS, campos.size()));
			}

			registros.add(new RegistroBancarioCSV(
					numeroLinea,
					campos.get(0),
					campos.get(1),
					campos.get(2),
					campos.get(3),
					campos.get(4),
					campos.get(5),
					campos.get(6),
					campos.get(7)
			));
		}

		if (!cabeceraLeida) {
			throw new ImportacionException("El fichero bancario está vacío.");
		}

		return registros;
	}

	private List<String> dividirCamposCSV(String linea) {
		List<String> campos = new ArrayList<>();
		StringBuilder actual = new StringBuilder();
		boolean enComillas = false;

		for (int i = 0; i < linea.length(); i++) {
			char c = linea.charAt(i);
			if (c == '"') {
				enComillas = !enComillas;
			} else if (c == ',' && !enComillas) {
				campos.add(actual.toString().trim());
				actual.setLength(0);
			} else {
				actual.append(c);
			}
		}
		campos.add(actual.toString().trim());
		return campos;
	}

}