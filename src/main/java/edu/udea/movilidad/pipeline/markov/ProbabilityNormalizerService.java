package edu.udea.movilidad.pipeline.markov;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import edu.udea.movilidad.dto.MarkovProbabilityDTO;
import edu.udea.movilidad.dto.TransitionFrequencyDTO;
import edu.udea.movilidad.model.NodoCampus;

@Service
public class ProbabilityNormalizerService {

    private static final double EPSILON = 0.0001d;
    private static final Logger log = LoggerFactory.getLogger(ProbabilityNormalizerService.class);

    public List<MarkovProbabilityDTO> normalizarProbabilidades(List<TransitionFrequencyDTO> frequencies) {
        if (frequencies == null || frequencies.isEmpty()) {
            return Collections.emptyList();
        }

        Map<NodoCampus, List<TransitionFrequencyDTO>> byOrigin = frequencies.stream()
                .filter(frequency -> frequency != null && frequency.getFrom() != null && frequency.getTo() != null)
                .collect(Collectors.groupingBy(
                        TransitionFrequencyDTO::getFrom,
                        LinkedHashMap::new,
                        Collectors.toList()));

        List<MarkovProbabilityDTO> probabilities = new ArrayList<>();

        byOrigin.forEach((origin, originFrequencies) -> {
            int total = originFrequencies.stream()
                    .map(TransitionFrequencyDTO::getFrequency)
                    .filter(java.util.Objects::nonNull)
                    .mapToInt(Integer::intValue)
                    .sum();

            if (total <= 0) {
                log.warn("No es posible normalizar probabilidades para {} con total cero, se omite", origin);
                return;
            }

            double rowSum = 0.0d;
            for (TransitionFrequencyDTO frequency : originFrequencies) {
                Integer rawFrequency = frequency.getFrequency();
                if (rawFrequency == null || rawFrequency < 0) {
                    log.warn("Frecuencia inválida para Markov: {}, se omite", frequency);
                    continue;
                }

                double probability = rawFrequency.doubleValue() / total;
                if (Double.isNaN(probability) || Double.isInfinite(probability) || probability < 0.0d) {
                    log.warn("Probabilidad inválida calculada para {}, se omite", frequency);
                    continue;
                }

                rowSum += probability;
                probabilities.add(new MarkovProbabilityDTO(frequency.getFrom(), frequency.getTo(), probability));
            }

            if (Math.abs(rowSum - 1.0d) > EPSILON) {
                log.warn("La fila Markov para {} no suma 1.0 (suma: {}), se normaliza forzadamente", origin, rowSum);
            }
        });

        return probabilities;
    }
}