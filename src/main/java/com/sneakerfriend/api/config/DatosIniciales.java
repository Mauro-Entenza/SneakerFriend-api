package com.sneakerfriend.api.config;

import com.sneakerfriend.api.entity.ModeloCalzado;
import com.sneakerfriend.api.repository.ModeloCalzadoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    private final ModeloCalzadoRepository modeloRepository;

    public DatosIniciales(ModeloCalzadoRepository modeloRepository) {
        this.modeloRepository = modeloRepository;
    }

    @Override
    public void run(String... args) {
        if (modeloRepository.count() > 0) {
            return;
        }

        List<ModeloCalzado> modelos = List.of(
                new ModeloCalzado("Nike", "Air Force 1"),
                new ModeloCalzado("Nike", "Air Max 90"),
                new ModeloCalzado("Nike", "Pegasus 41"),
                new ModeloCalzado("Adidas", "Stan Smith"),
                new ModeloCalzado("Adidas", "Superstar"),
                new ModeloCalzado("Adidas", "Samba OG"),
                new ModeloCalzado("New Balance", "574"),
                new ModeloCalzado("New Balance", "530"),
                new ModeloCalzado("Converse", "Chuck Taylor All Star"),
                new ModeloCalzado("Vans", "Old Skool"),
                new ModeloCalzado("Asics", "Gel-Kayano 31"),
                new ModeloCalzado("Puma", "Suede Classic")
        );

        modeloRepository.saveAll(modelos);
        log.info("Catálogo inicial cargado: {} modelos", modelos.size());
    }
}
