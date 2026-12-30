package umu.tds.gastos.importador;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public abstract class CreadorImportador {

	public abstract ImportadorGastos crearImportador();

	public abstract String getNombreFormato();

	public abstract boolean soportaFichero(Path rutaFichero);

	public List<GastoImportado> importarGastos(Path rutaFichero) {
		Objects.requireNonNull(rutaFichero, "La ruta del fichero no puede ser nula.");
		ImportadorGastos importador = crearImportador();
		return importador.importar(rutaFichero);
	}

	protected Optional<String> leerCabecera(Path rutaFichero) {
		if (rutaFichero == null || !Files.exists(rutaFichero) || !Files.isRegularFile(rutaFichero)) {
			return Optional.empty();
		}
		try (BufferedReader reader = Files.newBufferedReader(rutaFichero, StandardCharsets.UTF_8)) {
			String linea;
			while ((linea = reader.readLine()) != null) {
				String limpia = linea.replace("\uFEFF", "").trim();
				if (!limpia.isEmpty()) {
					return Optional.of(limpia);
				}
			}
			return Optional.empty();
		} catch (IOException e) {
			return Optional.empty();
		}
	}

}