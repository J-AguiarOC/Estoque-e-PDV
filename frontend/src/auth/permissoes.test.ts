import { describe, expect, it } from 'vitest';
import type { Perfil } from '../api/tipos';
import { pode, podeAcessar, telaInicial, type Acao, type Tela } from './permissoes';

const telasDe = (perfil: Perfil): Tela[] =>
  (
    ['venda', 'caixa', 'vendas', 'clientes', 'produtos', 'ordens', 'relatorios', 'usuarios', 'auditoria'] as const
  ).filter((t) => podeAcessar(perfil, t));

const quemPode = (acao: Acao): Perfil[] =>
  (['ADMIN', 'GERENTE', 'ESTOQUE', 'VENDAS', 'CAIXA'] as const).filter((p) => pode(p, acao));

describe('telas por perfil', () => {
  it('ADMIN e GERENTE veem tudo', () => {
    expect(telasDe('ADMIN')).toHaveLength(9);
    expect(telasDe('GERENTE')).toHaveLength(9);
  });

  it('CAIXA fica no balcão: venda, caixa, as próprias vendas, clientes e os próprios relatórios', () => {
    expect(telasDe('CAIXA')).toEqual(['venda', 'caixa', 'vendas', 'clientes', 'relatorios']);
  });

  it('ESTOQUE não vende, não abre caixa e não vê clientes (LGPD)', () => {
    expect(telasDe('ESTOQUE')).toEqual(['produtos', 'ordens', 'relatorios']);
  });

  it('VENDAS vende e consulta, sem usuários nem auditoria', () => {
    expect(telasDe('VENDAS')).toEqual(['venda', 'caixa', 'vendas', 'clientes', 'produtos', 'ordens', 'relatorios']);
  });

  it('tela inicial é a de venda, menos para o ESTOQUE', () => {
    expect(telaInicial('CAIXA')).toBe('venda');
    expect(telaInicial('VENDAS')).toBe('venda');
    expect(telaInicial('ADMIN')).toBe('venda');
    expect(telaInicial('ESTOQUE')).toBe('produtos');
    for (const perfil of ['ADMIN', 'GERENTE', 'ESTOQUE', 'VENDAS', 'CAIXA'] as const) {
      expect(podeAcessar(perfil, telaInicial(perfil))).toBe(true);
    }
  });
});

describe('ações (seção 5 do escopo e SecurityConfig)', () => {
  it('só ADMIN e GERENTE alteram preço, passa do limite de desconto, cancela venda e opera caixa alheio', () => {
    for (const acao of ['alterarPreco', 'descontoAcimaDoLimite', 'cancelarVenda', 'operarCaixaAlheio'] as const) {
      expect(quemPode(acao)).toEqual(['ADMIN', 'GERENTE']);
    }
  });

  it('custo e cadastro de produto: ADMIN e ESTOQUE', () => {
    expect(quemPode('verCusto')).toEqual(['ADMIN', 'GERENTE', 'ESTOQUE']);
    expect(quemPode('editarProduto')).toEqual(['ADMIN', 'GERENTE', 'ESTOQUE']);
  });

  it('caixas e vendas de todos os operadores: ADMIN e VENDAS', () => {
    expect(quemPode('verTodosOperadores')).toEqual(['ADMIN', 'GERENTE', 'VENDAS']);
  });

  it('clientes: o balcão cadastra, VENDAS altera, só ADMIN e GERENTE inativam', () => {
    expect(quemPode('cadastrarCliente')).toEqual(['ADMIN', 'GERENTE', 'VENDAS', 'CAIXA']);
    expect(quemPode('alterarCliente')).toEqual(['ADMIN', 'GERENTE', 'VENDAS']);
    expect(quemPode('inativarCliente')).toEqual(['ADMIN', 'GERENTE']);
  });

  it('OS: ADMIN e VENDAS abrem e editam; o ESTOQUE também finaliza (baixa as peças)', () => {
    expect(quemPode('editarOs')).toEqual(['ADMIN', 'GERENTE', 'VENDAS']);
    expect(quemPode('finalizarOs')).toEqual(['ADMIN', 'GERENTE', 'ESTOQUE', 'VENDAS']);
  });

  it('auditoria só para ADMIN e GERENTE', () => {
    expect(quemPode('verAuditoria')).toEqual(['ADMIN', 'GERENTE']);
  });
});
