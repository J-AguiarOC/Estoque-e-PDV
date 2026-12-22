package com.estoque.web;

import com.estoque.model.Produto;
import com.estoque.service.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Carga do catálogo de uma loja de ferragens ({@code dados/catalogo-ferragem.csv}, mais de 200 produtos):
 * o arquivo entregue ao cliente precisa passar na importação sem nenhum erro.
 */
@WithMockUser(username = "estoquista", roles = "ESTOQUE")
class CatalogoFerragemIntegrationTest extends IntegrationTestBase {

    private static final Path ARQUIVO = Path.of("dados", "catalogo-ferragem.csv");

    private ResultActions enviar(boolean simular) throws Exception {
        return mvc.perform(post("/api/produtos/importacao").param("simular", String.valueOf(simular))
                .contentType(MediaType.parseMediaType("text/csv")).content(Files.readAllBytes(ARQUIVO)));
    }

    private int linhasDoArquivo() throws Exception {
        return (int) Files.readAllLines(ARQUIVO).stream().filter(l -> !l.isBlank()).count() - 1;
    }

    @Test
    void catalogoTemMaisDe200ProdutosESimulacaoNaoTemErros() throws Exception {
        int esperado = linhasDoArquivo();
        assertThat(esperado).isGreaterThanOrEqualTo(200);
        enviar(true).andExpect(status().isOk())
                .andExpect(jsonPath("$.linhas").value(esperado))
                .andExpect(jsonPath("$.validas").value(esperado))
                .andExpect(jsonPath("$.totalErros").value(0))
                .andExpect(jsonPath("$.colunasIgnoradas.length()").value(0));
        assertThat(produtoRepository.count()).isZero();
    }

    @Test
    void importaTudoComEstoqueInicialPrecosCoerentesECodigosDeBarrasUnicos() throws Exception {
        int esperado = linhasDoArquivo();
        enviar(false).andExpect(status().isOk())
                .andExpect(jsonPath("$.importados").value(esperado))
                .andExpect(jsonPath("$.totalErros").value(0));

        List<Produto> produtos = produtoRepository.findAll();
        assertThat(produtos).hasSize(esperado);
        assertThat(produtos).extracting(Produto::getCodigoBarras).doesNotContainNull().doesNotHaveDuplicates();
        assertThat(produtos).allSatisfy(p -> {
            assertThat(p.getPrecoVenda()).as("venda de %s", p.getSku()).isGreaterThan(p.getPrecoCusto());
            assertThat(p.getQuantidadeEstoque()).as("estoque de %s", p.getSku()).isGreaterThan(BigDecimal.ZERO);
            assertThat(p.getCodigoBarras()).hasSize(13);
        });
        // variedade do catálogo: unidades inteiras e fracionadas
        assertThat(produtos).extracting(p -> p.getUnidade().name()).contains("UN", "CX", "PCT", "KG", "M", "L");
        // 1 entrada de estoque por produto, com origem MANUAL
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM movimentacoes_estoque WHERE tipo = 'ENTRADA'",
                Integer.class)).isEqualTo(esperado);

        // o leitor encontra um produto pelo código de barras
        Produto exemplo = produtos.getFirst();
        mvc.perform(get("/api/produtos/codigo/{c}", exemplo.getCodigoBarras()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value(exemplo.getSku()));
    }

    @Test
    void importarDeNovoRecusaTudoPorSkuExistenteESemDuplicar() throws Exception {
        int esperado = linhasDoArquivo();
        enviar(false).andExpect(status().isOk());
        enviar(false).andExpect(status().isOk())
                .andExpect(jsonPath("$.importados").value(0))
                .andExpect(jsonPath("$.totalErros").value(esperado));
        assertThat(produtoRepository.count()).isEqualTo(esperado);
    }
}
