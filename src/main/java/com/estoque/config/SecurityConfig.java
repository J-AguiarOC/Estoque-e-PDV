package com.estoque.config;

import com.estoque.security.BloqueioLoginFilter;
import com.estoque.security.OrigemCruzadaFilter;
import com.estoque.security.TentativasLogin;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

/**
 * Regras de acesso por perfil. As regras são avaliadas na ordem:
 * a primeira que casar com a requisição vence, por isso as mais específicas vêm antes.
 *
 * ADMIN   -> tudo
 * GERENTE -> tudo, menos o console H2; em usuários só gerencia perfis abaixo dele (ESTOQUE, VENDAS, CAIXA),
 *            regra conferida no UsuarioService (a rota é a mesma do ADMIN)
 * ESTOQUE -> produtos, movimentações, finalização de OS, relatórios de valor e Curva ABC
 * VENDAS  -> consulta de produtos, ciclo das OS (inclusive finalização), relatório de baixo estoque,
 *            PDV (vender, o próprio caixa, consultar todos os caixas)
 * CAIXA   -> consulta de produtos, PDV (vender e o próprio caixa) e relatórios de vendas só dos próprios dados;
 *            nada de OS, cadastro ou relatórios de estoque
 *
 * Clientes: buscar e cadastrar ADMIN, VENDAS e CAIXA; alterar ADMIN e VENDAS; inativar e reativar só ADMIN.
 *
 * PDV, conforme a tabela da seção 5 do escopo:
 * - cancelar venda e devolução: só ADMIN;
 * - de quem é cada caixa (o próprio, ou qualquer um para o ADMIN) é conferido no CaixaService;
 * - desconto acima do limite e alteração de preço (só ADMIN) são regras da venda, não da rota.
 *
 * Preço de custo: só ADMIN e ESTOQUE o recebem nas respostas (lista branca em
 * {@link com.estoque.security.VisibilidadeCusto}; campos marcados com {@link com.estoque.dto.Custo}).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, TentativasLogin tentativas,
                                           ObjectMapper json) throws Exception {
        http
            // API stateless com HTTP Basic: o token de CSRF (de sessão com cookie) dá lugar ao
            // OrigemCruzadaFilter, que recusa escrita vinda de outro site (auditoria #11)
            .csrf(csrf -> csrf.disable())
            .addFilterBefore(new OrigemCruzadaFilter(json), BasicAuthenticationFilter.class)
            // força bruta: login+IP ou IP bloqueado recebe 429 antes de a senha ser verificada
            .addFilterBefore(new BloqueioLoginFilter(tentativas, json), BasicAuthenticationFilter.class)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(h -> h.frameOptions(f -> f.sameOrigin()))
            .httpBasic(Customizer.withDefaults())
            .authorizeHttpRequests(auth -> auth
                // públicos: health check do Docker/monitoramento e documentação
                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers("/h2-console/**").hasRole("ADMIN")
                // usuários
                .requestMatchers("/api/usuarios/**").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers("/api/auditoria/**").hasAnyRole("ADMIN", "GERENTE")
                // PDV: caixa e vendas (ESTOQUE fica de fora)
                .requestMatchers("/api/caixas/**").hasAnyRole("ADMIN", "GERENTE", "VENDAS", "CAIXA")
                .requestMatchers(HttpMethod.POST, "/api/vendas/*/cancelar", "/api/vendas/*/devolucoes")
                    .hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers("/api/vendas/**").hasAnyRole("ADMIN", "GERENTE", "VENDAS", "CAIXA")
                // clientes (LGPD: ESTOQUE fica de fora; o balcão busca e cadastra, mas não altera nem inativa)
                .requestMatchers(HttpMethod.GET, "/api/clientes/**").hasAnyRole("ADMIN", "GERENTE", "VENDAS", "CAIXA")
                .requestMatchers(HttpMethod.POST, "/api/clientes").hasAnyRole("ADMIN", "GERENTE", "VENDAS", "CAIXA")
                .requestMatchers(HttpMethod.PUT, "/api/clientes/*").hasAnyRole("ADMIN", "GERENTE", "VENDAS")
                .requestMatchers("/api/clientes/**").hasAnyRole("ADMIN", "GERENTE")
                // relatórios de vendas e caixa: o CAIXA recebe só os próprios dados (RelatorioVendasService)
                .requestMatchers(HttpMethod.GET, "/api/relatorios/vendas/**").hasAnyRole("ADMIN", "GERENTE", "VENDAS", "CAIXA")
                .requestMatchers(HttpMethod.GET, "/api/relatorios/baixo-estoque")
                    .hasAnyRole("ADMIN", "GERENTE", "ESTOQUE", "VENDAS")
                .requestMatchers("/api/relatorios/**").hasAnyRole("ADMIN", "GERENTE", "ESTOQUE")
                // produtos e movimentações
                .requestMatchers(HttpMethod.GET, "/api/produtos/**").hasAnyRole("ADMIN", "GERENTE", "ESTOQUE", "VENDAS", "CAIXA")
                .requestMatchers("/api/produtos/**").hasAnyRole("ADMIN", "GERENTE", "ESTOQUE")
                // ordens de serviço
                .requestMatchers(HttpMethod.GET, "/api/ordens-servico/**").hasAnyRole("ADMIN", "GERENTE", "ESTOQUE", "VENDAS")
                .requestMatchers(HttpMethod.PATCH, "/api/ordens-servico/*/finalizar")
                    .hasAnyRole("ADMIN", "GERENTE", "ESTOQUE", "VENDAS")
                .requestMatchers("/api/ordens-servico/**").hasAnyRole("ADMIN", "GERENTE", "VENDAS")
                .anyRequest().authenticated());
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
