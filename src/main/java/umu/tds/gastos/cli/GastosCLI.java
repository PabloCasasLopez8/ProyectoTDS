package umu.tds.gastos.cli;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

import umu.tds.gastos.controlador.ControladorGastos;
import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.Gasto;

public class GastosCLI {
	
	private final ControladorGastos controlador;
	private final Scanner scanner;
	
	public GastosCLI(Scanner scanner) {
		this.controlador = ControladorGastos.getInstance();
		this.scanner = scanner;
	}
	
	public static void main(String[] args) {
		try (Scanner scanner = new Scanner(System.in)) {
			new GastosCLI(scanner).ejecutar();
		}
	}
	
	public void ejecutar() {
		boolean salir = false;
		System.out.println("=== Gestión de Gastos (Línea de Comandos) ===");
		while (!salir) {
			mostrarMenu();
			String opcion = leerLinea("Elige una opción: ");
			try {
				switch (opcion) {
					case "1" -> listarGastos();
					case "2" -> registrarGasto();
					case "3" -> modificarGasto();
					case "4" -> borrarGasto();
					case "5" -> crearCategoria();
					case "0" -> salir = true;
					default -> System.out.println("Opción no válida.");
				}
			} catch (IllegalArgumentException | IllegalStateException e) {
				System.out.println("Error: " + e.getMessage());
			}
		}
		System.out.println("¡Intenta ahorrar lo máximo posible!");
	}
	
	private void mostrarMenu() {
		System.out.println();
		System.out.println("1. Mostrar todos los gastos");
		System.out.println("2. Registrar un nuevo gasto");
		System.out.println("3. Modificar un gasto");
		System.out.println("4. Borrar un gasto");
		System.out.println("5. Crear una nueva categoría");
		System.out.println("0. Salir");
	}
	
	// ------- FUNCIONALIDADES DEL MENÚ ---------
	
	private void listarGastos() {
		List<Gasto> gastos = controlador.listarGastos();
		
		if (gastos.isEmpty()) {
			System.out.println("No hay ningún gasto registrado.");
			return;
		}
		
		System.out.println("----- GASTOS REGISTRADOS -----");
		gastos.forEach(g -> System.out.printf("[%d] %s%n", g.getId(), g));
		System.out.printf("Total: %.2f €%n", controlador.calcularTotal(gastos));
	}
	
	private void registrarGasto() {
		double cantidad = leerDouble("Cantidad (€): ");
		Categoria categoria = seleccionarCategoria(null);
		LocalDateTime fecha = leerFecha("Fecha (dd/MM/yyyy, Enter para hoy): ", LocalDateTime.now());
		String descripcion = leerLinea("Descripción (opcional): ");
		
		Gasto creado = controlador.registrarGasto(cantidad, categoria, fecha, descripcion);
		
		System.out.printf("Gasto registrado correctamente con ID [%d]: %s%n", creado.getId(), creado);
	}
	
	private void modificarGasto() {
		if (controlador.listarGastos().isEmpty()) {
			System.out.println("No hay gastos registrados para modificar.");
			return;
		}
		
		listarGastos();
		
		int id = leerEntero("ID del gasto a modificar: ");
	
		Optional<Gasto> gastoAModificar = controlador.buscarGastoPorId(id);
		if (gastoAModificar.isEmpty()) {
			System.out.println("No existe ningún gasto con ID " + id + ".");
			return;
		}
		
		Gasto actual = gastoAModificar.get();
		
		System.out.println("Pulsa Enter para mantener el valor actual.");
	
		double cantidad = leerDoubleOpcional(String.format("Nueva cantidad [%.2f]: ", actual.getCantidad()), actual.getCantidad());
		Categoria categoria = seleccionarCategoria(actual.getCategoria());
		
		DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy");
		LocalDateTime fecha = leerFecha(
				String.format("Nueva fecha dd/MM/yyyy [%s]: ", actual.getFechaLocal().format(formatoFecha)),
				actual.getFecha());
		
		String entradaDesc = leerLinea(String.format("Nueva descripción [%s]: ", actual.getDescripcion()));
		String descripcion = entradaDesc.isEmpty() ? actual.getDescripcion() : entradaDesc;
		
		Gasto actualizado = controlador.editarGasto(id, cantidad, categoria, fecha, descripcion);
		System.out.println("Gasto actualizado: " + actualizado);
	}
	
