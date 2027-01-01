package com.davidepinna.extracta.service;

import com.davidepinna.extracta.dto.TaskRequestDTO;
import com.davidepinna.extracta.model.ExtractionTask;
import com.davidepinna.extracta.repository.ExtractionTaskRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ExtractionTaskService {

    private final ExtractionTaskRepository repository;

    public ExtractionTaskService(ExtractionTaskRepository repository) {
        this.repository = repository;
    }

    // 1. Fase síncrona: Guarda la tarea rápido y devuelve el control al controlador
    public ExtractionTask createTask(TaskRequestDTO dto) {
        ExtractionTask task = new ExtractionTask();
        task.setName(dto.getName());
        task.setRawContent(dto.getRawContent());
        task.setType(dto.getType());
        task.setStatus("PROCESSING"); // Nace procesándose

        ExtractionTask savedTask = repository.save(task);

        // Disparamos el análisis en segundo plano pasando la entidad persistida (con su ID)
        this.executeRegexAnalysis(savedTask, dto.getRawContent(), dto.getType().getRegex());

        return savedTask;
    }

    // 2. Fase asíncrona: Se ejecuta en un hilo separado del pool de Spring
    @Async
    public void executeRegexAnalysis(ExtractionTask task, String rawContent, String regex) {
        try {
            // Simulamos una pequeña carga/retardo opcional para ver el estado intermedio si quisieras
            // Thread.sleep(2000);

            List<String> coincidencias = new ArrayList<>();
            Pattern pattern = Pattern.compile(regex);
            Matcher matcher = pattern.matcher(rawContent);

            while (matcher.find()) {
                coincidencias.add(matcher.group());
            }

            if (coincidencias.isEmpty()) {
                task.setExtractedData("No se encontraron resultados para la extracción de tipo: " + task.getType());
            } else {
                task.setExtractedData(String.join(", ", coincidencias));
            }

            task.setStatus("COMPLETED");

        } catch (Exception e) {
            task.setStatus("FAILED");
            task.setExtractedData("Error interno durante el procesamiento: " + e.getMessage());
        }

        // Guardamos los cambios definitivos en la base de datos
        repository.save(task);
    }

    // Métodos del CRUD existentes...
    public org.springframework.data.domain.Page<ExtractionTask> getAllTasks(org.springframework.data.domain.Pageable pageable) {
        return repository.findAll(pageable);
    }

    public ExtractionTask getTaskById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new com.davidepinna.extracta.exception.ResourceNotFoundException(id));
    }

    public void deleteTask(Long id) {
        if (!repository.existsById(id)) {
            throw new com.davidepinna.extracta.exception.ResourceNotFoundException(id);
        }
        repository.deleteById(id);
    }
}