package edu.udea.movilidad.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ProcessingStepDTO {

    private String stage;
    private Object data;
    private int order;
}