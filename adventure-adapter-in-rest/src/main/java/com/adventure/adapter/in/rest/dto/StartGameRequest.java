package com.adventure.adapter.in.rest.dto;

import jakarta.validation.constraints.NotBlank;

public record StartGameRequest(@NotBlank String bookId) {
}
