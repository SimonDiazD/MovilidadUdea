package edu.udea.movilidad.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import edu.udea.movilidad.dto.StatusDTO;
import edu.udea.movilidad.service.DataSetService;
import edu.udea.movilidad.model.Movimiento;

@RestController
@RequestMapping("/api/movilidad")

public class MovilidadController {

    private final DataSetService datasetService;

    public MovilidadController(DataSetService datasetService) {
        this.datasetService = datasetService;
    }

    @GetMapping("/status")
    public StatusDTO obtenerStatus() {
        List<Movimiento> movimientos = datasetService.obtenerMovimientos();
        String status = movimientos.isEmpty() ? "EMPTY" : "READY";
        return new StatusDTO(status, movimientos.size());
    }

    @GetMapping("/movimientos")
    public List<Movimiento> obtenerMovimientos() {
        return datasetService.obtenerMovimientos();
    }

    
    @PostMapping("/upload")
    public ResponseEntity<List<Movimiento>> uploadFile(@RequestParam("file") MultipartFile file) {
        List<Movimiento> movimientos = datasetService.cargarDataset(file);
        return ResponseEntity.ok(movimientos);
    }


}
