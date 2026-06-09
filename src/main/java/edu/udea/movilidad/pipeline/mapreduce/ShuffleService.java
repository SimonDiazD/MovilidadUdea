package edu.udea.movilidad.pipeline.mapreduce;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import edu.udea.movilidad.dto.MapperOutputDTO;
import edu.udea.movilidad.dto.ProcessingStepDTO;
import edu.udea.movilidad.dto.ShuffleGroupDTO;

@Service
public class ShuffleService {

    public List<ShuffleGroupDTO> shuffle(List<MapperOutputDTO> mapped) {
        if (mapped == null || mapped.isEmpty()) {
            return Collections.emptyList();
        }

        Map<String, List<Integer>> grouped = new LinkedHashMap<>();

        for (MapperOutputDTO output : mapped) {
            if (output == null || output.getKey() == null || output.getKey().isBlank()) {
                continue;
            }

            Integer value = output.getValue();
            if (value == null) {
                continue;
            }

            grouped.computeIfAbsent(output.getKey(), key -> new ArrayList<>()).add(value);
        }

        List<ShuffleGroupDTO> result = new ArrayList<>();
        grouped.forEach((key, values) -> result.add(new ShuffleGroupDTO(key, values)));
        return result;
    }

    public ProcessingStepDTO generarStepShuffle(List<ShuffleGroupDTO> grouped, int order) {
        return new ProcessingStepDTO("SHUFFLE", grouped, order);
    }
}