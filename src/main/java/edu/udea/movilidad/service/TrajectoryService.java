package edu.udea.movilidad.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import edu.udea.movilidad.dto.ProcessingStepDTO;
import edu.udea.movilidad.model.Movimiento;
import edu.udea.movilidad.model.NodoCampus;
import edu.udea.movilidad.model.TrajectoryFrame;
import edu.udea.movilidad.model.Trayectoria;

@Service
public class TrajectoryService {

	public Map<String, List<Movimiento>> agruparPorEstudiante(List<Movimiento> movimientos) {
		return movimientos.stream()
				.collect(Collectors.groupingBy(
						Movimiento::getEstudianteId,
						LinkedHashMap::new,
						Collectors.toList()));
	}

	public Map<String, List<Movimiento>> ordenarCronologicamente(Map<String, List<Movimiento>> movimientosAgrupados) {
		Map<String, List<Movimiento>> ordenados = new LinkedHashMap<>();

		movimientosAgrupados.forEach((estudianteId, movimientos) -> {
			List<Movimiento> secuenciaOrdenada = new ArrayList<>(movimientos);
			secuenciaOrdenada.sort((a, b) -> a.getTimestamp().compareTo(b.getTimestamp()));
			ordenados.put(estudianteId, secuenciaOrdenada);
		});

		return ordenados;
	}

	public Map<String, List<NodoCampus>> reconstruirSecuencias(List<Movimiento> movimientos) {
		Map<String, List<Movimiento>> agrupados = ordenarCronologicamente(agruparPorEstudiante(movimientos));
		Map<String, List<NodoCampus>> secuencias = new LinkedHashMap<>();

		agrupados.forEach((estudianteId, secuenciaMovimientos) -> {
			List<NodoCampus> nodos = secuenciaMovimientos.stream()
					.map(Movimiento::getUbicacion)
					.collect(Collectors.toList());
			secuencias.put(estudianteId, nodos);
		});

		return secuencias;
	}

	public Map<String, List<TrajectoryFrame>> generarTrayectorias(List<Movimiento> movimientos) {
		Map<String, List<Movimiento>> agrupados = ordenarCronologicamente(agruparPorEstudiante(movimientos));
		Map<String, List<TrajectoryFrame>> trayectorias = new LinkedHashMap<>();

		agrupados.forEach((estudianteId, secuenciaMovimientos) -> {
			List<TrajectoryFrame> frames = new ArrayList<>();
			int paso = 1;

			for (Movimiento movimiento : secuenciaMovimientos) {
				frames.add(new TrajectoryFrame(estudianteId, movimiento.getUbicacion(), paso));
				paso++;
			}

			trayectorias.put(estudianteId, frames);
		});

		return trayectorias;
	}

	public List<TrajectoryFrame> generarFramesVisuales(List<Movimiento> movimientos) {
		return generarTrayectorias(movimientos).values().stream()
				.flatMap(List::stream)
				.collect(Collectors.toList());
	}

	public List<ProcessingStepDTO> generarProcessingSteps(List<Movimiento> movimientos) {
		Map<String, List<Movimiento>> agrupados = agruparPorEstudiante(movimientos);
		Map<String, List<Movimiento>> ordenados = ordenarCronologicamente(agrupados);

		Map<String, List<NodoCampus>> secuencias = new LinkedHashMap<>();
		Map<String, List<TrajectoryFrame>> trayectorias = new LinkedHashMap<>();
		List<TrajectoryFrame> frames = new ArrayList<>();

		ordenados.forEach((estudianteId, secuenciaMovimientos) -> {
			List<NodoCampus> nodos = secuenciaMovimientos.stream()
					.map(Movimiento::getUbicacion)
					.collect(Collectors.toList());
			secuencias.put(estudianteId, nodos);

			List<TrajectoryFrame> trajectoryFrames = new ArrayList<>();
			int paso = 1;
			for (Movimiento movimiento : secuenciaMovimientos) {
				TrajectoryFrame frame = new TrajectoryFrame(estudianteId, movimiento.getUbicacion(), paso);
				trajectoryFrames.add(frame);
				frames.add(frame);
				paso++;
			}
			trayectorias.put(estudianteId, trajectoryFrames);
		});

		List<ProcessingStepDTO> steps = new ArrayList<>();
		steps.add(new ProcessingStepDTO("groupedByStudentId", agrupados, 1));
		steps.add(new ProcessingStepDTO("sortedByTimestamp", ordenados, 2));
		steps.add(new ProcessingStepDTO("nodeSequences", secuencias, 3));
		steps.add(new ProcessingStepDTO("trajectories", trayectorias, 4));
		steps.add(new ProcessingStepDTO("visualFrames", frames, 5));
		return steps;
	}

	public List<Trayectoria> construirTrayectorias(List<Movimiento> movimientos) {
		if (movimientos == null || movimientos.isEmpty()) {
			return new ArrayList<>();
		}

		Map<String, List<NodoCampus>> secuencias = reconstruirSecuencias(movimientos);
		Map<String, Movimiento> movimientoPorEstudiante = movimientos.stream()
				.filter(movimiento -> movimiento.getEstudianteId() != null && !movimiento.getEstudianteId().isBlank())
				.collect(Collectors.toMap(
						Movimiento::getEstudianteId,
						movimiento -> movimiento,
						(existing, replacement) -> existing,
						LinkedHashMap::new));

		List<Trayectoria> trayectorias = new ArrayList<>();
		secuencias.forEach((estudianteId, nodos) -> {
			Movimiento movimientoBase = movimientoPorEstudiante.get(estudianteId);
			if (movimientoBase == null || nodos == null || nodos.isEmpty()) {
				return;
			}

			List<String> secuenciaNodos = nodos.stream().map(NodoCampus::name).collect(Collectors.toList());
			trayectorias.add(new Trayectoria(estudianteId, movimientoBase.getPerfil(), secuenciaNodos));
		});

		return trayectorias;
	}
}
