package cl.duoc.dsy1105.rinconsur.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST y PUT /api/probadores: nombre visible del probador. */
public record ProbadorRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 40, message = "El nombre admite hasta 40 caracteres")
        String name
) {}
