package edu.udea.movilidad.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edu.udea.movilidad.dto.ProcessingStepDTO;
import edu.udea.movilidad.model.Movimiento;
import edu.udea.movilidad.model.Trayectoria;
import edu.udea.movilidad.pipeline.mapreduce.MapReducePipelineService;
import edu.udea.movilidad.service.DataSetService;
import edu.udea.movilidad.service.TrajectoryService;

@RestController
@RequestMapping("/api/mapreduce")
public class MapReduceController {

    private final DataSetService datasetService;
    private final TrajectoryService trajectoryService;
    private final MapReducePipelineService pipelineService;

    public MapReduceController(
            DataSetService datasetService,
            TrajectoryService trajectoryService,
            MapReducePipelineService pipelineService) {
        this.datasetService = datasetService;
        this.trajectoryService = trajectoryService;
        this.pipelineService = pipelineService;
    }

    @GetMapping
    public ResponseEntity<List<ProcessingStepDTO>> obtenerPipelineMapReduce() {
        List<Movimiento> movimientos = datasetService.obtenerMovimientos();
        List<Trayectoria> trayectorias = trajectoryService.construirTrayectorias(movimientos);

        return ResponseEntity.ok(pipelineService.ejecutarPipeline(trayectorias));
    }
}