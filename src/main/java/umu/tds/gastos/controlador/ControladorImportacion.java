package umu.tds.gastos.controlador;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import umu.tds.gastos.importador.CreadorImportador;
import umu.tds.gastos.importador.GastoImportado;
import umu.tds.gastos.importador.ImportacionException;
import umu.tds.gastos.importador.RegistroImportadores;
import umu.tds.gastos.importador.ResultadoImportacion;
import umu.tds.gastos.model.Categoria;
import umu.tds.gastos.model.CuentaCompartida;
import umu.tds.gastos.model.Persona;

public class ControladorImportacion {

	private static final String PAGADOR_USUARIO_POR_DEFECTO = "Me";

	private static ControladorImportacion instancia;

	private final RegistroImportadores registroImportadores;
	private final ControladorGastos controladorGastos;
	private final ControladorCuentasCompartidas controladorCuentas;

	private ControladorImportacion(RegistroImportadores registroImportadores,
			ControladorGastos controladorGastos,
			ControladorCuentasCompartidas controladorCuentas) {
		this.registroImportadores = Objects.requireNonNull(registroImportadores, "El registro de importadores no puede ser nulo.");
		this.controladorGastos = Objects.requireNonNull(controladorGastos, "El controlador de gastos no puede ser nulo.");
		this.controladorCuentas = Objects.requireNonNull(controladorCuentas, "El controlador de cuentas compartidas no puede ser nulo.");
	}

	public static ControladorImportacion getInstance() {
		if (instancia == null) {
			instancia = new ControladorImportacion(
					RegistroImportadores.getInstance(),
					ControladorGastos.getInstance(),
					ControladorCuentasCompartidas.getInstance()
			);
		}
		return instancia;
	}

	public static void inicializar(RegistroImportadores registroImportadores,
			ControladorGastos controladorGastos,
			ControladorCuentasCompartidas controladorCuentas) {
		Objects.requireNonNull(registroImportadores, "El registro de importadores no puede ser nulo.");
		Objects.requireNonNull(controladorGastos, "El controlador de gastos no puede ser nulo.");
		Objects.requireNonNull(controladorCuentas, "El controlador de cuentas compartidas no puede ser nulo.");
		if (instancia != null) {
			throw new IllegalStateException("ControladorImportacion ya ha sido inicializado.");
		}
		instancia = new ControladorImportacion(registroImportadores, controladorGastos, controladorCuentas);
	}

	public List<String> listarFormatosDisponibles() {
		return registroImportadores.listarFormatosDisponibles();
	}

	public ResultadoImportacion importarFichero(Path rutaFichero) {
		Objects.requireNonNull(rutaFichero, "La ruta del fichero no puede ser nula.");
		CreadorImportador creador = registroImportadores.detectarCreador(rutaFichero);
		return ejecutarImportacion(creador, rutaFichero);
	}

	public ResultadoImportacion importarFichero(Path rutaFichero, String nombreFormato) {
		Objects.requireNonNull(rutaFichero, "La ruta del fichero no puede ser nula.");
		CreadorImportador creador = registroImportadores.buscarPorFormato(nombreFormato)
				.orElseThrow(() -> new ImportacionException("Formato de importación desconocido: " + nombreFormato));
		return ejecutarImportacion(creador, rutaFichero);
	}

	private ResultadoImportacion ejecutarImportacion(CreadorImportador creador, Path rutaFichero) {
		List<GastoImportado> registros = creador.importarGastos(rutaFichero);

		int personalesImportados = importarGastosPersonales(registros);

		List<String> avisos = new ArrayList<>();
		int[] contadoresCompartidos = importarGastosCompartidos(registros, avisos);

		return new ResultadoImportacion(
				creador.getNombreFormato(),
				personalesImportados,
				contadoresCompartidos[0],
				contadoresCompartidos[1],
				avisos
		);
	}

	private int importarGastosPersonales(List<GastoImportado> registros) {
		List<GastoImportado> personales = registros.stream()
				.filter(GastoImportado::esPersonal)
				.toList();

		int importados = 0;
		for (GastoImportado gasto : personales) {
			Categoria categoria = controladorGastos.obtenerOCrearCategoria(gasto.getNombreCategoria());
			controladorGastos.registrarGasto(
					gasto.getCantidad(),
					categoria,
					gasto.getFecha(),
					gasto.getDescripcion()
			);
			importados++;
		}
		return importados;
	}

	private int[] importarGastosCompartidos(List<GastoImportado> registros, List<String> avisos) {
		Map<String, List<GastoImportado>> gastosPorCuenta = registros.stream()
				.filter(g -> !g.esPersonal())
				.collect(Collectors.groupingBy(
						GastoImportado::getCuenta,
						LinkedHashMap::new,
						Collectors.toList()
				));

		int gastosImportados = 0;
		int cuentasCreadas = 0;

		for (Map.Entry<String, List<GastoImportado>> entrada : gastosPorCuenta.entrySet()) {
			String nombreCuenta = entrada.getKey();
			List<GastoImportado> gastosCuenta = entrada.getValue();

			Optional<CuentaCompartida> cuentaOpt = controladorCuentas.buscarCuentaPorNombre(nombreCuenta);
			CuentaCompartida cuenta;

			if (cuentaOpt.isPresent()) {
				cuenta = cuentaOpt.get();
			} else {
				Optional<CuentaCompartida> nueva = crearCuentaEquitativaDesdeGastos(nombreCuenta, gastosCuenta, avisos);
				if (nueva.isEmpty()) {
					continue;
				}
				cuenta = nueva.get();
				cuentasCreadas++;
			}

			for (GastoImportado gasto : gastosCuenta) {
				Persona pagador = new Persona(gasto.getPagador());
				if (!cuenta.contienePersona(pagador)) {
					avisos.add(String.format(
							"Omitido gasto en '%s': el pagador '%s' no pertenece a la cuenta existente.",
							nombreCuenta, gasto.getPagador()));
					continue;
				}
				Categoria categoria = controladorGastos.obtenerOCrearCategoria(gasto.getNombreCategoria());
				controladorCuentas.registrarGastoCompartido(
						cuenta.getId(),
						gasto.getCantidad(),
						categoria,
						gasto.getFecha(),
						gasto.getDescripcion(),
						pagador
				);
				gastosImportados++;
			}
		}

		return new int[] { gastosImportados, cuentasCreadas };
	}

	private Optional<CuentaCompartida> crearCuentaEquitativaDesdeGastos(String nombreCuenta,
			List<GastoImportado> gastosCuenta, List<String> avisos) {
		List<String> nombresPersonas = gastosCuenta.stream()
				.map(GastoImportado::getPagador)
				.map(Persona::new)
				.distinct()
				.map(Persona::getNombre)
				.collect(Collectors.toCollection(ArrayList::new));

		if (nombresPersonas.size() < 2) {
			boolean yaEstaUsuario = nombresPersonas.stream()
					.anyMatch(n -> n.equalsIgnoreCase(PAGADOR_USUARIO_POR_DEFECTO));
			if (!yaEstaUsuario) {
				nombresPersonas.add(PAGADOR_USUARIO_POR_DEFECTO);
			} else {
				avisos.add(String.format(
						"No se pudo crear la cuenta '%s': se necesitan al menos 2 personas distintas.",
						nombreCuenta));
				return Optional.empty();
			}
		}

		return Optional.of(controladorCuentas.crearCuentaEquitativa(nombreCuenta, nombresPersonas));
	}

}