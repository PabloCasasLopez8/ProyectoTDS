package umu.tds.gastos.importador;

import java.nio.file.Path;

public class CreadorImportadorBancarioCSV extends CreadorImportador {

	public static final String NOMBRE_FORMATO = "CSV Plataforma Bancaria";

	@Override
	public ImportadorGastos crearImportador() {
		return new AdaptadorImportadorBancarioCSV();
	}

	@Override
	public String getNombreFormato() {
		return NOMBRE_FORMATO;
	}

	@Override
	public boolean soportaFichero(Path rutaFichero) {
		return leerCabecera(rutaFichero)
				.map(cabecera -> cabecera.equalsIgnoreCase(LectorCSVBancario.CABECERA_ESPERADA))
				.orElse(false);
	}

}