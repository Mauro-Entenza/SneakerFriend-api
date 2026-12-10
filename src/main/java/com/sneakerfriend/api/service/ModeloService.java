package com.sneakerfriend.api.service;

import com.sneakerfriend.api.dto.CrearModeloRequest;
import com.sneakerfriend.api.dto.ModeloResponse;
import com.sneakerfriend.api.entity.ModeloCalzado;
import com.sneakerfriend.api.exception.ConflictoException;
import com.sneakerfriend.api.exception.RecursoNoEncontradoException;
import com.sneakerfriend.api.repository.ModeloCalzadoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ModeloService {

    private final ModeloCalzadoRepository modeloRepository;

    public ModeloService(ModeloCalzadoRepository modeloRepository) {
        this.modeloRepository = modeloRepository;
    }

    @Transactional(readOnly = true)
    public List<ModeloResponse> listar(String marca) {
        List<ModeloCalzado> modelos = (marca == null || marca.isBlank())
                ? modeloRepository.findAllByOrderByMarcaAscModeloAsc()
                : modeloRepository.findByMarcaContainingIgnoreCaseOrderByMarcaAscModeloAsc(marca.trim());
        return modelos.stream().map(ModeloResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<String> listarMarcas() {
        return modeloRepository.listarMarcas();
    }

    @Transactional
    public ModeloResponse crear(CrearModeloRequest req) {
        String marca = req.marca().trim();
        String modelo = req.modelo().trim();

        modeloRepository.findByMarcaIgnoreCaseAndModeloIgnoreCase(marca, modelo).ifPresent(existente -> {
            throw new ConflictoException("El modelo " + existente.getMarca() + " " + existente.getModelo()
                    + " ya existe (id " + existente.getId() + ")");
        });

        return ModeloResponse.de(modeloRepository.save(new ModeloCalzado(marca, modelo)));
    }

    @Transactional(readOnly = true)
    public ModeloCalzado buscar(Long id) {
        return modeloRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Modelo de calzado no encontrado"));
    }
}
