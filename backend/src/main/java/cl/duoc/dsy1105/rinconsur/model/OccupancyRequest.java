package cl.duoc.dsy1105.rinconsur.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Cuerpo de PUT /api/probadores/{id}/ocupar.
 * startedAt es opcional: si falta se usa la hora del servidor.
 */
public record OccupancyRequest(
        @Min(value = 1, message = "Ingresa entre 1 y 12 prendas")
        @Max(value = 12, message = "Ingresa entre 1 y 12 prendas")
        int itemCount,
        @NotBlank(message = "La categoria es obligatoria")
        String category,
        Long startedAt
) {}
