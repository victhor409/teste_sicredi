package br.com.toolschallenge;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class PagamentoApiTest {
    @Autowired MockMvc mvc;
    private String body(String id) { return """
        {"transacao":{"cartao":"4444********1234","id":"%s","descricao":{"valor":"500.50","dataHora":"01/05/2021 18:30:00","estabelecimento":"PetShop Mundo cão"},"formaPagamento":{"tipo":"AVISTA","parcelas":"1"}}}
        """.formatted(id); }
    @Test void fluxoCompletoEConflitos() throws Exception {
        mvc.perform(post("/pagamentos").contentType(MediaType.APPLICATION_JSON).content(body("fluxo"))).andExpect(status().isCreated()).andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/pagamentos/fluxo"))).andExpect(jsonPath("$.transacao.descricao.status").value("AUTORIZADO")).andExpect(jsonPath("$.transacao.descricao.valor").value("500.50"));
        mvc.perform(post("/pagamentos").contentType(MediaType.APPLICATION_JSON).content(body("fluxo"))).andExpect(status().isConflict());
        mvc.perform(get("/pagamentos/fluxo")).andExpect(status().isOk()).andExpect(jsonPath("$.transacao.id").value("fluxo"));
        mvc.perform(get("/pagamentos")).andExpect(status().isOk()).andExpect(jsonPath("$[?(@.transacao.id == 'fluxo')]").exists());
        mvc.perform(post("/pagamentos/fluxo/estorno")).andExpect(status().isOk()).andExpect(jsonPath("$.transacao.descricao.status").value("CANCELADO"));
        mvc.perform(get("/pagamentos/fluxo")).andExpect(jsonPath("$.transacao.descricao.status").value("CANCELADO"));
        mvc.perform(post("/pagamentos/fluxo/estorno")).andExpect(status().isConflict());
        mvc.perform(get("/pagamentos/inexistente")).andExpect(status().isNotFound());
        mvc.perform(post("/pagamentos/inexistente/estorno")).andExpect(status().isNotFound());
    }
    @Test void validaEntrada() throws Exception {
        for (String json : new String[]{"{}", body("invalid1").replace("500.50", "-1.00"), body("invalid2").replace("01/05/2021", "31/02/2021"), body("invalid3").replace("AVISTA", "OUTRO"), body("invalid4").replace("\"1\"", "\"2\""), body("invalid5").replace("4444********1234", "4444555566661234")}) {
            mvc.perform(post("/pagamentos").contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isBadRequest());
        }
    }
}
