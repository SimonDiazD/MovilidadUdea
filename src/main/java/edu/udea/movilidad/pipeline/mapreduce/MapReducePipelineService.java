package edu.udea.movilidad.pipeline.mapreduce;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

import edu.udea.movilidad.dto.MapperOutputDTO;
import edu.udea.movilidad.dto.ProcessingStepDTO;
import edu.udea.movilidad.dto.ReduceResultDTO;
import edu.udea.movilidad.dto.ShuffleGroupDTO;
import edu.udea.movilidad.model.Trayectoria;
import edu.udea.movilidad.model.Transicion;
import edu.udea.movilidad.service.DataSetService;

@Service
public class MapReducePipelineService {

    private final TransitionBuilderService transitionBuilderService;
    private final MapperService mapperService;
    private final ShuffleService shuffleService;
    private final ReducerService reducerService;
    private final DataSetService datasetService;

    private List<ReduceResultDTO> cachedReduceResults;
    private long cachedDataVersion = -1;

    public MapReducePipelineService(
            TransitionBuilderService transitionBuilderService,
            MapperService mapperService,
            ShuffleService shuffleService,
            ReducerService reducerService,
            DataSetService datasetService) {
        this.transitionBuilderService = transitionBuilderService;
        this.mapperService = mapperService;
        this.shuffleService = shuffleService;
        this.reducerService = reducerService;
        this.datasetService = datasetService;
    }

    public List<ProcessingStepDTO> ejecutarPipeline(List<Trayectoria> trayectorias) {
        if (trayectorias == null || trayectorias.isEmpty()) {
            return Collections.emptyList();
        }

        List<ProcessingStepDTO> steps = new ArrayList<>();

        List<Transicion> transiciones = transitionBuilderService.generarTransiciones(trayectorias);
        steps.add(new ProcessingStepDTO("TRANSITIONS", transiciones, 1));

        List<MapperOutputDTO> mapped = mapperService.map(transiciones);
        steps.add(mapperService.generarStepMap(mapped, 2));

        List<ShuffleGroupDTO> shuffled = shuffleService.shuffle(mapped);
        steps.add(shuffleService.generarStepShuffle(shuffled, 3));

        List<ReduceResultDTO> reduced = ejecutarReduccion(shuffled);
        steps.add(reducerService.generarStepReduce(reduced, 4));

        return steps;
    }

    public List<ReduceResultDTO> obtenerResultadosReduccion(List<Trayectoria> trayectorias) {
        if (trayectorias == null || trayectorias.isEmpty()) {
            return Collections.emptyList();
        }

        long currentVersion = datasetService.getDataVersion();
        if (cachedReduceResults != null && cachedDataVersion == currentVersion) {
            return cachedReduceResults;
        }

        List<Transicion> transiciones = transitionBuilderService.generarTransiciones(trayectorias);
        List<MapperOutputDTO> mapped = mapperService.map(transiciones);
        List<ShuffleGroupDTO> shuffled = shuffleService.shuffle(mapped);
        List<ReduceResultDTO> reduced = ejecutarReduccion(shuffled);

        cachedReduceResults = reduced;
        cachedDataVersion = currentVersion;

        return reduced;
    }

    public List<ReduceResultDTO> ejecutarReduccionDirecta(List<Trayectoria> trayectorias) {
        if (trayectorias == null || trayectorias.isEmpty()) {
            return Collections.emptyList();
        }

        List<Transicion> transiciones = transitionBuilderService.generarTransiciones(trayectorias);
        List<MapperOutputDTO> mapped = mapperService.map(transiciones);
        List<ShuffleGroupDTO> shuffled = shuffleService.shuffle(mapped);
        return ejecutarReduccion(shuffled);
    }

    private List<ReduceResultDTO> ejecutarReduccion(List<ShuffleGroupDTO> grouped) {
        return reducerService.reduce(grouped);
    }
}