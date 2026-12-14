# Tostão: controle financeiro com dashboard

Aplicativo web para lançar receitas e despesas, definir um limite mensal por categoria e ver em um painel para onde
o dinheiro foi. Projeto de portfólio: o objetivo é mostrar um CRUD completo sobre banco relacional, com os cálculos
feitos em SQL, autenticação por sessão e testes contra um Postgres de verdade.

**Demo no ar:** https://controle-financeiro-olive-six.vercel.app (a hospedagem é gratuita; a primeira visita pode
levar alguns segundos enquanto a API acorda).

![Painel do Tostão: saldo do mês, receitas e despesas de 12 meses, saldo acumulado, gasto por categoria e orçamentos](docs/painel.png)

Quem abre a tela de entrada pode clicar em **Testar com dados fictícios**: a API cria uma conta descartável com 12
meses de lançamentos, que é apagada sozinha em 24 horas. Não precisa de cadastro para avaliar.

| Lançamentos | Orçamentos no celular |
|---|---|
| ![Lista de lançamentos com filtros por tipo e categoria](docs/lancamentos.png) | ![Orçamentos por categoria em tela de celular](docs/orcamentos-celular.png) |

## O que faz

- **Conta:** cadastro e login com e-mail e senha, conta de demonstração e exclusão da conta com todos os dados.
- **Categorias:** de receita ou de despesa; categoria com lançamentos não pode ser apagada.
- **Lançamentos:** criar, editar e apagar, com filtro por mês, tipo e categoria, ordenação por data ou valor e
  paginação feita no banco.
- **Orçamentos:** um limite por categoria de despesa em cada mês, comparado com o que já foi gasto.
- **Painel:** saldo do mês e variação contra o mês anterior, taxa de poupança, gasto por categoria com
  participação percentual, evolução de 12 meses com saldo acumulado e alerta de orçamento estourado.

## Stack

| Camada | Tecnologia |
|---|---|
| API | Java 21, Spring Boot 4, Spring Security, Spring Data JPA, JdbcClient, Flyway |
| Banco | PostgreSQL 18 |
| Front | React 19, TypeScript, Vite, Tailwind CSS 4, TanStack Query, React Router, Recharts |
| Testes | JUnit 5, Testcontainers, MockMvc, Vitest, Playwright |
| Qualidade | Biome, Knip, commitlint, GitHub Actions, Dependabot |

## Decisões técnicas

**Dinheiro nunca é `double`.** Os valores são `BigDecimal` no Java e `NUMERIC(14,2)` no banco, com
`CHECK (valor > 0)`. O tipo do lançamento (entrada ou saída) vem da categoria, então não existe valor negativo
guardado.

**As contas do painel são feitas em SQL, não em Java.** O [`DashboardRepository`](api/src/main/java/com/vitordiamantino/financeiro/dashboard/DashboardRepository.java)
usa `SUM(...) FILTER (WHERE ...)` para separar receitas e despesas em uma passada, função de janela
(`SUM(SUM(valor)) OVER ()`) para a participação de cada categoria, `generate_series` para que mês sem lançamento
apareça com zero, e `SUM(...) OVER (ORDER BY mes)` para o saldo acumulado. O CRUD comum usa JPA; a leitura
analítica usa SQL nativo com `JdbcClient`, cada ferramenta no que faz melhor.

**O dono do dado vem da sessão, nunca do front.** Toda consulta filtra pelo `usuario_id` do usuário autenticado,
lido no servidor. Pedir o lançamento de outra pessoa responde 404 (e não 403), para não revelar que o registro
existe. Há teste cobrindo leitura, edição, exclusão e uso de categoria alheia.

**Sessão em cookie `HttpOnly`, com proteção contra CSRF.** O JavaScript não enxerga a sessão, então nada de
token em `localStorage`. O front chama `/api/*` na mesma origem (proxy do Vite em desenvolvimento, rewrite da
Vercel em produção), o que dispensa CORS e evita o bloqueio de cookie de terceiros do Safari. Escritas levam o
token de CSRF no cabeçalho `X-XSRF-TOKEN`. No login o id da sessão é trocado, contra fixação de sessão.

