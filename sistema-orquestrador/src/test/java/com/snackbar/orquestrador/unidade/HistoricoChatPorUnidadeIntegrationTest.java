package com.snackbar.orquestrador.unidade;

import com.snackbar.chatia.application.dto.ConversaSalvaDTO;
import com.snackbar.chatia.application.dto.SalvarConversaDTO;
import com.snackbar.chatia.application.service.HistoricoConversaChatService;
import com.snackbar.kernel.unidade.UnidadeContext;
import com.snackbar.kernel.unidade.Unidades;
import com.snackbar.orquestrador.IntegracaoBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HistoricoChatPorUnidadeIntegrationTest extends IntegracaoBase {
    @Autowired private HistoricoConversaChatService historico;

    @Test
    void historicoEApagaoFicamNaUnidade() throws Exception {
        criarUnidadeTeste(true);
        String resposta = mvc.perform(post("/api/clientes")
                .header("Authorization", "Bearer " + loginAdmin())
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("nome", "Carla", "telefone", "11999990001"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String clienteId = json.readTree(resposta).path("id").asText();
        LocalDateTime base = LocalDateTime.of(2026, 1, 1, 12, 0);
        UnidadeContext.executarComo(UNIDADE_TESTE_ID, () -> historico.salvarConversa(clienteId, conversa("B", base)));
        for (int i = 1; i <= 11; i++) {
            int numero = i;
            UnidadeContext.executarComo(Unidades.APOTEOSE_ID,
                    () -> historico.salvarConversa(clienteId, conversa("A" + numero, base.plusMinutes(numero))));
        }
        List<String> apoteose = UnidadeContext.executarComo(Unidades.APOTEOSE_ID,
                () -> historico.listarConversas(clienteId).stream().map(ConversaSalvaDTO::titulo).toList());
        List<String> teste = UnidadeContext.executarComo(UNIDADE_TESTE_ID,
                () -> historico.listarConversas(clienteId).stream().map(ConversaSalvaDTO::titulo).toList());
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM historico_conversas_chat WHERE unidade_id = ?",
                Integer.class, UNIDADE_TESTE_ID);
        assertAll(() -> assertEquals(10, apoteose.size()),
                () -> assertFalse(apoteose.contains("A1")),
                () -> assertEquals(List.of("B"), teste),
                () -> assertEquals(1, count));
    }

    private SalvarConversaDTO conversa(String titulo, LocalDateTime quando) {
        return new SalvarConversaDTO("s-" + titulo, titulo, "oi", quando, quando, List.of());
    }
}
