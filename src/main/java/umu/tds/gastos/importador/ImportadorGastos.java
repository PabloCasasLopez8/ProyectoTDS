package umu.tds.gastos.importador;

import java.nio.file.Path;
import java.util.List;

public interface ImportadorGastos {

	List<GastoImportado> importar(Path rutaFichero);

}