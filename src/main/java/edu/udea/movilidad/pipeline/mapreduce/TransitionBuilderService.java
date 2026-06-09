package edu.udea.movilidad.pipeline.mapreduce;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

import edu.udea.movilidad.model.NodoCampus;
import edu.udea.movilidad.model.TipoEstudiante;
import edu.udea.movilidad.model.Trayectoria;
import edu.udea.movilidad.model.Transicion;

@Service
public class TransitionBuilderService {

    public List<Transicion> generarTransiciones(List<Trayectoria> trayectorias) {
        if (trayectorias == null || trayectorias.isEmpty()) {
            return Collections.emptyList();
        }

        List<Transicion> transiciones = new ArrayList<>();

        for (Trayectoria trayectoria : trayectorias) {
            if (trayectoria == null) {
                continue;
            }

            List<String> nodos = trayectoria.getNodos();
            if (nodos == null || nodos.size() < 2) {
                continue;
            }

            TipoEstudiante perfil = trayectoria.getPerfil();
            List<NodoCampus> nodosValidados = new ArrayList<>();

            for (String nodo : nodos) {
                if (nodo == null || nodo.isBlank()) {
                    continue;
                }

                try {
                    nodosValidados.add(NodoCampus.valueOf(nodo.trim()));
                } catch (IllegalArgumentException ex) {
                    continue;
                }
            }

            for (int i = 0; i < nodosValidados.size() - 1; i++) {
                NodoCampus origen = nodosValidados.get(i);
                NodoCampus destino = nodosValidados.get(i + 1);
                transiciones.add(new Transicion(origen, destino, perfil));
            }
        }

        return transiciones;
    }
}