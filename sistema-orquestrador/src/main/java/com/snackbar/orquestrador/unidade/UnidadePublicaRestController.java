package com.snackbar.orquestrador.unidade;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.snackbar.kernel.unidade.CatalogoUnidades;
import com.snackbar.kernel.unidade.UnidadeResumo;

@RestController
@RequestMapping("/api/public/unidades")
public class UnidadePublicaRestController {

    private final CatalogoUnidades catalogo;

    public UnidadePublicaRestController(CatalogoUnidades catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping
    public List<UnidadeResumo> listar() {
        return catalogo.listarAtivas();
    }
}
