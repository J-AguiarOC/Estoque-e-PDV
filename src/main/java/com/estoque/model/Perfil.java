package com.estoque.model;

/**
 * ADMIN: tudo. GERENTE: os poderes do ADMIN, exceto gerir usuários ADMIN e GERENTE (só os perfis abaixo dele).
 * CAIXA: operador de balcão do PDV (vende e opera o próprio caixa; não vê custo).
 */
public enum Perfil {
    ADMIN, GERENTE, ESTOQUE, VENDAS, CAIXA;

    /** Poderes de gestão da operação (cancelar venda, preço, desconto sem limite, custo...): ADMIN e GERENTE. */
    public boolean temPoderDeGestao() {
        return this == ADMIN || this == GERENTE;
    }

    /** Perfis que um GERENTE pode criar, alterar, desativar e ter a senha redefinida por ele. */
    public boolean abaixoDoGerente() {
        return this == ESTOQUE || this == VENDAS || this == CAIXA;
    }
}
