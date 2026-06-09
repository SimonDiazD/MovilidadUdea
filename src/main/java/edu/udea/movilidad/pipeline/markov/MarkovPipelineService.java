package edu.udea.movilidad.pipeline.markov;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import edu.udea.movilidad.dto.GraphEdgeDTO;
import edu.udea.movilidad.dto.MarkovGraphPayloadDTO;
import edu.udea.movilidad.dto.MarkovProbabilityDTO;
import edu.udea.movilidad.dto.MarkovMatrixPayloadDTO;
import edu.udea.movilidad.dto.MarkovNodeDTO;
import edu.udea.movilidad.dto.ProcessingStepDTO;
import edu.udea.movilidad.dto.ReduceResultDTO;
import edu.udea.movilidad.dto.TransitionFrequencyDTO;
import edu.udea.movilidad.model.Movimiento;
import edu.udea.movilidad.model.NodoCampus;
import edu.udea.movilidad.model.Trayectoria;
import edu.udea.movilidad.pipeline.mapreduce.MapReducePipelineService;
import edu.udea.movilidad.service.DataSetService;
import edu.udea.movilidad.service.TrajectoryService;

@Service
public class MarkovPipelineService {

    private static final int TOP_EDGE_LIMIT = 10;
    private static final double MIN_EDGE_WEIGHT = 0.05d;

    private final DataSetService datasetService;
    private final TrajectoryService trajectoryService;
    private final MapReducePipelineService mapReducePipelineService;
    private final MarkovMatrixBuilderService matrixBuilderService;
    private final ProbabilityNormalizerService probabilityNormalizerService;
    private final MarkovGraphService graphService;

    public MarkovPipelineService(
            DataSetService datasetService,
            TrajectoryService trajectoryService,
            MapReducePipelineService mapReducePipelineService,
            MarkovMatrixBuilderService matrixBuilderService,
            ProbabilityNormalizerService probabilityNormalizerService,
            MarkovGraphService graphService) {
        this.datasetService = datasetService;
        this.trajectoryService = trajectoryService;
        this.mapReducePipelineService = mapReducePipelineService;
        this.matrixBuilderService = matrixBuilderService;
        this.probabilityNormalizerService = probabilityNormalizerService;
        this.graphService = graphService;
    }

    public List<ProcessingStepDTO> ejecutarMarkovPipeline() {
        List<Movimiento> movimientos = datasetService.obtenerMovimientos();
        if (movimientos == null || movimientos.isEmpty()) {
            return Collections.emptyList();
        }

        List<Trayectoria> trayectorias = trajectoryService.construirTrayectorias(movimientos);
        if (trayectorias.isEmpty()) {
            return Collections.emptyList();
        }

        List<ReduceResultDTO> reduceResults = mapReducePipelineService.obtenerResultadosReduccion(trayectorias);
        if (reduceResults.isEmpty()) {
            return Collections.emptyList();
        }

        return construirStepsDesdeReduceResults(reduceResults);
    }

