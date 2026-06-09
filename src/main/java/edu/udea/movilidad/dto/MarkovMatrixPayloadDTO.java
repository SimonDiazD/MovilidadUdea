package edu.udea.movilidad.dto;

import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MarkovMatrixPayloadDTO {

    private List<List<Integer>> matrix;
    private List<String> labels;
    private Map<String, Double> stationaryDistribution;
    private List<GraphEdgeDTO> topEdges;
    private List<String> sinkNodes;
    private List<String> absorbingCandidates;
    private Double minWeight;
}