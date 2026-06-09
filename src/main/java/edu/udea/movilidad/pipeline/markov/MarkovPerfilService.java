package edu.udea.movilidad.pipeline.markov;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import edu.udea.movilidad.dto.ProcessingStepDTO;
import edu.udea.movilidad.dto.ReduceResultDTO;
import edu.udea.movilidad.model.Movimiento;
import edu.udea.movilidad.model.TipoEstudiante;
import edu.udea.movilidad.model.Trayectoria;
import edu.udea.movilidad.pipeline.mapreduce.MapReducePipelineService;
import edu.udea.movilidad.service.DataSetService;
import edu.udea.movilidad.service.TrajectoryService;

@Service
public class MarkovPerfilService {

    private final DataSetService datasetService;
    private final TrajectoryService trajectoryService;
    private final MapReducePipelineService mapReducePipelineService;
    private final MarkovPipelineService markovPipelineService;

    public MarkovPerfilService(
            DataSetService datasetService,
            TrajectoryService trajectoryService,
            MapReducePipelineService mapReducePipelineService,
            MarkovPipelineService markovPipelineService) {
        this.datasetService = datasetService;
        this.trajectoryService = trajectoryService;
        this.mapReducePipelineService = mapReducePipelineService;
        this.markovPipelineService = markovPipelineService;
    }

    public List<String> obtenerPerfiles() {
        List<Movimiento> movimientos = datasetService.obtenerMovimientos();
        if (movimientos == null || movimientos.isEmpty()) {
            return Collections.emptyList();
        }

        return movimientos.stream()
                .map(Movimiento::getPerfil)
                .filter(Objects::nonNull)
                .distinct()
                .map(TipoEstudiante::name)
                .sorted()
                .collect(Collectors.toList());
    }

    public List<ProcessingStepDTO> ejecutarMarkovPipelinePorPerfil(String nombrePerfil) {
        TipoEstudiante tipo = parsearPerfil(nombrePerfil);

        List<Movimiento> movimientos = datasetService.obtenerMovimientos();
        if (movimientos == null || movimientos.isEmpty()) {
            return Collections.emptyList();
        }

        List<Movimiento> movimientosFiltrados = movimientos.stream()
                .filter(m -> m.getPerfil() == tipo)
                .collect(Collectors.toList());

        if (movimientosFiltrados.isEmpty()) {
            return Collections.emptyList();
        }

        List<Trayectoria> trayectorias = trajectoryService.construirTrayectorias(movimientosFiltrados);
        if (trayectorias.isEmpty()) {
            return Collections.emptyList();
        }

        List<ReduceResultDTO> reduceResults = mapReducePipelineService.ejecutarReduccionDirecta(trayectorias);
        if (reduceResults.isEmpty()) {
            return Collections.emptyList();
        }

        return markovPipelineService.construirStepsDesdeReduceResults(reduceResults);
    }

    private TipoEstudiante parsearPerfil(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del perfil no puede estar vacío");
        }

        try {
            return TipoEstudiante.valueOf(nombre.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            String validos = String.join(", ",
                    java.util.Arrays.stream(TipoEstudiante.values())
                            .map(TipoEstudiante::name)
                            .collect(Collectors.toList()));
            throw new IllegalArgumentException(
                    "Perfil inválido: '" + nombre + "'. Valores válidos: " + validos);
        }
    }
}
