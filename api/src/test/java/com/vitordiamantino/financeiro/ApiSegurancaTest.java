package com.vitordiamantino.financeiro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.vitordiamantino.financeiro.auth.Usuario;
import com.vitordiamantino.financeiro.auth.UsuarioLogado;
import com.vitordiamantino.financeiro.auth.UsuarioRepository;
import com.vitordiamantino.financeiro.categoria.Categoria;
import com.vitordiamantino.financeiro.categoria.CategoriaRepository;
import com.vitordiamantino.financeiro.categoria.TipoCategoria;
import com.vitordiamantino.financeiro.transacao.Transacao;
import com.vitordiamantino.financeiro.transacao.TransacaoRepository;

import jakarta.persistence.EntityManagerFactory;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A API pelo HTTP: quem não está logado não entra, e um usuário não alcança o dado de outro. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ApiSegurancaTest {

	@Autowired
	MockMvc mvc;

	@Autowired
	UsuarioRepository usuarios;

	@Autowired
	CategoriaRepository categorias;

	@Autowired
	TransacaoRepository transacoes;

	@Autowired
	JdbcClient jdbc;

	@Autowired
	EntityManagerFactory fabrica;

	@Test
	void semSessaoRespondeNaoAutorizado() throws Exception {
		mvc.perform(get("/api/transacoes")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/categorias")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/orcamentos")).andExpect(status().isUnauthorized());
		// "Quem sou eu" sem sessão é uma resposta vazia, não um erro.
		mvc.perform(get("/api/auth/me")).andExpect(status().isNoContent());
	}

	@Test
	void escritaSemTokenDeCsrfEhRecusada() throws Exception {
		Usuario ana = novoUsuario();

		mvc.perform(post("/api/categorias").with(logado(ana))
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"nome\":\"Mercado\",\"tipo\":\"DESPESA\"}")).andExpect(status().isForbidden());
	}

	@Test
	void usuarioNaoLeNemAlteraLancamentoDeOutro() throws Exception {
		Usuario ana = novoUsuario();
		Usuario bruno = novoUsuario();
		Categoria mercadoDaAna = categorias.save(new Categoria(ana.getId(), "Mercado", TipoCategoria.DESPESA));
		Transacao compraDaAna = transacoes.save(new Transacao(ana.getId(), mercadoDaAna, LocalDate.now(),
				new BigDecimal("150.00"), "Compra da Ana"));
		String corpo = "{\"categoriaId\":%d,\"data\":\"%s\",\"valor\":1.00,\"descricao\":\"invasão\"}"
			.formatted(mercadoDaAna.getId(), LocalDate.now());

		mvc.perform(get("/api/transacoes").with(logado(bruno)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.total").value(0));
		mvc.perform(put("/api/transacoes/" + compraDaAna.getId()).with(logado(bruno))
			.with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content(corpo)).andExpect(status().isNotFound());
		mvc.perform(delete("/api/transacoes/" + compraDaAna.getId()).with(logado(bruno)).with(csrf()))
			.andExpect(status().isNotFound());
		// Bruno também não consegue lançar na categoria da Ana.
		mvc.perform(post("/api/transacoes").with(logado(bruno))
			.with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content(corpo)).andExpect(status().isUnprocessableEntity());
		mvc.perform(delete("/api/categorias/" + mercadoDaAna.getId()).with(logado(bruno)).with(csrf()))
			.andExpect(status().isNotFound());

		assertThat(transacoes.findById(compraDaAna.getId())).get()
			.extracting(Transacao::getDescricao)
			.isEqualTo("Compra da Ana");
	}

	@Test
	void crudDeLancamentoComFiltrosEValidacao() throws Exception {
		Usuario ana = novoUsuario();
		Categoria mercado = categorias.save(new Categoria(ana.getId(), "Mercado", TipoCategoria.DESPESA));
		Categoria salario = categorias.save(new Categoria(ana.getId(), "Salário", TipoCategoria.RECEITA));
		transacoes.save(new Transacao(ana.getId(), salario, LocalDate.now(), new BigDecimal("3000.00"), "Salário"));

		mvc.perform(post("/api/transacoes").with(logado(ana))
			.with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"categoriaId\":%d,\"data\":\"%s\",\"valor\":89.90,\"descricao\":\"Feira\"}"
				.formatted(mercado.getId(), LocalDate.now())))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.valor").value(89.90))
			.andExpect(jsonPath("$.categoria.tipo").value("DESPESA"));

		mvc.perform(get("/api/transacoes").with(logado(ana))).andExpect(jsonPath("$.total").value(2));
		mvc.perform(get("/api/transacoes?tipo=DESPESA").with(logado(ana)))
			.andExpect(jsonPath("$.itens", hasSize(1)))
			.andExpect(jsonPath("$.itens[0].descricao").value("Feira"));
		mvc.perform(get("/api/transacoes?categoriaId=" + salario.getId() + "&ordenar=valor&direcao=asc")
			.with(logado(ana))).andExpect(jsonPath("$.itens", hasSize(1)));
		mvc.perform(get("/api/transacoes?mes=2001-01").with(logado(ana))).andExpect(jsonPath("$.total").value(0));

		mvc.perform(post("/api/transacoes").with(logado(ana))
			.with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"categoriaId\":%d,\"data\":\"%s\",\"valor\":-5,\"descricao\":\"\"}".formatted(mercado.getId(),
					LocalDate.now())))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.campos.valor").exists())
			.andExpect(jsonPath("$.campos.descricao").exists());

		// Categoria com lançamento não pode ser apagada.
		mvc.perform(delete("/api/categorias/" + mercado.getId()).with(logado(ana)).with(csrf()))
			.andExpect(status().isConflict());
	}

	@Test
	void cadastroAbreSessaoELoginConfereASenha() throws Exception {
		String email = UUID.randomUUID() + "@teste.invalid";
		String cadastro = "{\"nome\":\"Ana\",\"email\":\"%s\",\"senha\":\"senha-segura-1\"}".formatted(email);

		MockHttpSession sessao = (MockHttpSession) mvc
			.perform(post("/api/auth/cadastro").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(cadastro))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.email").value(email))
			.andExpect(jsonPath("$.senhaHash").doesNotExist())
			.andReturn()
			.getRequest()
			.getSession();
		mvc.perform(get("/api/auth/me").session(sessao)).andExpect(status().isOk());

		mvc.perform(post("/api/auth/cadastro").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(cadastro))
			.andExpect(status().isConflict());
		mvc.perform(post("/api/auth/login").with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"%s\",\"senha\":\"senha-errada\"}".formatted(email)))
			.andExpect(status().isUnauthorized());
		mvc.perform(post("/api/auth/login").with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"%s\",\"senha\":\"senha-segura-1\"}".formatted(email))).andExpect(status().isOk());
		mvc.perform(post("/api/auth/cadastro").with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"nome\":\"Ana\",\"email\":\"nao-e-email\",\"senha\":\"curta\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.campos.senha").exists())
			.andExpect(jsonPath("$.campos.email").exists());
	}

	@Test
	void contaDeDemonstracaoNasceComDashboardPreenchido() throws Exception {
		MockHttpSession sessao = (MockHttpSession) mvc.perform(post("/api/auth/demo").with(csrf()))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.demo").value(true))
			.andReturn()
			.getRequest()
			.getSession();

		mvc.perform(get("/api/dashboard").session(sessao))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.evolucao", hasSize(12)))
			.andExpect(jsonPath("$.evolucao[0].receitas", greaterThan(0.0)))
			.andExpect(jsonPath("$.orcamentos", hasSize(3)));
		mvc.perform(get("/api/orcamentos").session(sessao)).andExpect(jsonPath("$", hasSize(3)));
	}

	// Um INSERT por lançamento levou 52 s em produção, com a API e o banco em regiões diferentes.
	@Test
	void contaDeDemonstracaoGravaOsLancamentosEmLote() throws Exception {
		Statistics estatisticas = fabrica.unwrap(SessionFactory.class).getStatistics();
		estatisticas.setStatisticsEnabled(true);
		estatisticas.clear();
		try {
			mvc.perform(post("/api/auth/demo").with(csrf())).andExpect(status().isCreated());

			assertThat(estatisticas.getPrepareStatementCount()).isLessThan(30);
		}
		finally {
			estatisticas.setStatisticsEnabled(false);
		}
	}

	@Test
	void apagarContaLevaOsDadosJuntoEEncerraASessao() throws Exception {
		MockHttpSession sessao = (MockHttpSession) mvc.perform(post("/api/auth/demo").with(csrf()))
			.andExpect(status().isCreated())
			.andReturn()
			.getRequest()
			.getSession();
		long antes = transacoes.count();

		mvc.perform(delete("/api/auth/conta").session(sessao)).andExpect(status().isForbidden());
		mvc.perform(delete("/api/auth/conta").session(sessao).with(csrf())).andExpect(status().isNoContent());

		// A conta demo tinha lançamentos com categoria: o banco apaga tudo em cascata.
		assertThat(transacoes.count()).isLessThan(antes);
		assertThat(sessao.isInvalid()).isTrue();
	}

	@Test
	void orcamentoNaoAceitaCategoriaDeOutroUsuario() throws Exception {
		Usuario ana = novoUsuario();
		Usuario bruno = novoUsuario();
		Categoria mercadoDaAna = categorias.save(new Categoria(ana.getId(), "Mercado", TipoCategoria.DESPESA));

		mvc.perform(put("/api/orcamentos").with(logado(bruno))
			.with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"categoriaId\":%d,\"mes\":\"2026-12\",\"limite\":100.00}".formatted(mercadoDaAna.getId())))
			.andExpect(status().isUnprocessableEntity());
	}

	// Sem o limite de ano, "-9999-01" fazia a série de meses do painel não terminar e prendia todas as conexões.
	@Test
	void mesOuDataForaDoIntervaloEhErroDoCliente() throws Exception {
		Usuario ana = novoUsuario();
		Categoria mercado = categorias.save(new Categoria(ana.getId(), "Mercado", TipoCategoria.DESPESA));

		for (String mes : List.of("-9999-01", "+999999999-12", "1899-12", "2101-01")) {
			for (String rota : List.of("/api/dashboard", "/api/transacoes", "/api/orcamentos")) {
				mvc.perform(get(rota).param("mes", mes).with(logado(ana))).andExpect(status().isBadRequest());
			}
			mvc.perform(put("/api/orcamentos").with(logado(ana))
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"categoriaId\":%d,\"mes\":\"%s\",\"limite\":100.00}".formatted(mercado.getId(), mes)))
				.andExpect(status().isBadRequest());
		}
		mvc.perform(post("/api/transacoes").with(logado(ana))
			.with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"categoriaId\":%d,\"data\":\"-9999-01-01\",\"valor\":1.00,\"descricao\":\"x\"}"
				.formatted(mercado.getId())))
			.andExpect(status().isBadRequest());
		// As bordas do intervalo continuam valendo.
		mvc.perform(get("/api/dashboard").param("mes", "1900-01").with(logado(ana))).andExpect(status().isOk());
		mvc.perform(get("/api/dashboard").param("mes", "2100-12").with(logado(ana))).andExpect(status().isOk());
	}

	@Test
	void paginaAbsurdaDevolveListaVaziaEmVezDeErro() throws Exception {
		mvc.perform(get("/api/transacoes?pagina=2147483647&tamanho=100").with(logado(novoUsuario())))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.itens", hasSize(0)));
	}

	@Test
	void todaConsultaTemTempoLimiteNoBanco() {
		assertThat(jdbc.sql("SHOW statement_timeout").query(String.class).single()).isEqualTo("5s");
	}

	private Usuario novoUsuario() {
		return usuarios.save(new Usuario("Teste", UUID.randomUUID() + "@teste.invalid", "x", false));
	}

	private static RequestPostProcessor logado(Usuario u) {
		return user(new UsuarioLogado(u.getId(), u.getNome(), u.getEmail(), null, u.isDemo()));
	}
}
