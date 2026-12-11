package com.coworkhub.presentation.dto;

import jakarta.validation.constraints.NotBlank;

/** Shared request body for catalogs identified only by name (equipment). */
public record NamedRequest(@NotBlank String name) {
}