**Limite de tentativas em duas camadas.** Login, cadastro e conta de demonstração aceitam 20 pedidos por minuto
por IP. Quem entra pelo site é contado no firewall da Vercel, que enxerga o IP do visitante; quem chama a API
direto é contado na própria API, pelo `CF-Connecting-IP` que a Cloudflare do Render preenche. Um contador só na
API não bastava: pelo site, cada pedido chegava por um IP de saída diferente. Medido em produção nos dois caminhos.

**O esquema é do Flyway.** O Hibernate roda com `ddl-auto=validate`: se a entidade e a migração divergirem, a
aplicação não sobe. As regras que protegem o dado estão no banco: chaves estrangeiras, `UNIQUE (usuario_id,
categoria_id, mes)` no orçamento e exclusão em cascata a partir do usuário.

**Erros em formato padrão.** A API responde `ProblemDetail` (RFC 9457); erros de validação trazem a mensagem de
cada campo, que o formulário mostra embaixo do campo certo.

**Gráficos com forma escolhida pelo dado.** Receita contra despesa em colunas agrupadas; saldo acumulado em um
gráfico próprio, em vez de um segundo eixo no mesmo gráfico; categorias em barras ordenadas de uma cor só;
orçamento em medidores com texto e ícone, para o estado não depender só da cor. Existe a tabela dos 12 meses
para quem prefere ler números. A paleta foi validada para daltonismo nos temas claro e escuro.

## Como rodar

Precisa de Docker, Java 21 e Node 22.

```bash
docker compose up -d db          # Postgres na porta 5433

cd api
./mvnw spring-boot:run           # API em http://localhost:8080

cd ../web
npm install
npm run dev                      # interface em http://localhost:5173
```

As migrações rodam sozinhas na subida da API. Para subir a API em contêiner em vez de pelo Maven:
`docker compose --profile api up -d`. As variáveis de ambiente estão descritas em [`.env.example`](.env.example).

## Testes

```bash
cd api && ./mvnw verify          # 27 testes; o Testcontainers sobe um Postgres real
cd web && npm test               # formatadores e máscara de moeda
cd web && npm run e2e            # Playwright: demo, novo lançamento, saldo do painel muda
```

- **Agregações:** cada consulta do painel é testada contra o Postgres, com os casos de borda: mês sem lançamento,
  virada de ano, centavos e dados de outro usuário no mesmo banco.
- **Segurança:** sem sessão a API responde 401, escrita sem token de CSRF responde 403 e um usuário não lê nem
  altera o dado de outro.
- **Ponta a ponta:** o Playwright entra como visitante, cria uma despesa e confere que o saldo do painel caiu
  exatamente no valor lançado, com o console do navegador limpo.

A integração contínua roda tudo isso a cada pull request, mais lint, tipos, build e auditoria de dependências.

## Estrutura

```
api/    Spring Boot. Pacotes por assunto: auth, categoria, transacao, orcamento, dashboard, config
web/    React. pages/ (telas), components/ (interface e gráficos), lib/ (API, formato, sessão), e2e/
docs/   capturas de tela usadas neste README
```

## Limites conhecidos

- **Sessão e limite de requisições ficam na memória da API.** Com uma instância só, basta. Com mais de uma,
  os dois iriam para um armazenamento compartilhado (Spring Session com Redis ou JDBC).
- **Hospedagem gratuita dorme.** Depois de um tempo parada, a API leva alguns segundos para acordar, e a sessão
  aberta se perde. A tela de entrada avisa quando o servidor está acordando.
- **Fora do escopo, por enquanto:** parcelamento, lançamento recorrente, importação de extrato e mais de uma
  moeda. Estão registrados como issues.

## Autor

Vitor Diamantino. [github.com/vitordiamantino](https://github.com/vitordiamantino)
