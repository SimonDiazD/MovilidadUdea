package edu.udea.movilidad.pipeline.mapreduce;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

import edu.udea.movilidad.dto.ProcessingStepDTO;
import edu.udea.movilidad.dto.ReduceResultDTO;
import edu.udea.movilidad.dto.ShuffleGroupDTO;

@Service
public class ReducerService {

    public List<ReduceResultDTO> reduce(List<ShuffleGroupDTO> grouped) {
        if (grouped == null || grouped.isEmpty()) {
            return Collections.emptyList();
        }

        List<ReduceResultDTO> result = new ArrayList<>();

        for (ShuffleGroupDTO group : grouped) {
            if (group == null || group.getKey() == null || group.getKey().isBlank()) {
                continue;
            }

            List<Integer> values = group.getValues();
            if (values == null || values.isEmpty()) {
                continue;
            }

            int total = values.stream()
                    .filter(java.util.Objects::nonNull)
                    .mapToInt(Integer::intValue)
                    .sum();
            result.add(new ReduceResultDTO(group.getKey(), total));
        }

        return result;
    }

    public ProcessingStepDTO generarStepReduce(List<ReduceResultDTO> reduced, int order) {
        return new ProcessingStepDTO("REDUCER", reduced, order);
    }
}