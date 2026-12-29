package umu.tds.gastos.persistencia;

public interface FactoriaRepositorios {
	
	RepositorioCategoria crearRepositorioCategoria();
	RepositorioGasto crearRepositorioGasto();
	RepositorioCuentaCompartida crearRepositorioCuentaCompartida();
	RepositorioAlerta crearRepositorioAlerta();
	RepositorioNotificacion crearRepositorioNotificacion();
	
}
