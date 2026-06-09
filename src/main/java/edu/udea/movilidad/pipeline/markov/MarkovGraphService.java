package edu.udea.movilidad.pipeline.markov;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

import edu.udea.movilidad.dto.GraphEdgeDTO;
import edu.udea.movilidad.dto.MarkovProbabilityDTO;

@Service
public class MarkovGraphService {

    public List<GraphEdgeDTO> construirGrafo(List<MarkovProbabilityDTO> probabilities) {
        if (probabilities == null || probabilities.isEmpty()) {
            return Collections.emptyList();
        }

        List<GraphEdgeDTO> edges = new ArrayList<>();

        for (MarkovProbabilityDTO probability : probabilities) {
            if (probability == null || probability.getFrom() == null || probability.getTo() == null) {
                continue;
            }

            Double weight = probability.getProbability();
            if (weight == null || Double.isNaN(weight) || Double.isInfinite(weight) || weight < 0.0d) {
                continue;
            }

            edges.add(new GraphEdgeDTO(
                    probability.getFrom().name(),
                    probability.getTo().name(),
                    weight));
        }

        return edges;
    }
}