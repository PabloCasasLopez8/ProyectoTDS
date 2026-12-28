package umu.tds.gastos.model.alerta;

import java.time.LocalDate;
import java.util.List;
import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.Gasto;
public interface EstrategiaAlerta {
	TipoAlerta getTipo();
	LocalDate getInicioPeriodo(LocalDate fechaReferencia);
	LocalDate getFinPeriodo(LocalDate fechaReferencia);
	double calcularGastoEnPeriodo(List<Gasto> gastos, Categoria categoria, LocalDate fechaReferencia);
}