package edu.udea.movilidad.dto;

import edu.udea.movilidad.model.NodoCampus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MarkovProbabilityDTO {

    private NodoCampus from;
    private NodoCampus to;
    private Double probability;
}