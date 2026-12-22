package com.estoque.web;

import com.estoque.model.Perfil;
import com.estoque.service.IntegrationTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.hamcrest.Matchers.containsString;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Perfil GERENTE: os poderes do ADMIN, mas em usuários gerencia APENAS perfis abaixo dele
 * (ESTOQUE, VENDAS e CAIXA). Nunca um ADMIN, nunca outro GERENTE. Só o ADMIN gerencia GERENTEs.
 */
class GerenteIntegrationTest extends IntegrationTestBase {

    private static final String SENHA = "Balcao2026x";
    private static final RequestPostProcessor ADMIN = httpBasic("admin", "admin123");
    private static final RequestPostProcessor GERENTE = httpBasic("ruan", SENHA);

    private long idAdmin;
    private long idOutroGerente;
    private long idVendas;

    @BeforeEach
    void usuarios() throws Exception {
        idAdmin = jdbc.queryForObject("SELECT id FROM usuarios WHERE login = 'admin'", Long.class);
        criar(ADMIN, "ruan", "GERENTE").andExpect(status().isCreated());
        idOutroGerente = id(criar(ADMIN, "carla", "GERENTE"));
        idVendas = id(criar(ADMIN, "joao", "VENDAS"));
    }

    private ResultActions criar(RequestPostProcessor quem, String login, String perfil) throws Exception {
        return mvc.perform(post("/api/usuarios").with(quem).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"login":"%s","nome":"Teste","senha":"%s","perfil":"%s"}""".formatted(login, SENHA, perfil)));
    }

    private static long id(ResultActions r) throws Exception {
        return Long.parseLong(r.andReturn().getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    private ResultActions editar(long id, String perfil) throws Exception {
        return mvc.perform(put("/api/usuarios/{id}", id).with(GERENTE).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Novo\",\"perfil\":\"%s\"}".formatted(perfil)));
    }

    private ResultActions mudarStatus(long id, boolean ativo) throws Exception {
        return mvc.perform(patch("/api/usuarios/{id}/status", id).with(GERENTE)
                .contentType(MediaType.APPLICATION_JSON).content("{\"ativo\":" + ativo + "}"));
    }

    private ResultActions senha(long id) throws Exception {
        return mvc.perform(put("/api/usuarios/{id}/senha", id).with(GERENTE)
                .contentType(MediaType.APPLICATION_JSON).content("{\"senha\":\"Outra2026xy\"}"));
    }

    @Test
    void gerenteCriaUsuariosDePerfilAbaixoDele() throws Exception {
        for (String perfil : new String[] {"ESTOQUE", "VENDAS", "CAIXA"}) {
            criar(GERENTE, "novo_" + perfil.toLowerCase(), perfil).andExpect(status().isCreated())
                    .andExpect(jsonPath("$.perfil").value(perfil));
        }
    }

    @Test
    void gerenteNaoCriaAdminNemGerente() throws Exception {
        criar(GERENTE, "novoadm", "ADMIN").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(containsString("abaixo dele")));
        criar(GERENTE, "novoger", "GERENTE").andExpect(status().isUnprocessableEntity());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuarios WHERE login IN ('novoadm','novoger')",
                Integer.class)).isZero();
    }

    @Test
    void gerenteAlteraEDesativaUsuariosAbaixoDele() throws Exception {
        editar(idVendas, "CAIXA").andExpect(status().isOk()).andExpect(jsonPath("$.perfil").value("CAIXA"));
        senha(idVendas).andExpect(status().isNoContent());
        mudarStatus(idVendas, false).andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));
        mudarStatus(idVendas, true).andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(true));
    }

    @Test
    void gerenteNaoPromoveNinguemParaAdminNemGerente() throws Exception {
        editar(idVendas, "ADMIN").andExpect(status().isUnprocessableEntity());
        editar(idVendas, "GERENTE").andExpect(status().isUnprocessableEntity());
        assertThat(perfilDe(idVendas)).isEqualTo(Perfil.VENDAS.name());
    }

    @Test
    void gerenteNaoMexeEmAdmin() throws Exception {
        editar(idAdmin, "VENDAS").andExpect(status().isUnprocessableEntity());
        mudarStatus(idAdmin, false).andExpect(status().isUnprocessableEntity());
        senha(idAdmin).andExpect(status().isUnprocessableEntity());
        assertThat(perfilDe(idAdmin)).isEqualTo("ADMIN");
        assertThat(jdbc.queryForObject("SELECT ativo FROM usuarios WHERE id = ?", Boolean.class, idAdmin)).isTrue();
    }

    @Test
    void gerenteNaoMexeEmOutroGerenteNemEmSiMesmo() throws Exception {
        long idEu = jdbc.queryForObject("SELECT id FROM usuarios WHERE login = 'ruan'", Long.class);
        for (long alvo : new long[] {idOutroGerente, idEu}) {
            editar(alvo, "VENDAS").andExpect(status().isUnprocessableEntity());
            mudarStatus(alvo, false).andExpect(status().isUnprocessableEntity());
            senha(alvo).andExpect(status().isUnprocessableEntity());
            assertThat(perfilDe(alvo)).isEqualTo("GERENTE");
        }
    }

    @Test
    void adminGerenciaGerentes() throws Exception {
        mvc.perform(put("/api/usuarios/{id}", idOutroGerente).with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Carla\",\"perfil\":\"VENDAS\"}"))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/usuarios/{id}/status", idOutroGerente).with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ativo\":false}"))
                .andExpect(status().isOk());
    }

    @Test
    void gerenteTemOsPoderesDeGestaoDoAdmin() throws Exception {
        mvc.perform(get("/api/auditoria").with(GERENTE)).andExpect(status().isOk());
        mvc.perform(get("/api/usuarios").with(GERENTE)).andExpect(status().isOk());
        mvc.perform(post("/api/vendas/999999/cancelar").with(GERENTE).contentType(MediaType.APPLICATION_JSON)
                .content("{\"motivo\":\"teste\"}")).andExpect(status().isNotFound());
        mvc.perform(get("/api/me").with(GERENTE)).andExpect(jsonPath("$.perfil").value("GERENTE"));
    }

    @Test
    void gerenteNaoAcessaConsoleH2() throws Exception {
        mvc.perform(get("/h2-console/").with(GERENTE)).andExpect(status().isForbidden());
    }

    @Test
    void gerenteVeCustoDosProdutos() throws Exception {
        Long p = produto("SKU-G1", "5.00", "9.00", 3);
        mvc.perform(get("/api/produtos/{id}", p).with(GERENTE)).andExpect(status().isOk())
                .andExpect(jsonPath("$.precoCusto").exists());
    }

    private String perfilDe(long id) {
        return jdbc.queryForObject("SELECT perfil FROM usuarios WHERE id = ?", String.class, id);
    }
}
