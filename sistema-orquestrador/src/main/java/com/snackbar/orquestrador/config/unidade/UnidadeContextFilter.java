package com.snackbar.orquestrador.config.unidade;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.snackbar.kernel.unidade.UnidadeContext;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class UnidadeContextFilter extends OncePerRequestFilter {

    private final String padraoId;

    public UnidadeContextFilter(@Value("${unidade.padrao-id}") String padraoId) {
        this.padraoId = padraoId;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            UnidadeContext.definir(padraoId);
            chain.doFilter(request, response);
        } finally {
            UnidadeContext.limpar();
        }
    }
}
