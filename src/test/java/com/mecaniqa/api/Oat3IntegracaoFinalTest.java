package com.mecaniqa.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Cenário de teste da OAT 3, mantido após a migração para JPA: executar as requisições pela API
 * e conferir direto nas tabelas do MySQL se as inserções e os relacionamentos foram gravados.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Oat3IntegracaoFinalTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EntityManager entityManager;

    private JsonNode enviar(MockHttpServletRequestBuilder request, String body, int status) throws Exception {
        String resposta = mvc.perform(request.contentType("application/json").content(body))
                .andExpect(status().is(status)).andReturn().getResponse().getContentAsString();
        return resposta.isEmpty() ? json.nullNode() : json.readTree(resposta);
    }

    @Test void crudsIntegradosPersistemNoMySqlComRelacionamentosCorretos() throws Exception {
        long peca = enviar(post("/api/pecas"),
                "{\"codigoBarras\":\"OAT3-001\",\"quantidadeEstoque\":5,\"categoria\":\"MOTOR\"}", 201)
                .get("codigo").asLong();
        long servico = enviar(post("/api/servicos"), "{\"nome\":\"Alinhamento\",\"custoTabelado\":80}", 201)
                .get("codigo").asLong();
        long pedido = enviar(post("/api/pedidos-pecas"), "{}", 201).get("codigo").asLong();
        enviar(post("/api/pedidos-pecas/" + pedido + "/itens"),
                "{\"codigoPeca\":" + peca + ",\"quantidade\":2}", 200);
        long os = enviar(post("/api/ordens-servico"),
                "{\"descricao\":\"OAT3\",\"codigosServicos\":[" + servico + "],\"codigosPedidosPecas\":[" + pedido + "]}", 201)
                .get("codigo").asLong();

        assertEquals(1, contar("SELECT COUNT(*) FROM peca WHERE codigo = ?1", peca));
        assertEquals(1, contar("SELECT COUNT(*) FROM servico WHERE codigo = ?1", servico));
        assertEquals(1, contar("SELECT COUNT(*) FROM pedido_pecas WHERE codigo = ?1", pedido));
        assertEquals(1, contar("SELECT COUNT(*) FROM ordem_servico WHERE codigo = ?1", os));
        assertEquals(1, contar("SELECT COUNT(*) FROM item_pedido WHERE pedido_codigo = ?1 AND peca_codigo = ?2 AND quantidade = 2",
                pedido, peca));
        assertEquals(1, contar("SELECT COUNT(*) FROM ordem_servico_servico WHERE ordem_servico_codigo = ?1 AND servico_codigo = ?2",
                os, servico));
        assertEquals(1, contar("SELECT COUNT(*) FROM ordem_servico_pedido_pecas WHERE ordem_servico_codigo = ?1 AND pedido_pecas_codigo = ?2",
                os, pedido));
    }

    @Test void excluirPecaVinculadaAPedidoRetorna409() throws Exception {
        long peca = enviar(post("/api/pecas"), "{\"categoria\":\"FREIOS\"}", 201).get("codigo").asLong();
        long pedido = enviar(post("/api/pedidos-pecas"), "{}", 201).get("codigo").asLong();
        enviar(post("/api/pedidos-pecas/" + pedido + "/itens"), "{\"codigoPeca\":" + peca + ",\"quantidade\":1}", 200);
        JsonNode erro = enviar(delete("/api/pecas/" + peca), "", 409);
        assertEquals(409, erro.get("status").asInt());
        mvc.perform(get("/api/pecas/" + peca)).andExpect(status().isOk());
    }

    private long contar(String sql, Object... parametros) {
        var consulta = entityManager.createNativeQuery(sql);
        for (int i = 0; i < parametros.length; i++) consulta.setParameter(i + 1, parametros[i]);
        return ((Number) consulta.getSingleResult()).longValue();
    }
}
