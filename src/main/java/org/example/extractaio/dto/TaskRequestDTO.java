package org.example.extractaio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.example.extractaio.model.ExtractionType;

@Getter
@Setter
public class TaskRequestDTO {

    @NotBlank(message = "El nombre de la tarea no puede estar vacío.")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
    private String name;

    @NotBlank(message = "El contenido a extraer no puede estar vacío.")
    private String rawContent;

    @NotNull(message = "Debes especificar un tipo de extracción válido (EMAIL, URL, PHONE).")
    private ExtractionType type; // Spring mapeará automáticamente el String del JSON al Enum
}