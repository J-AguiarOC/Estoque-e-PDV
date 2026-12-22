/**
 * Espelho do SecurityConfig (GERENTE = ADMIN nas telas e ações; a diferença está em usuários, ver formUsuario), só para mostrar ou esconder telas e botões.
 * A barreira real é a API: o que aparece aqui por engano ainda recebe 403.
 */
import type { Perfil } from '../api/tipos';

export type Tela =
  | 'venda'
  | 'caixa'
  | 'vendas'
  | 'clientes'
  | 'produtos'
  | 'ordens'
  | 'relatorios'
  | 'usuarios'
  | 'auditoria';

const TELAS: Record<Tela, readonly Perfil[]> = {
  venda: ['ADMIN', 'GERENTE', 'VENDAS', 'CAIXA'],
  caixa: ['ADMIN', 'GERENTE', 'VENDAS', 'CAIXA'],
  vendas: ['ADMIN', 'GERENTE', 'VENDAS', 'CAIXA'], // o CAIXA vê só as próprias (filtro na API)
  clientes: ['ADMIN', 'GERENTE', 'VENDAS', 'CAIXA'], // LGPD: o ESTOQUE não vê clientes
  // a API deixa o CAIXA consultar produtos, mas ele busca pela tela de venda; menu enxuto no balcão
  produtos: ['ADMIN', 'GERENTE', 'ESTOQUE', 'VENDAS'],
  ordens: ['ADMIN', 'GERENTE', 'ESTOQUE', 'VENDAS'],
  // abas por perfil em paginas/relatorios: o CAIXA vê os de vendas só com os próprios dados; ESTOQUE, só os de estoque
  relatorios: ['ADMIN', 'GERENTE', 'ESTOQUE', 'VENDAS', 'CAIXA'],
  usuarios: ['ADMIN', 'GERENTE'],
  auditoria: ['ADMIN', 'GERENTE'],
};

export type Acao =
  | 'alterarPreco'
  | 'descontoAcimaDoLimite'
  | 'cancelarVenda'
  | 'verCusto'
  | 'editarProduto'
  | 'verTodosOperadores'
  | 'operarCaixaAlheio'
  | 'cadastrarCliente'
  | 'alterarCliente'
  | 'inativarCliente'
  | 'listarTodosClientes'
  | 'editarOs'
  | 'finalizarOs'
  | 'verAuditoria';

/** Tabela da seção 5 do escopo do PDV e regras de clientes (SecurityConfig). */
const ACOES: Record<Acao, readonly Perfil[]> = {
  alterarPreco: ['ADMIN', 'GERENTE'],
  descontoAcimaDoLimite: ['ADMIN', 'GERENTE'],
  cancelarVenda: ['ADMIN', 'GERENTE'], // e devolução
  verCusto: ['ADMIN', 'GERENTE', 'ESTOQUE'],
  editarProduto: ['ADMIN', 'GERENTE', 'ESTOQUE'], // cadastro, inativação e movimentação de estoque
  verTodosOperadores: ['ADMIN', 'GERENTE', 'VENDAS'], // caixas e vendas de todos; o CAIXA só os próprios
  operarCaixaAlheio: ['ADMIN', 'GERENTE'], // sangria, suprimento e fechamento do caixa de outro operador
  cadastrarCliente: ['ADMIN', 'GERENTE', 'VENDAS', 'CAIXA'],
  alterarCliente: ['ADMIN', 'GERENTE', 'VENDAS'],
  inativarCliente: ['ADMIN', 'GERENTE'], // e reativar
  listarTodosClientes: ['ADMIN', 'GERENTE'], // e ver o CPF/CNPJ inteiro; os demais buscam com termo (LGPD, ClienteService)
  editarOs: ['ADMIN', 'GERENTE', 'VENDAS'], // abrir, editar, iniciar, aguardar peças e cancelar; o preço da peça é 'alterarPreco'
  finalizarOs: ['ADMIN', 'GERENTE', 'ESTOQUE', 'VENDAS'], // baixa as peças do estoque
  verAuditoria: ['ADMIN', 'GERENTE'],
};

export function podeAcessar(perfil: Perfil, tela: Tela): boolean {
  return TELAS[tela].includes(perfil);
}

export function pode(perfil: Perfil, acao: Acao): boolean {
  return ACOES[acao].includes(perfil);
}

/** Para onde vai depois do login. */
export function telaInicial(perfil: Perfil): Tela {
  return perfil === 'ESTOQUE' ? 'produtos' : 'venda';
}
