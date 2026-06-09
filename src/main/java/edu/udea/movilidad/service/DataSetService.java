package edu.udea.movilidad.service;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.opencsv.bean.CsvToBeanBuilder;

import edu.udea.movilidad.model.Movimiento;


@Service
public class DataSetService {

    private List<Movimiento> movimientos = new ArrayList<>();
    private long dataVersion = 0;

   public List<Movimiento> cargarDataset(MultipartFile file) {
        try (Reader reader = new InputStreamReader(file.getInputStream())) {
            movimientos = new CsvToBeanBuilder<Movimiento>(reader)
                    .withType(Movimiento.class)
                    .withIgnoreLeadingWhiteSpace(true)
                    .build()
                    .parse();
            dataVersion++;
            return movimientos;
        } catch (Exception e) {
            throw new RuntimeException("Error al procesar el archivo CSV", e);
        }
    }

    public List<Movimiento> obtenerMovimientos() {
        return movimientos;
    }

    public long getDataVersion() {
        return dataVersion;
    }
}