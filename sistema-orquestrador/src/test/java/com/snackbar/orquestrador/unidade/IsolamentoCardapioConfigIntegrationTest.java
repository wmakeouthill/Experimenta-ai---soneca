package com.snackbar.orquestrador.unidade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MvcResult;

import com.snackbar.chatia.application.dto.CardapioContextDTO;
import com.snackbar.chatia.application.dto.CardapioContextDTO.ProdutoContextDTO;
import com.snackbar.chatia.application.port.out.CardapioContextPort;
import com.snackbar.kernel.unidade.UnidadeContext;
import com.snackbar.kernel.unidade.Unidades;
import com.snackbar.orquestrador.IntegracaoBase;

class IsolamentoCardapioConfigIntegrationTest extends IntegracaoBase {

    private String adm;
    private String lau;

    @Autowired
    private CardapioContextPort cardapioContextPort;

    @BeforeEach
    void preparar() throws Exception {
        adm = loginAdmin();
        lau = loginAdminNa(LAUREANO_ID);
    }

    @Test
    void cardapioDaLaureanoNaoVazaNaApoteose() throws Exception {
        String pApo = criarProduto(adm, "Lanches", "X-Apo", new BigDecimal("25.00"));
        String pLau = criarProduto(lau, "Lanches", "X-Lau", new BigDecimal("30.00"));
        MesaCriada mApo = criarMesa(adm, 1);
        MesaCriada mLau = criarMesa(lau, 1);
        String emailTotem = "totem-" + UUID.randomUUID() + "@teste.com";
        criarUsuario(adm, "Totem", emailTotem, "totem123", "TOTEM");
        String totApo = loginNa(emailTotem, "totem123", Unidades.APOTEOSE_ID);
        String totLau = loginNa(emailTotem, "totem123", LAUREANO_ID);

        mvc.perform(get("/api/produtos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(pApo)))
                .andExpect(jsonPath("$[*].id", not(hasItem(pLau))));
        mvc.perform(get("/api/produtos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(pLau)))
                .andExpect(jsonPath("$[*].id", not(hasItem(pApo))));

        mvc.perform(get("/api/produtos").param("disponivel", "true")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + totApo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(pApo)))
                .andExpect(jsonPath("$[*].id", not(hasItem(pLau))));
        mvc.perform(get("/api/produtos").param("disponivel", "true")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + totLau))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(pLau)))
                .andExpect(jsonPath("$[*].id", not(hasItem(pApo))));

        mvc.perform(get("/api/public/mesa/" + mApo.token() + "/cardapio"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("X-Apo")))
                .andExpect(content().string(not(containsString("X-Lau"))));
        mvc.perform(get("/api/public/mesa/" + mLau.token() + "/cardapio"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("X-Lau")))
                .andExpect(content().string(not(containsString("X-Apo"))));

        List<String> nomesApo = nomes(UnidadeContext.executarComo(Unidades.APOTEOSE_ID,
                () -> cardapioContextPort.buscarCardapioParaIA()));
        assertTrue(nomesApo.contains("X-Apo"), nomesApo.toString());
        assertFalse(nomesApo.contains("X-Lau"), nomesApo.toString());

        CardapioContextDTO cardapioLau = UnidadeContext.executarComo(LAUREANO_ID,
                () -> cardapioContextPort.buscarCardapioParaIA());
        List<String> nomesLau = nomes(cardapioLau);
        assertTrue(nomesLau.contains("X-Lau"), nomesLau.toString());
        assertFalse(nomesLau.contains("X-Apo"), nomesLau.toString());
        assertThat(precoDe(cardapioLau, "X-Lau")).isEqualByComparingTo("30.00");
    }

