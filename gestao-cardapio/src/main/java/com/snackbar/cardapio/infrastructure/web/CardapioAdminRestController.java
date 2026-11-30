package com.snackbar.cardapio.infrastructure.web;

import com.snackbar.cardapio.application.dto.CopiarCardapioRequest;
import com.snackbar.cardapio.application.dto.CopiarCardapioResponse;
import com.snackbar.cardapio.application.usecases.CopiarCardapioUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/cardapio")
@RequiredArgsConstructor
public class CardapioAdminRestController {
    private final CopiarCardapioUseCase copiarCardapio;

    @PostMapping("/copiar")
    public ResponseEntity<CopiarCardapioResponse> copiar(@Valid @RequestBody CopiarCardapioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(copiarCardapio.executar(request.unidadeOrigemId()));
    }
}
