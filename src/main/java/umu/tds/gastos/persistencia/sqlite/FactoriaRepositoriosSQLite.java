package umu.tds.gastos.persistencia.sqlite;

import umu.tds.gastos.persistencia.FactoriaRepositorios;
import umu.tds.gastos.persistencia.RepositorioCategoria;
import umu.tds.gastos.persistencia.RepositorioCuentaCompartida;
import umu.tds.gastos.persistencia.RepositorioGasto;

public class FactoriaRepositoriosSQLite implements FactoriaRepositorios{
	
	private static FactoriaRepositoriosSQLite instancia;
	
	private FactoriaRepositoriosSQLite() {}
	
	public static FactoriaRepositoriosSQLite getInstance() {
		if (instancia == null) {
			instancia = new FactoriaRepositoriosSQLite();
		}
		return instancia;
	}
	
	@Override
	public RepositorioCategoria crearRepositorioCategoria() {
		return new RepositorioCategoriaSQLite();
	}
	
	@Override
	public RepositorioGasto crearRepositorioGasto() {
		return new RepositorioGastoSQLite();
	}

	@Override
	public RepositorioCuentaCompartida crearRepositorioCuentaCompartida() {
		return new RepositorioCuentaCompartidaSQLite();
	}
}
