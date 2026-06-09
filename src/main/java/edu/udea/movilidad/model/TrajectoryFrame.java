package edu.udea.movilidad.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrajectoryFrame {

    private String estudianteId;
    private NodoCampus nodoActual;
    private int paso;
}