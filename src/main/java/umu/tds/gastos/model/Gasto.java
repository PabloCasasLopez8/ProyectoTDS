package umu.tds.gastos.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.Objects;

public class Gasto {
	
	private Integer id;
	private double cantidad;
	private Categoria categoria;
	private LocalDateTime fecha;
	private String descripcion;
	
	public Gasto(double cantidad, Categoria categoria, LocalDateTime fecha, String descripcion) {
		this(null, cantidad, categoria, fecha, descripcion);
	}
	
	public Gasto(Integer id, double cantidad, Categoria categoria, LocalDateTime fecha, String descripcion) {
		if (id != null && id <= 0) {
			throw new IllegalArgumentException("El identificador debe ser positivo.");
		}
		this.id = id;
		setCantidad(cantidad);
		setCategoria(categoria);
		setFecha(fecha);
		setDescripcion(descripcion);
	}
	
	public Integer getId() {
		return id;
	}
	
	public double getCantidad() {
		return cantidad;
	}
	
	public Categoria getCategoria() {
		return categoria;
	}
	
	public LocalDateTime getFecha() {
		return fecha;
	}
	
	public String getDescripcion() {
		return descripcion;
	}
	
	public void setId(Integer id) {
		if (id == null || id <= 0) {
            throw new IllegalArgumentException("El identificador debe ser positivo.");
        }
		this.id = id;
	}
	
	public final void setCantidad(double cantidad) {
		if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad del gasto debe ser mayor que 0.");
        }
		this.cantidad = cantidad;
	}
	
	public final void setFecha(LocalDateTime fecha) {
		this.fecha = Objects.requireNonNull(fecha, "La fecha del gasto es obligatoria.");
	}
	
	public final void setDescripcion(String descripcion) {
		this.descripcion = (descripcion == null) ? "" : descripcion.trim();
	}
	
	public final void setCategoria(Categoria categoria) {
		this.categoria = Objects.requireNonNull(categoria, "La categoría del gasto es obligatoria.");
	}
	
	public Month getMes() {
	    return fecha.getMonth();
	}
	
	public LocalDate getFechaLocal() {
		return fecha.toLocalDate();
	}

	public boolean estaEntre(LocalDate inicio, LocalDate fin) {
		if (inicio != null && fin != null && inicio.isAfter(fin)) { 
			throw new IllegalArgumentException("Intervalo de fechas inválido."); 
		}
	    
		LocalDate fechaGasto = fecha.toLocalDate();
	    if (inicio != null && fechaGasto.isBefore(inicio)) {
	        return false;
	    }
	    if (fin != null && fechaGasto.isAfter(fin)) {
	        return false;
	    }
	    
	    return true;
	}
	
	
	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		Gasto other = (Gasto) o;
		
		if (this.id != null || other.id != null) {
			return Objects.equals(this.id, other.id);
		}
		
		return Double.compare(other.cantidad, cantidad) == 0
				&& Objects.equals(fecha, other.fecha)
				&& Objects.equals(descripcion, other.descripcion)
				&& Objects.equals(categoria, other.categoria);
	}

	@Override
	public int hashCode() {
		return (id != null)
				? Objects.hash(getClass(), id)
				: Objects.hash(getClass(), cantidad, fecha, descripcion, categoria);
	}
	 
	@Override
	public String toString() {
	    return String.format("%s | %s | %.2f € | %s",
	    		fecha.toLocalDate(), categoria.getNombre(), cantidad, descripcion);
	}
}
