package edu.udea.movilidad.dto;

import edu.udea.movilidad.model.NodoCampus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TransitionFrequencyDTO {

    private NodoCampus from;
    private NodoCampus to;
    private Integer frequency;
}