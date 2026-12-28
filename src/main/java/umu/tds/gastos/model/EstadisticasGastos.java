package umu.tds.gastos.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class EstadisticasGastos {

	private final List<Gasto> gastos;

	public EstadisticasGastos(List<? extends Gasto> gastos) {
		Objects.requireNonNull(gastos, "La lista de gastos no puede ser nula.");
		if (gastos.stream().anyMatch(Objects::isNull)) {
			throw new IllegalArgumentException("La lista de gastos no puede contener elementos nulos.");
		}
		this.gastos = List.copyOf(gastos);
	}

	public int getNumeroGastos() {
		return gastos.size();
	}

	public double getTotal() {
		return gastos.stream()
				.mapToDouble(Gasto::getCantidad)
				.sum();
	}

	public Map<Categoria, Double> getTotalPorCategoria() {
		Map<Categoria, Double> totales = gastos.stream()
				.collect(Collectors.groupingBy(
						Gasto::getCategoria,
						Collectors.summingDouble(Gasto::getCantidad)));

		return totales.entrySet().stream()
				.sorted(Map.Entry.<Categoria, Double>comparingByValue().reversed()
						.thenComparing(e -> e.getKey().getNombre(), String.CASE_INSENSITIVE_ORDER))
				.collect(Collectors.toMap(
						Map.Entry::getKey,
						Map.Entry::getValue,
						(a, b) -> a,
						LinkedHashMap::new));
	}

	public Map<Categoria, Double> getPorcentajePorCategoria() {
		double total = getTotal();
		if (total == 0.0) {
			return Collections.emptyMap();
		}

		return getTotalPorCategoria().entrySet().stream()
				.collect(Collectors.toMap(
						Map.Entry::getKey,
						e -> (e.getValue() * 100.0) / total,
						(a, b) -> a,
						LinkedHashMap::new));
	}

	public Optional<Categoria> getCategoriaMayorGasto() {
		return getTotalPorCategoria().keySet().stream()
				.findFirst();
	}

	public Map<YearMonth, Double> getTotalPorMes() {
		return gastos.stream()
				.collect(Collectors.groupingBy(
						g -> YearMonth.from(g.getFecha()),
						TreeMap::new,
						Collectors.summingDouble(Gasto::getCantidad)));
	}

	public Map<LocalDate, List<Gasto>> getGastosPorDia() {
		return gastos.stream()
				.collect(Collectors.groupingBy(
						Gasto::getFechaLocal,
						TreeMap::new,
						Collectors.toUnmodifiableList()));
	}

	public Map<LocalDate, Double> getTotalPorDia() {
		return gastos.stream()
				.collect(Collectors.groupingBy(
						Gasto::getFechaLocal,
						TreeMap::new,
						Collectors.summingDouble(Gasto::getCantidad)));
	}
}
