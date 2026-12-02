package com.mecaniqa.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mecaniqa.api.controller.*;
import com.mecaniqa.api.exception.GlobalExceptionHandler;
import com.mecaniqa.api.mapper.*;
import com.mecaniqa.api.model.*;
import com.mecaniqa.api.repository.*;
import com.mecaniqa.api.service.*;
import jakarta.persistence.Entity;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** OAT 4: confere os requisitos da migração para Spring Data JPA e para o container IoC do Spring. */
@SpringBootTest
@AutoConfigureMockMvc
class Oat4MigracaoJpaTest {
    private static final List<Class<?>> REPOSITORIOS = List.of(
            PecaRepository.class, ServicoRepository.class, PedidoPecasRepository.class, OrdemServicoRepository.class);
    private static final List<Class<?>> SERVICOS = List.of(
            PecaService.class, ServicoService.class, PedidoPecasService.class, OrdemServicoService.class);
    private static final List<Class<?>> CONTROLLERS = List.of(
            PecaController.class, ServicoController.class, PedidoPecasController.class, OrdemServicoController.class);
    private static final List<Class<?>> MAPPERS = List.of(
            PecaMapper.class, ServicoMapper.class, PedidoPecasMapper.class, OrdemServicoMapper.class);

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired DataSource dataSource;
    @Autowired PecaRepository pecas;

    @Test void conectaAoMySqlPeloDataSourceDoSpring() throws Exception {
        try (var conexao = dataSource.getConnection()) {
            assertTrue(conexao.getMetaData().getDatabaseProductName().matches("(?i)mysql|mariadb"));
        }
    }

    @Test void entidadesSaoMapeadasComJpaEPossuemConstrutorPadrao() throws Exception {
        for (Class<?> entidade : List.of(Peca.class, Servico.class, PedidoPecas.class, ItemPedido.class, OrdemServico.class)) {
            assertTrue(entidade.isAnnotationPresent(Entity.class), entidade.getSimpleName());
            assertNotNull(entidade.getDeclaredConstructor(), entidade.getSimpleName());
        }
    }

    @Test void repositoriosSaoInterfacesJpaRepository() {
        for (Class<?> repositorio : REPOSITORIOS) {
            assertTrue(repositorio.isInterface(), repositorio.getSimpleName());
            assertTrue(JpaRepository.class.isAssignableFrom(repositorio), repositorio.getSimpleName());
            assertTrue(repositorio.isAnnotationPresent(Repository.class), repositorio.getSimpleName());
        }
    }

    @Test void beansSaoAnotadosENaoHaSingletonManual() {
        SERVICOS.forEach(c -> assertTrue(c.isAnnotationPresent(Service.class), c.getSimpleName()));
        CONTROLLERS.forEach(c -> assertTrue(c.isAnnotationPresent(RestController.class), c.getSimpleName()));
        MAPPERS.forEach(c -> assertTrue(c.isAnnotationPresent(Component.class), c.getSimpleName()));
        assertTrue(GlobalExceptionHandler.class.isAnnotationPresent(RestControllerAdvice.class));
        for (List<Class<?>> grupo : List.of(SERVICOS, CONTROLLERS, MAPPERS)) {
            for (Class<?> classe : grupo) {
                for (Method metodo : classe.getDeclaredMethods()) {
                    assertNotEquals("getInstance", metodo.getName(), classe.getSimpleName());
                }
                for (Field campo : classe.getDeclaredFields()) {
                    assertFalse(Modifier.isStatic(campo.getModifiers()) && campo.getType() == classe,
                            classe.getSimpleName() + " não deve guardar instância estática de si mesma");
                }
            }
        }
    }

    @Test void controllersDependemApenasDeServices() {
        for (Class<?> controller : CONTROLLERS) {
            for (Field campo : controller.getDeclaredFields()) {
                assertTrue(campo.getType().isAnnotationPresent(Service.class),
                        controller.getSimpleName() + "." + campo.getName() + " deve ser um Service");
            }
        }
    }

    @Test void consultaManualPorCodigoDeBarrasVirouDerivedQuery() throws Exception {
        String codigoBarras = "OAT4-" + System.nanoTime();
        long codigo = json.readTree(mvc.perform(post("/api/pecas").contentType("application/json")
                        .content("{\"codigoBarras\":\"" + codigoBarras + "\",\"categoria\":\"ELETRICA\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("codigo").asLong();
        assertEquals(codigo, pecas.findByCodigoBarras(codigoBarras).orElseThrow().getCodigo());
    }

    @Test void errosUsamPayloadPadronizadoDoHandlerGlobal() throws Exception {
        mvc.perform(get("/api/pecas/99999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").exists())
                .andExpect(jsonPath("$.caminho").value("/api/pecas/99999999"));
        mvc.perform(get("/api/servicos/99999999")).andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
        mvc.perform(post("/api/pecas").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensagem").exists());
        mvc.perform(patch("/api/pedidos-pecas/1/status").contentType("application/json").content("{\"status\":\"INVALIDO\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        mvc.perform(get("/api/pecas/abc")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
    }
}
