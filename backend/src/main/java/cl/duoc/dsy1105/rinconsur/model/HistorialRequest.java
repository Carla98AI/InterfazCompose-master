package cl.duoc.dsy1105.rinconsur.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de POST y PUT /api/historial. Las horas viajan en milisegundos. */
public record HistorialRequest(
        @NotNull(message = "El probador es obligatorio")
        Integer roomId,
        @NotNull(message = "La hora de entrada es obligatoria")
        Long entryTime,
        Long exitTime,
        @Min(value = 1, message = "Ingresa entre 1 y 12 prendas")
        @Max(value = 12, message = "Ingresa entre 1 y 12 prendas")
        int itemCount,
        @NotBlank(message = "La categoria es obligatoria")
        String category
) {}
