package edu.udea.movilidad.model;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data
@AllArgsConstructor
@NoArgsConstructor


public class Trayectoria {

    private String estudianteId;

    private TipoEstudiante perfil;

    private List<String> nodos;
}

