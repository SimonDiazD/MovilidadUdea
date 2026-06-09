package edu.udea.movilidad.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edu.udea.movilidad.dto.ProcessingStepDTO;
import edu.udea.movilidad.model.Movimiento;
import edu.udea.movilidad.model.TrajectoryFrame;
import edu.udea.movilidad.model.Trayectoria;
import edu.udea.movilidad.service.DataSetService;
import edu.udea.movilidad.service.TrajectoryService;

@RestController
@RequestMapping("/api/trayectoria")
public class TrayectoriaController {

    private final DataSetService datasetService;
    private final TrajectoryService trajectoryService;

    public TrayectoriaController(DataSetService datasetService, TrajectoryService trajectoryService) {
        this.datasetService = datasetService;
        this.trajectoryService = trajectoryService;
    }


    @GetMapping("/secuencias")
    public ResponseEntity<List<Trayectoria>> obtenerSecuencias() {
        List<Movimiento> movimientos = datasetService.obtenerMovimientos();
        return ResponseEntity.ok(trajectoryService.construirTrayectorias(movimientos));
    }

    @GetMapping("/frames")
    public ResponseEntity<List<TrajectoryFrame>> obtenerFrames() {
        List<Movimiento> movimientos = datasetService.obtenerMovimientos();
        return ResponseEntity.ok(trajectoryService.generarFramesVisuales(movimientos));
    }

    @GetMapping("/processing-steps")
    public ResponseEntity<List<ProcessingStepDTO>> obtenerProcessingSteps() {
        List<Movimiento> movimientos = datasetService.obtenerMovimientos();
        return ResponseEntity.ok(trajectoryService.generarProcessingSteps(movimientos));
    }

}
