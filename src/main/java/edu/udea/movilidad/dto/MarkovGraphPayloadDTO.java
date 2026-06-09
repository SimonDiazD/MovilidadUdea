package edu.udea.movilidad.dto;

import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MarkovGraphPayloadDTO {

    private List<MarkovNodeDTO> nodes;
    private List<GraphEdgeDTO> edges;
    private List<GraphEdgeDTO> topEdges;
    private Map<String, Double> stationaryDistribution;
    private List<String> sinkNodes;
    private List<String> absorbingCandidates;
    private Double minWeight;
}