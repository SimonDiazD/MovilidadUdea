package edu.udea.movilidad.pipeline.mapreduce;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

import edu.udea.movilidad.dto.MapperOutputDTO;
import edu.udea.movilidad.dto.ProcessingStepDTO;
import edu.udea.movilidad.model.Transicion;

@Service
public class MapperService {

    public List<MapperOutputDTO> map(List<Transicion> transiciones) {
        if (transiciones == null || transiciones.isEmpty()) {
            return Collections.emptyList();
        }

        List<MapperOutputDTO> mapped = new ArrayList<>();

        for (Transicion transicion : transiciones) {
            if (transicion == null || transicion.getOrigen() == null || transicion.getDestino() == null) {
                continue;
            }

            String key = transicion.getOrigen().name() + "->" + transicion.getDestino().name();
            if (key.isBlank()) {
                continue;
            }

            mapped.add(new MapperOutputDTO(key, 1));
        }

        return mapped;
    }

    public ProcessingStepDTO generarStepMap(List<MapperOutputDTO> mapped, int order) {
        return new ProcessingStepDTO("MAPPER", mapped, order);
    }
}