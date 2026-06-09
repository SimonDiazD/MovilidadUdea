package edu.udea.movilidad.model;

import java.time.LocalDateTime;

import com.opencsv.bean.CsvBindByName;
import com.opencsv.bean.CsvCustomBindByName;

import edu.udea.movilidad.util.LocalDateTimeConverter;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor


public class Movimiento {
    @CsvBindByName(column = "estudianteId")
    private String estudianteId;

    @CsvBindByName(column = "perfil")
    private TipoEstudiante perfil;

    @CsvBindByName(column = "ubicacion")
    private NodoCampus ubicacion;

    @CsvCustomBindByName(column = "timestamp", converter = LocalDateTimeConverter.class)
    private LocalDateTime timestamp;
}
