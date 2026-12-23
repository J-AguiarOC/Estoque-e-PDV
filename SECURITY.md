# Política de segurança

## Como reportar uma vulnerabilidade

**Não abra uma issue pública** para falhas de segurança.

Use o relato privado do GitHub: aba **Security → Report a vulnerability** deste repositório
(<https://github.com/J-AguiarOC/estoque-os2/security/advisories/new>).

Inclua, se possível: o que acontece, os passos para reproduzir, a versão ou o commit
e o impacto que você enxerga. Não inclua dados reais de clientes ou de produção.

## O que esperar

- Confirmação de recebimento em até 7 dias.
- Avaliação e retorno sobre a correção em até 30 dias.
- Crédito pela descoberta, se você quiser, depois da correção.

Este é um projeto individual de portfólio, sem garantia de prazo de suporte.

## Escopo

Vale para o código deste repositório: API (Spring Boot), interface web (`frontend/`),
migrações, scripts e a configuração Docker/Caddy.

Fora do escopo: instalações de terceiros (a configuração e a senha são de quem implanta),
ataques de negação de serviço por volume e vulnerabilidades já corrigidas em versões antigas.

## Versões com correção

Só a branch `main` recebe correções.

## Para quem implanta

Antes de colocar em produção, siga o [Guia de Implantação](docs/guia-implantacao.md):
defina uma `ADMIN_PASSWORD` forte, use um usuário de banco só com DML para a aplicação
(`DB_APP_USER`), mantenha o `.env` fora do Git e faça backup com `scripts/backup.sh`.
