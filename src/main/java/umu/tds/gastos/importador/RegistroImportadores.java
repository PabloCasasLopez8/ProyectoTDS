package umu.tds.gastos.importador;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class RegistroImportadores {

	private static RegistroImportadores instancia;

	private final List<CreadorImportador> creadores;

	private RegistroImportadores() {
		this.creadores = new ArrayList<>();
		registrarCreador(new CreadorImportadorBancarioCSV());
	}

	public static RegistroImportadores getInstance() {
		if (instancia == null) {
			instancia = new RegistroImportadores();
		}
		return instancia;
	}

	public void registrarCreador(CreadorImportador creador) {
		Objects.requireNonNull(creador, "El creador de importador no puede ser nulo.");
		creadores.removeIf(c -> c.getNombreFormato().equalsIgnoreCase(creador.getNombreFormato()));
		creadores.add(creador);
	}

	public List<String> listarFormatosDisponibles() {
		return creadores.stream()
				.map(CreadorImportador::getNombreFormato)
				.toList();
	}

	public Optional<CreadorImportador> buscarPorFormato(String nombreFormato) {
		if (nombreFormato == null || nombreFormato.isBlank()) {
			throw new IllegalArgumentException("El nombre del formato no puede estar vacío.");
		}
		return creadores.stream()
				.filter(c -> c.getNombreFormato().equalsIgnoreCase(nombreFormato.trim()))
				.findFirst();
	}

	public CreadorImportador detectarCreador(Path rutaFichero) {
		Objects.requireNonNull(rutaFichero, "La ruta del fichero no puede ser nula.");
		if (!Files.exists(rutaFichero) || !Files.isRegularFile(rutaFichero)) {
			throw new ImportacionException("El fichero indicado no existe o no es válido: " + rutaFichero);
		}

		return creadores.stream()
				.filter(creador -> creador.soportaFichero(rutaFichero))
				.findFirst()
				.orElseThrow(() -> new ImportacionException(
						"Formato de fichero no soportado: " + rutaFichero.getFileName()));
	}

	public List<GastoImportado> importar(Path rutaFichero) {
		return detectarCreador(rutaFichero).importarGastos(rutaFichero);
	}

}