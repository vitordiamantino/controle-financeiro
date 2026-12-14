# Controle Financeiro (Tostão)

Monorepo: `api/` (Java 21, Spring Boot, PostgreSQL, Flyway) e `web/` (React, Vite, TypeScript, Tailwind). O
`README.md` explica o que é, como rodar e as decisões técnicas.

## Comandos

| O quê | Onde | Comando |
|---|---|---|
| Banco local | raiz | `docker compose up -d db` |
| Testes da API (precisa do Docker) | `api/` | `./mvnw verify` |
| API local | `api/` | `./mvnw spring-boot:run` |
| Front local | `web/` | `npm run dev` |
| Lint e formato | `web/` | `npm run lint` (corrige com `npm run format`) |
| Testes de unidade do front | `web/` | `npm test` |
| Ponta a ponta | `web/` | `npm run e2e` |

## Regras do projeto

- Dinheiro é `BigDecimal` no Java e `NUMERIC(14,2)` no banco. Nunca `double`.
- Toda consulta filtra pelo `usuario_id` da sessão, lido no servidor. Recurso de outro usuário responde 404.
- Mudança de esquema é uma migração nova em `api/src/main/resources/db/migration/`. Migração publicada não se edita.
- O front fala com a API só por `web/src/lib/api.ts`, em `/api/*` (mesma origem). Sem token em `localStorage`.
- Texto da interface em português, sem travessão.

## Padrão de trabalho (qualquer agente, qualquer modelo)

- Toda correção, melhoria ou função nova: Issue no GitHub antes de codar, branch própria e PR com `Closes #N`.
- Merge na branch de produção é deploy e só acontece com aval humano. Urgência com aval: Issue e PR em até 24h.
- Interface: dado assíncrono com skeleton, lazy loading e progresso; mudança de estado com entrada, saída e carregamento
  suaves; `prefers-reduced-motion` respeitado; conteúdo estático sem skeleton falso. Referência:
  https://github.com/kylezantos/design-motion-principles
- Sistema: Sentry sem dado pessoal, Biome, commitlint, Knip, testes unitários e de integração, Playwright nos fluxos
  críticos e Codecov. arch-contract em TypeScript; Stryker em módulo de dinheiro, autenticação e dado sensível;
  OpenTelemetry com backend de várias etapas.
