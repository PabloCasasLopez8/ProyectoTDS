package umu.tds.gastos.model.alerta;

public enum TipoAlerta {
	SEMANAL("Semanal"),
	MENSUAL("Mensual");
	private final String descripcion;
	TipoAlerta(String descripcion) {
		this.descripcion = descripcion;
	}
	public String getDescripcion() {
		return descripcion;
	}
	@Override
	public String toString() {
		return descripcion;
	}
}