    @Test
    void laureanoNaoMexeNoProdutoDaApoteose() throws Exception {
        String pApo = criarProduto(adm, "Lanches", "X-Burguer", new BigDecimal("25.00"));
        String pLau = criarProduto(lau, "Lanches", "X-Burguer", new BigDecimal("25.00"));

        mvc.perform(put("/api/produtos/" + pLau)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("preco", new BigDecimal("32.00")))))
                .andExpect(status().isOk());

        mvc.perform(put("/api/produtos/" + pApo)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("preco", new BigDecimal("99.00")))))
                .andExpect(status().isNotFound());

        assertThat(jdbc.queryForObject(
                "SELECT preco FROM produtos WHERE id = ?", BigDecimal.class, pApo))
                .isEqualByComparingTo("25.00");
        assertThat(jdbc.queryForObject(
                "SELECT preco FROM produtos WHERE id = ?", BigDecimal.class, pLau))
                .isEqualByComparingTo("32.00");
    }

    @Test
    void configsDaLaureanoNaoMexemNaApoteose() throws Exception {
        mvc.perform(get("/api/admin/pagamentos/config")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pixTotemAtivo").value(false))
                .andExpect(jsonPath("$.cartaoTotemAtivo").value(false))
                .andExpect(jsonPath("$.pixMesaAtivo").value(false))
                .andExpect(jsonPath("$.cartaoMesaAtivo").value(false))
                .andExpect(jsonPath("$.modoMesa").value("PRE_PAGO"));
        mvc.perform(get("/api/impressao/configuracao")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau))
                .andExpect(status().isNotFound());

        String pag = corpoOk(adm, "/api/admin/pagamentos/config");
        MvcResult imp = mvc.perform(get("/api/impressao/configuracao")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm))
                .andReturn();
        mvc.perform(get("/api/config-animacao")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm))
                .andExpect(status().isOk());
        String anim = corpoOk(adm, "/api/config-animacao");

        mvc.perform(put("/api/admin/pagamentos/config")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "pixTotemAtivo", true,
                        "cartaoTotemAtivo", true,
                        "pixMesaAtivo", true,
                        "cartaoMesaAtivo", false,
                        "modoMesa", "POS_PAGO"))))
                .andExpect(status().is2xxSuccessful());
        mvc.perform(post("/api/impressao/configuracao")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "tipoImpressora", "EPSON_TM_T20",
                        "nomeEstabelecimento", "Praça da Laureano"))))
                .andExpect(status().is2xxSuccessful());
        mvc.perform(post("/api/config-animacao")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                        "animacaoAtivada", false,
                        "intervaloAnimacao", 10,
                        "duracaoAnimacao", 3))))
                .andExpect(status().is2xxSuccessful());

        mvc.perform(get("/api/admin/pagamentos/config")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pixTotemAtivo").value(true))
                .andExpect(jsonPath("$.cartaoTotemAtivo").value(true))
                .andExpect(jsonPath("$.pixMesaAtivo").value(true))
                .andExpect(jsonPath("$.cartaoMesaAtivo").value(false))
                .andExpect(jsonPath("$.modoMesa").value("POS_PAGO"));
        mvc.perform(get("/api/impressao/configuracao")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeEstabelecimento").value("Praça da Laureano"));
        mvc.perform(get("/api/config-animacao")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + lau))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.animacaoAtivada").value(false))
                .andExpect(jsonPath("$.intervaloAnimacao").value(10))
                .andExpect(jsonPath("$.duracaoAnimacao").value(3));

        assertEquals(pag, corpoOk(adm, "/api/admin/pagamentos/config"));
        MvcResult impDepois = mvc.perform(get("/api/impressao/configuracao")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adm))
                .andReturn();
        assertEquals(imp.getResponse().getStatus(), impDepois.getResponse().getStatus());
        assertEquals(imp.getResponse().getContentAsString(), impDepois.getResponse().getContentAsString());
        assertEquals(anim, corpoOk(adm, "/api/config-animacao"));

        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM config_impressora WHERE unidade_id = ?",
                Integer.class, LAUREANO_ID));
    }

    private String corpoOk(String token, String caminho) throws Exception {
        return mvc.perform(get(caminho)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private static List<String> nomes(CardapioContextDTO cardapio) {
        return cardapio.produtos().stream().map(ProdutoContextDTO::nome).toList();
    }

    private static BigDecimal precoDe(CardapioContextDTO cardapio, String nome) {
        return cardapio.produtos().stream()
                .filter(produto -> nome.equals(produto.nome()))
                .map(ProdutoContextDTO::preco)
                .findFirst()
                .orElseThrow(() -> new AssertionError(nome));
    }
}
