package com.snackbar.autenticacao.infrastructure.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import org.junit.jupiter.api.Test;

import com.snackbar.autenticacao.domain.entities.Role;
import com.snackbar.autenticacao.domain.entities.Usuario;
import com.snackbar.autenticacao.domain.valueobjects.Email;
import com.snackbar.autenticacao.domain.valueobjects.Senha;
import com.snackbar.autenticacao.infrastructure.config.JwtProperties;
import com.snackbar.kernel.unidade.UnidadeResumo;
import com.snackbar.kernel.unidade.Unidades;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

class JwtServiceImplTest {

    private static final String SEGREDO = "segredo-de-teste-com-mais-de-32-caracteres";
    private static final UnidadeResumo APOTEOSE = new UnidadeResumo(
            Unidades.APOTEOSE_ID, "apoteose", "Praça da Apoteose");

    private final JwtServiceImpl jwtService = new JwtServiceImpl(propriedades());

    private static JwtProperties propriedades() {
        JwtProperties propriedades = new JwtProperties();
        propriedades.setSecret(SEGREDO);
        return propriedades;
    }

    private Duration validadeDoToken(Role role) {
        Usuario usuario = Usuario.criar("Fulano", Email.of("fulano@loja.com"), Senha.restaurarHash("hash"), role);
        Instant expiracao = jwtService.extrairClaims(jwtService.gerarToken(usuario, APOTEOSE)).getExpiration().toInstant();
        return Duration.between(Instant.now(), expiracao);
    }

    @Test
    void tokenLevaUnidadeEUnidadeNome() {
        Usuario usuario = Usuario.criar("Fulano", Email.of("fulano@loja.com"), Senha.restaurarHash("hash"), Role.OPERADOR);

        Claims claims = jwtService.extrairClaims(jwtService.gerarToken(usuario, APOTEOSE));

        assertEquals(Unidades.APOTEOSE_ID, claims.get("unidade", String.class));
        assertEquals("Praça da Apoteose", claims.get("unidadeNome", String.class));
    }

    @Test
    void tokenSemClaimDeUnidadeDevolveNull() {
        String token = Jwts.builder()
                .subject("fulano@loja.com")
                .claim("id", "usr-1")
                .expiration(Date.from(Instant.now().plus(1, ChronoUnit.MINUTES)))
                .signWith(Keys.hmacShaKeyFor(SEGREDO.getBytes(StandardCharsets.UTF_8)))
                .compact();

        assertNull(jwtService.extrairUnidade(token));
    }

    @Test
    void tokenDoTotemValeUmAno() {
        assertTrue(validadeDoToken(Role.TOTEM).toDays() >= 364);
    }

    @Test
    void tokenDeOperadorContinuaCurto() {
        assertTrue(validadeDoToken(Role.OPERADOR).toHours() <= 24);
    }
}
