package com.snackbar.orquestrador.config.unidade;

import java.io.IOException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.snackbar.kernel.security.JwtUserDetails;
import com.snackbar.kernel.unidade.CatalogoUnidades;
import com.snackbar.kernel.unidade.UnidadeContext;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class UnidadeContextFilter extends OncePerRequestFilter {

    private static final Pattern MESA = Pattern.compile("^/api/public/mesa/([^/]+)(/.*)?$");
    private static final String HEADER_UNIDADE = "X-Unidade";
    private static final String PARAM_UNIDADE = "unidade";
    private static final String TODAS = "todas";
    private static final String ROLE_ADMINISTRADOR = "ROLE_ADMINISTRADOR";
    private static final String UNIDADE_INATIVA = "Unidade inativa";
    private static final String UNIDADE_INVALIDA = "Unidade inválida";

    private final CatalogoUnidades catalogo;
    private final JdbcTemplate jdbc;

    public UnidadeContextFilter(CatalogoUnidades catalogo, JdbcTemplate jdbc) {
        this.catalogo = catalogo;
        this.jdbc = jdbc;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            if (resolver(request, response)) {
                chain.doFilter(request, response);
            }
        } finally {
            UnidadeContext.limpar();
        }
    }

    private boolean resolver(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String caminho = caminho(request);
        if (caminho.startsWith("/api/v1/webhooks/")) {
            UnidadeContext.definirRaiz();
            return true;
        }

        Matcher mesa = MESA.matcher(caminho);
        if (mesa.matches() && !"pedido".equals(mesa.group(1))) {
            UnidadeContext.definir(unidadeDaMesa(mesa.group(1)));
            return true;
        }

        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao != null && autenticacao.getPrincipal() instanceof JwtUserDetails staff) {
            return resolverStaff(request, response, caminho, autenticacao, staff);
        }

        String header = request.getHeader(HEADER_UNIDADE);
        if (header == null
                && "GET".equals(request.getMethod())
                && "/api/public/status-loja/stream".equals(caminho)) {
            header = request.getParameter(PARAM_UNIDADE);
        }
        if (header != null) {
            return definirSeAtiva(response, header);
        }

        UnidadeContext.definir(catalogo.padraoId());
        return true;
    }

    private boolean resolverStaff(HttpServletRequest request, HttpServletResponse response, String caminho,
            Authentication autenticacao, JwtUserDetails staff) throws IOException {
        String unidadeId = staff.getUnidadeId();
        if (unidadeId != null && catalogo.buscarAtiva(unidadeId).isEmpty()) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, UNIDADE_INATIVA);
            return false;
        }

        String parametro = request.getParameter(PARAM_UNIDADE);
        if (parametro != null && "GET".equals(request.getMethod()) && caminhoDeRelatorio(caminho)) {
            if (!ehAdmin(autenticacao)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Acesso negado");
                return false;
            }
            if (TODAS.equals(parametro)) {
                UnidadeContext.definirRaiz();
                return true;
            }
            return definirSeAtiva(response, parametro);
        }

        UnidadeContext.definir(unidadeId == null ? catalogo.padraoId() : unidadeId);
        return true;
    }

    private boolean definirSeAtiva(HttpServletResponse response, String unidadeId) throws IOException {
        if (catalogo.buscarAtiva(unidadeId).isEmpty()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, UNIDADE_INVALIDA);
            return false;
        }
        UnidadeContext.definir(unidadeId);
        return true;
    }

    private String unidadeDaMesa(String token) {
        List<String> ids = jdbc.query(
                "SELECT unidade_id FROM mesas WHERE qr_code_token = ?",
                (rs, linha) -> rs.getString("unidade_id"),
                token);
        if (ids.isEmpty() || ids.get(0) == null || ids.get(0).isBlank()) {
            return catalogo.padraoId();
        }
        return ids.get(0);
    }

    private static boolean caminhoDeRelatorio(String caminho) {
        return "/api/pedidos".equals(caminho)
                || "/api/relatorios".equals(caminho)
                || caminho.startsWith("/api/relatorios/");
    }

    private static boolean ehAdmin(Authentication autenticacao) {
        return autenticacao.getAuthorities().stream()
                .anyMatch(autoridade -> ROLE_ADMINISTRADOR.equals(autoridade.getAuthority()));
    }

    private static String caminho(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contexto = request.getContextPath();
        if (contexto != null && !contexto.isEmpty() && uri.startsWith(contexto)) {
            return uri.substring(contexto.length());
        }
        return uri;
    }
}
