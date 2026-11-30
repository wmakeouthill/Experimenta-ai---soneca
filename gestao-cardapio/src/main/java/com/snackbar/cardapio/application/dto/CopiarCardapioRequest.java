package com.snackbar.cardapio.application.dto;

import jakarta.validation.constraints.NotBlank;

public record CopiarCardapioRequest(@NotBlank String unidadeOrigemId) {}
