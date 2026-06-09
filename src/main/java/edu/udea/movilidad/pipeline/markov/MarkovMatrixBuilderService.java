package edu.udea.movilidad.pipeline.markov;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import edu.udea.movilidad.dto.ProcessingStepDTO;
import edu.udea.movilidad.dto.ReduceResultDTO;
import edu.udea.movilidad.dto.TransitionFrequencyDTO;
import edu.udea.movilidad.model.NodoCampus;

@Service
public class MarkovMatrixBuilderService {

    private static final Logger log = LoggerFactory.getLogger(MarkovMatrixBuilderService.class);

    public List<TransitionFrequencyDTO> construirMatrizFrecuencia(List<ReduceResultDTO> reduceResults) {
        if (reduceResults == null || reduceResults.isEmpty()) {
            return Collections.emptyList();
        }

        List<TransitionFrequencyDTO> frequencies = new ArrayList<>();

        for (ReduceResultDTO reduceResult : reduceResults) {
            if (reduceResult == null || reduceResult.getKey() == null || reduceResult.getKey().isBlank()) {
                continue;
            }

            Integer total = reduceResult.getTotal();
            if (total == null || total <= 0) {
                log.warn("Frecuencia inválida para la transición: {}, se omite", reduceResult.getKey());
                continue;
            }

            String[] parts = reduceResult.getKey().split("->");
            if (parts.length != 2) {
                log.warn("Formato inválido de clave de transición: {}, se omite", reduceResult.getKey());
                continue;
            }

            try {
                NodoCampus from = NodoCampus.valueOf(parts[0].trim().toUpperCase(Locale.ROOT));
                NodoCampus to = NodoCampus.valueOf(parts[1].trim().toUpperCase(Locale.ROOT));
                frequencies.add(new TransitionFrequencyDTO(from, to, total));
            } catch (IllegalArgumentException e) {
                log.warn("Nodo de campus inválido en transición: {}, se omite", reduceResult.getKey());
            }
        }

        return frequencies;
    }

    public ProcessingStepDTO generarStepFrecuenciaMatrix(List<TransitionFrequencyDTO> frequencies, int order) {
        return new ProcessingStepDTO("FREQUENCY_MATRIX", frequencies, order);
    }
}