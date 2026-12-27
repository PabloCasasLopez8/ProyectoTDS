package umu.tds.gastos.persistencia.sqlite;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class BaseDatosSQLite {
	
	private static final String URL = "jdbc:sqlite:gastos.db";
	private static BaseDatosSQLite instancia;
	
	private BaseDatosSQLite () {}
	
	public static BaseDatosSQLite getInstance() {
		if (instancia == null) {
			instancia = new BaseDatosSQLite();
		}
		return instancia;
	}
	
	public Connection abrirConexion() throws SQLException {
		Connection conexion = DriverManager.getConnection(URL);
		return conexion;
	}
}