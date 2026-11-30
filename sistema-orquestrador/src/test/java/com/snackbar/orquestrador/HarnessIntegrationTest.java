package com.snackbar.orquestrador;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class HarnessIntegrationTest extends IntegracaoBase {

    @Test
    void sobeComLiquibaseEValidate() {
        Integer aplicada = jdbc.queryForObject(
                "SELECT COUNT(*) FROM DATABASECHANGELOG WHERE ID LIKE '051-%'", Integer.class);
        assertThat(aplicada).isEqualTo(1);
    }

    @Test
    void adminPadraoFazLogin() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON)
                .content("{\"emailOuUsuario\":\"admin@snackbar.com\",\"senha\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