    public List<ProcessingStepDTO> construirStepsDesdeReduceResults(List<ReduceResultDTO> reduceResults) {
        if (reduceResults == null || reduceResults.isEmpty()) {
            return Collections.emptyList();
        }

        List<ProcessingStepDTO> steps = new ArrayList<>();

        List<TransitionFrequencyDTO> frequencies = matrixBuilderService.construirMatrizFrecuencia(reduceResults);
        if (frequencies.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> labels = buildLabels();
        List<List<Integer>> matrix = buildFrequencyMatrix(labels, frequencies);
        List<GraphEdgeDTO> topEdges = buildTopEdges(frequencies);
        List<String> sinkNodes = buildSinkNodes(labels, frequencies);
        List<String> absorbingCandidates = buildAbsorbingCandidates(labels, frequencies);
        Map<String, Double> stationaryDistribution = buildStationaryDistribution(labels, frequencies);

        MarkovMatrixPayloadDTO matrixPayload = new MarkovMatrixPayloadDTO(
                matrix,
                labels,
                stationaryDistribution,
                topEdges,
                sinkNodes,
                absorbingCandidates,
                MIN_EDGE_WEIGHT);

        steps.add(new ProcessingStepDTO("FREQUENCY_MATRIX", matrixPayload, 1));

        List<MarkovProbabilityDTO> probabilities = probabilityNormalizerService.normalizarProbabilidades(frequencies);

        Map<String, Integer> totalsByOrigin = buildTotalsByOrigin(frequencies);
        List<Map<String, Object>> normalizationSnapshots = buildNormalizationSnapshots(
                probabilities,
                frequencies,
                totalsByOrigin);

        List<List<Double>> probMatrix = buildProbabilityMatrix(labels, probabilities);
        Map<String, Object> normalizationPayload = new LinkedHashMap<>();
        normalizationPayload.put("matrix", probMatrix);
        normalizationPayload.put("rows", probMatrix);
        normalizationPayload.put("labels", labels);
        normalizationPayload.put("items", normalizationSnapshots);
        normalizationPayload.put("stationaryDistribution", stationaryDistribution);
        normalizationPayload.put("topEdges", topEdges);
        normalizationPayload.put("sinkNodes", sinkNodes);
        normalizationPayload.put("absorbingCandidates", absorbingCandidates);
        normalizationPayload.put("minWeight", MIN_EDGE_WEIGHT);
        steps.add(new ProcessingStepDTO("MARKOV_NORMALIZATION", normalizationPayload, 2));

        List<GraphEdgeDTO> graph = graphService.construirGrafo(probabilities);
        MarkovGraphPayloadDTO graphPayload = new MarkovGraphPayloadDTO(
                buildGraphNodes(labels, sinkNodes, absorbingCandidates),
                filterEdgesByWeight(graph, MIN_EDGE_WEIGHT),
                topEdges,
                stationaryDistribution,
                sinkNodes,
                absorbingCandidates,
                MIN_EDGE_WEIGHT);
        steps.add(new ProcessingStepDTO("MARKOV_GRAPH", graphPayload, 3));

        return steps;
    }

    private List<String> buildLabels() {
        return Arrays.stream(NodoCampus.values())
                .map(NodoCampus::name)
                .collect(Collectors.toList());
    }

    private List<List<Integer>> buildFrequencyMatrix(List<String> labels, List<TransitionFrequencyDTO> frequencies) {
        Map<String, Map<String, Integer>> lookup = new LinkedHashMap<>();
        for (TransitionFrequencyDTO frequency : frequencies) {
            if (frequency == null || frequency.getFrom() == null || frequency.getTo() == null || frequency.getFrequency() == null) {
                continue;
            }

            lookup.computeIfAbsent(frequency.getFrom().name(), key -> new LinkedHashMap<>())
                    .put(frequency.getTo().name(), frequency.getFrequency());
        }

        List<List<Integer>> matrix = new ArrayList<>();
        for (String from : labels) {
            List<Integer> row = new ArrayList<>();
            for (String to : labels) {
                row.add(lookup.getOrDefault(from, Collections.emptyMap()).getOrDefault(to, 0));
            }
            matrix.add(row);
        }
        return matrix;
    }

    private List<List<Double>> buildProbabilityMatrix(List<String> labels, List<MarkovProbabilityDTO> probabilities) {
        Map<String, Map<String, Double>> lookup = new LinkedHashMap<>();
        for (MarkovProbabilityDTO probability : probabilities) {
            if (probability == null || probability.getFrom() == null || probability.getTo() == null) {
                continue;
            }
            lookup.computeIfAbsent(probability.getFrom().name(), key -> new LinkedHashMap<>())
                    .put(probability.getTo().name(), probability.getProbability());
        }

        List<List<Double>> matrix = new ArrayList<>();
        for (String from : labels) {
            List<Double> row = new ArrayList<>();
            Map<String, Double> rowData = lookup.getOrDefault(from, Collections.emptyMap());
            for (String to : labels) {
                row.add(rowData.getOrDefault(to, 0.0d));
            }
            matrix.add(row);
        }
        return matrix;
    }

    private List<GraphEdgeDTO> buildTopEdges(List<TransitionFrequencyDTO> frequencies) {
        List<GraphEdgeDTO> edges = frequencies.stream()
                .filter(frequency -> frequency != null && frequency.getFrom() != null && frequency.getTo() != null && frequency.getFrequency() != null)
                .map(frequency -> new GraphEdgeDTO(
                        frequency.getFrom().name(),
                        frequency.getTo().name(),
                        frequency.getFrequency().doubleValue()))
                .sorted((left, right) -> Double.compare(right.getWeight(), left.getWeight()))
                .limit(TOP_EDGE_LIMIT)
                .collect(Collectors.toList());
        return edges;
    }

    private List<String> buildSinkNodes(List<String> labels, List<TransitionFrequencyDTO> frequencies) {
        Set<String> origins = frequencies.stream()
                .filter(frequency -> frequency != null && frequency.getFrom() != null && frequency.getFrequency() != null && frequency.getFrequency() > 0)
                .map(frequency -> frequency.getFrom().name())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return labels.stream()
                .filter(label -> !origins.contains(label))
                .collect(Collectors.toList());
    }

    private List<String> buildAbsorbingCandidates(List<String> labels, List<TransitionFrequencyDTO> frequencies) {
        Map<String, List<TransitionFrequencyDTO>> byOrigin = frequencies.stream()
                .filter(frequency -> frequency != null && frequency.getFrom() != null && frequency.getTo() != null && frequency.getFrequency() != null)
                .collect(Collectors.groupingBy(
                        frequency -> frequency.getFrom().name(),
                        LinkedHashMap::new,
                        Collectors.toList()));

        List<String> candidates = new ArrayList<>();
        for (String label : labels) {
            List<TransitionFrequencyDTO> originFrequencies = byOrigin.get(label);
            if (originFrequencies == null || originFrequencies.isEmpty()) {
                candidates.add(label);
                continue;
            }

            if (originFrequencies.size() == 1) {
                TransitionFrequencyDTO only = originFrequencies.get(0);
                if (only.getTo() != null && label.equals(only.getTo().name()) && only.getFrequency() != null && only.getFrequency() > 0) {
                    candidates.add(label);
                }
            }
        }
        return candidates;
    }

    private Map<String, Double> buildStationaryDistribution(List<String> labels, List<TransitionFrequencyDTO> frequencies) {
        int size = labels.size();
        if (size == 0) {
            return Collections.emptyMap();
        }

        Map<String, Map<String, Double>> probabilityMatrix = new LinkedHashMap<>();
        Map<String, Integer> totals = buildTotalsByOrigin(frequencies);
        for (String from : labels) {
            probabilityMatrix.put(from, new LinkedHashMap<>());
        }

        for (TransitionFrequencyDTO frequency : frequencies) {
            if (frequency == null || frequency.getFrom() == null || frequency.getTo() == null || frequency.getFrequency() == null) {
                continue;
            }

            Integer total = totals.get(frequency.getFrom().name());
            if (total == null || total <= 0) {
                continue;
            }

            double probability = frequency.getFrequency().doubleValue() / total.doubleValue();
            probabilityMatrix.get(frequency.getFrom().name()).put(frequency.getTo().name(), probability);
        }

        double[][] transitionMatrix = new double[size][size];
        double uniform = 1.0d / size;
        for (int rowIndex = 0; rowIndex < size; rowIndex++) {
            String from = labels.get(rowIndex);
            Map<String, Double> row = probabilityMatrix.getOrDefault(from, Collections.emptyMap());
            double rowSum = row.values().stream().mapToDouble(Double::doubleValue).sum();

            if (rowSum <= 0.0d) {
                for (int colIndex = 0; colIndex < size; colIndex++) {
                    transitionMatrix[rowIndex][colIndex] = uniform;
                }
                continue;
            }

            for (int colIndex = 0; colIndex < size; colIndex++) {
                String to = labels.get(colIndex);
                transitionMatrix[rowIndex][colIndex] = row.getOrDefault(to, 0.0d);
            }
        }

        double[] distribution = new double[size];
        Arrays.fill(distribution, uniform);

        double tolerance = 1.0e-10d;
        int maxIterations = 500;
        for (int iteration = 0; iteration < maxIterations; iteration++) {
            double[] next = new double[size];
            for (int row = 0; row < size; row++) {
                for (int col = 0; col < size; col++) {
                    next[col] += distribution[row] * transitionMatrix[row][col];
                }
            }

            double delta = 0.0d;
            for (int index = 0; index < size; index++) {
                delta += Math.abs(next[index] - distribution[index]);
            }

            distribution = next;
            if (delta < tolerance) {
                break;
            }
        }

        Map<String, Double> stationary = new LinkedHashMap<>();
        for (int index = 0; index < size; index++) {
            stationary.put(labels.get(index), distribution[index]);
        }
        return stationary;
    }

    private List<MarkovNodeDTO> buildGraphNodes(List<String> labels, List<String> sinkNodes, List<String> absorbingCandidates) {
        List<MarkovNodeDTO> nodes = new ArrayList<>();
        for (String label : labels) {
            String group;
            if (absorbingCandidates.contains(label)) {
                group = "absorbing";
            } else if (sinkNodes.contains(label)) {
                group = "sink";
            } else {
                group = "active";
            }
            nodes.add(new MarkovNodeDTO(label, label, group));
        }
        return nodes;
    }

    private List<GraphEdgeDTO> filterEdgesByWeight(List<GraphEdgeDTO> edges, double minWeight) {
        return edges.stream()
                .filter(edge -> edge != null && edge.getWeight() != null && edge.getWeight() >= minWeight)
                .collect(Collectors.toList());
    }

    private List<Map<String, Object>> buildNormalizationSnapshots(
            List<MarkovProbabilityDTO> probabilities,
            List<TransitionFrequencyDTO> frequencies,
            Map<String, Integer> totalsByOrigin) {
        List<Map<String, Object>> snapshots = new ArrayList<>();

        for (MarkovProbabilityDTO probability : probabilities) {
            if (probability == null || probability.getFrom() == null || probability.getTo() == null) {
                continue;
            }

            String key = probability.getFrom().name() + "->" + probability.getTo().name();
            Integer frequency = lookupFrequency(frequencies, key);
            Integer total = totalsByOrigin.get(probability.getFrom().name());

            Map<String, Object> snapshot = new LinkedHashMap<>();
            snapshot.put("from", probability.getFrom().name());
            snapshot.put("to", probability.getTo().name());
            snapshot.put("calculation", frequency + "/" + total);
            snapshot.put("probability", probability.getProbability());
            snapshots.add(snapshot);
        }

        return snapshots;
    }

    private Map<String, Integer> buildTotalsByOrigin(List<TransitionFrequencyDTO> frequencies) {
        Map<String, Integer> totals = new LinkedHashMap<>();
        for (TransitionFrequencyDTO frequency : frequencies) {
            if (frequency == null || frequency.getFrom() == null || frequency.getFrequency() == null) {
                continue;
            }
            totals.merge(frequency.getFrom().name(), frequency.getFrequency(), Integer::sum);
        }
        return totals;
    }

    private Integer lookupFrequency(List<TransitionFrequencyDTO> frequencies, String key) {
        for (TransitionFrequencyDTO frequency : frequencies) {
            if (frequency == null || frequency.getFrom() == null || frequency.getTo() == null) {
                continue;
            }
            String currentKey = frequency.getFrom().name() + "->" + frequency.getTo().name();
            if (currentKey.equals(key)) {
                return frequency.getFrequency();
            }
        }
        return 0;
    }
}