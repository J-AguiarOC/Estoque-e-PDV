import { describe, expect, it } from 'vitest';
import type { Perfil, Usuario } from '../../api/tipos';
import { acoesNoUsuario, perfisGerenciaveis, problemasDaSenha, validarEdicao, validarNovoUsuario } from './formUsuario';

describe('problemasDaSenha (espelho de PoliticaSenha; a API decide)', () => {
  it('aceita senha forte', () => {
    expect(problemasDaSenha('Balcao2026x', 'joao')).toEqual([]);
  });

  it('lista cada regra que falta', () => {
    expect(problemasDaSenha('abc', 'joao')).toEqual([
      'mínimo de 10 caracteres',
      'pelo menos uma letra maiúscula',
      'pelo menos um número',
    ]);
  });

  it('não pode conter o login, sem diferença de maiúsculas', () => {
    expect(problemasDaSenha('Joao2026Balcao', 'JOAO')).toEqual(['não pode conter o login']);
  });

  it('acentos contam 2 bytes no limite de 72', () => {
    expect(problemasDaSenha('Á1' + 'ã'.repeat(35), 'x')).toContain('máximo de 72 bytes (letras acentuadas contam 2)');
  });
});

describe('validarNovoUsuario', () => {
  it('login no formato da API, nome e senha obrigatórios', () => {
    const { req, erros } = validarNovoUsuario({ login: 'jo ão', nome: ' ', senha: '', perfil: 'VENDAS' });
    expect(req).toBeNull();
    expect(Object.keys(erros).sort()).toEqual(['login', 'nome', 'senha']);
  });

  it('pedido aparado, com o login em minúsculas', () => {
    const { req } = validarNovoUsuario({ login: ' Maria.Silva ', nome: ' Maria ', senha: 'Balcao2026x', perfil: 'CAIXA' });
    expect(req).toEqual({ login: 'maria.silva', nome: 'Maria', senha: 'Balcao2026x', perfil: 'CAIXA' });
  });
});

describe('validarEdicao', () => {
  it('nome obrigatório', () => {
    expect(validarEdicao({ nome: '', perfil: 'VENDAS' }).erros.nome).toBeTruthy();
    expect(validarEdicao({ nome: ' Ana ', perfil: 'VENDAS' }).req).toEqual({ nome: 'Ana', perfil: 'VENDAS' });
  });
});

describe('acoesNoUsuario', () => {
  const u = (login: string, ativo = true): Usuario => ({ id: 1, login, nome: 'X', perfil: 'ADMIN', ativo, dataCriacao: '' });

  const com = (perfil: Perfil, login = 'x'): Usuario => ({ ...u(login), perfil });

  it('o próprio usuário não se desativa nem muda o próprio perfil', () => {
    expect(acoesNoUsuario(u('admin'), 'admin', 'ADMIN')).toEqual({ alternarAtivo: false, mudarPerfil: false, gerenciavel: true });
  });

  it('o ADMIN gerencia todos os demais (a API ainda protege o último ADMIN)', () => {
    for (const perfil of ['ADMIN', 'GERENTE', 'ESTOQUE', 'VENDAS', 'CAIXA'] as const) {
      expect(acoesNoUsuario(com(perfil), 'admin', 'ADMIN')).toEqual({ alternarAtivo: true, mudarPerfil: true, gerenciavel: true });
    }
  });

  it('o GERENTE gerencia APENAS perfis abaixo dele: ESTOQUE, VENDAS e CAIXA', () => {
    for (const perfil of ['ESTOQUE', 'VENDAS', 'CAIXA'] as const) {
      expect(acoesNoUsuario(com(perfil), 'ruan', 'GERENTE').gerenciavel).toBe(true);
    }
    for (const perfil of ['ADMIN', 'GERENTE'] as const) {
      expect(acoesNoUsuario(com(perfil), 'ruan', 'GERENTE')).toEqual({ alternarAtivo: false, mudarPerfil: false, gerenciavel: false });
    }
  });
});

describe('perfisGerenciaveis', () => {
  it('ADMIN escolhe qualquer perfil; GERENTE só os abaixo dele; os demais nenhum', () => {
    expect(perfisGerenciaveis('ADMIN')).toEqual(['CAIXA', 'VENDAS', 'ESTOQUE', 'GERENTE', 'ADMIN']);
    expect(perfisGerenciaveis('GERENTE')).toEqual(['CAIXA', 'VENDAS', 'ESTOQUE']);
    expect(perfisGerenciaveis('VENDAS')).toEqual([]);
  });
});
