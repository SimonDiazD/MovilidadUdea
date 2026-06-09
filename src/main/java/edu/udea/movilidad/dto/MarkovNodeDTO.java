package edu.udea.movilidad.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MarkovNodeDTO {

    private String id;
    private String label;
    private String group;
}