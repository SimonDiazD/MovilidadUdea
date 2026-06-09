package edu.udea.movilidad.model;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor 
@NoArgsConstructor

public class Transicion {

    private NodoCampus origen;

    private NodoCampus destino;

    private TipoEstudiante perfil;
}