	private void borrarGasto() {
		if (controlador.listarGastos().isEmpty()) {
			System.out.println("No hay gastos registrados, por lo que no se puede borrar ninguno.");
			return;
		}
		
		listarGastos();
		
		int id = leerEntero("ID del gasto a borrar: ");
		
		Optional<Gasto> gastoAEliminar = controlador.buscarGastoPorId(id);
		if (gastoAEliminar.isEmpty()) {
			System.out.println("No existe ningún gasto con ID " + id + ".");
			return;
		}
		
		System.out.println("Gasto seleccionado: " + gastoAEliminar.get());
		
		String confirmacion = leerLinea("¿Seguro que quieres borrarlo? (s/n): ");
		if (confirmacion.equalsIgnoreCase("s")) {
			controlador.eliminarGasto(id);
			System.out.println("Gasto borrado correctamente.");
		} else {
			System.out.println("Borrado cancelado.");
		}
		
	}
	
	private void crearCategoria() {
		System.out.println("Categorías actuales:");
		controlador.listarCategorias()
				   .forEach(c -> System.out.println("  - " + c.getNombre()));
		
		String nombre = leerLinea("Nombre de la nueva categoría: ");
		
		Categoria creada = controlador.crearCategoria(nombre);
		System.out.println("Categoría creada: " + creada.getNombre());
	}
	
	//----------FUNCIONES AUXILIARES-----------
	
	private Categoria seleccionarCategoria(Categoria categoria) {
		List<Categoria> categorias = controlador.listarCategorias();
		
		System.out.println("Categorías disponibles:");
		categorias.forEach(c -> System.out.printf("  [%d] %s%n", c.getId(), c.getNombre()));
		
		int idElegido;
		if (categoria == null) {
			idElegido = leerEntero("Elige el ID de categoría: ");
		} 
		else {
			String entrada = leerLinea(String.format("Elige ID de categoría [%s, Enter para mantener]: ", categoria.getNombre()));
			if (entrada.isEmpty()) {
				return categoria;
			}
			
			try {
				idElegido = Integer.parseInt(entrada);
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("Debes introducir un número entero válido.");
			}
		}
		
		return categorias.stream()
						 .filter(c -> c.getId() == idElegido)
						 .findFirst()
						 .orElseThrow(() -> 
						 new IllegalArgumentException("No existe ninguna categoría con ID " + idElegido + "."));
	}

	private int leerEntero(String string) {
		try {
			return Integer.parseInt(leerLinea(string));
		} catch(NumberFormatException e) {
			throw new IllegalArgumentException("Hay que introducir un número válido");
		}
	}
	
	private double leerDouble(String string) {
		String entrada = leerLinea(string).replace(',', '.');
		try {
			return Double.parseDouble(entrada);
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("Debes introducir un número válido.");
		}
	}
	
	private double leerDoubleOpcional(String string, double cantidad) {
		String entrada = leerLinea(string);
		if (entrada.isEmpty()) {
			return cantidad;
		}
		
		try {
			return Double.parseDouble(entrada.replace(',', '.'));
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("Debes introducir un número válido.");
		}
	}
	
	private LocalDateTime leerFecha(String string, LocalDateTime fecha) {
		String entrada = leerLinea(string);
		if (entrada.isEmpty()) {
			return fecha;
		}
		
		try {
			DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy");
			
			return LocalDate.parse(entrada, formatoFecha).atStartOfDay();
		} catch (DateTimeParseException e) {
			throw new IllegalArgumentException("Formato de fecha inválido. Usa dd/MM/yyyy (ej. 28/12/2026).");
		}	
	}
	
	private String leerLinea(String string) {
		System.out.print(string);
		return scanner.nextLine().trim();
	}
	
}
