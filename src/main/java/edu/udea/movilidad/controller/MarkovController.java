package edu.udea.movilidad.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edu.udea.movilidad.dto.ProcessingStepDTO;
import edu.udea.movilidad.pipeline.markov.MarkovPerfilService;
import edu.udea.movilidad.pipeline.markov.MarkovPipelineService;

@RestController
@RequestMapping({"/api/markov", "/api/movilidad/markov"})
public class MarkovController {

    private final MarkovPipelineService markovPipelineService;
    private final MarkovPerfilService markovPerfilService;

    public MarkovController(
            MarkovPipelineService markovPipelineService,
            MarkovPerfilService markovPerfilService) {
        this.markovPipelineService = markovPipelineService;
        this.markovPerfilService = markovPerfilService;
    }

    @GetMapping
    public ResponseEntity<List<ProcessingStepDTO>> obtenerPipelineMarkov() {
        return ResponseEntity.ok(markovPipelineService.ejecutarMarkovPipeline());
    }

    @GetMapping("/perfiles")
    public ResponseEntity<List<String>> obtenerPerfiles() {
        return ResponseEntity.ok(markovPerfilService.obtenerPerfiles());
    }

    @GetMapping("/perfil/{nombre}")
    public ResponseEntity<List<ProcessingStepDTO>> obtenerPipelinePorPerfil(
            @PathVariable String nombre) {
        return ResponseEntity.ok(markovPerfilService.ejecutarMarkovPipelinePorPerfil(nombre));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> manejarPerfilInvalido(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }
}