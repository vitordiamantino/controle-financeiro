package com.vitordiamantino.financeiro.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import com.vitordiamantino.financeiro.TestcontainersConfiguration;
import com.vitordiamantino.financeiro.dashboard.Dashboard.GastoCategoria;
import com.vitordiamantino.financeiro.dashboard.Dashboard.MesEvolucao;
import com.vitordiamantino.financeiro.dashboard.Dashboard.OrcamentoRealizado;
import com.vitordiamantino.financeiro.dashboard.Dashboard.Totais;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThat;

/** As consultas do dashboard contra um PostgreSQL de verdade (Testcontainers), com as bordas que costumam errar. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DashboardRepositoryTest {

	private static final YearMonth JANEIRO = YearMonth.of(2026, 1);

	@Autowired
	DashboardRepository consultas;

	@Autowired
	JdbcClient jdbc;

	long usuario;
	long salario;
	long mercado;
	long lazer;

	@BeforeEach
	void cenario() {
		usuario = novoUsuario();
		salario = categoria(usuario, "Salário", "RECEITA");
		mercado = categoria(usuario, "Mercado", "DESPESA");
		lazer = categoria(usuario, "Lazer", "DESPESA");
	}

	@Test
	void mesSemLancamentoDevolveZerosEDozeMeses() {
		Totais totais = consultas.totais(usuario, JANEIRO);
		assertThat(totais.receitas()).isEqualByComparingTo("0");
		assertThat(totais.despesas()).isEqualByComparingTo("0");
		assertThat(totais.saldoAnterior()).isEqualByComparingTo("0");
		assertThat(consultas.gastosPorCategoria(usuario, JANEIRO)).isEmpty();

		List<MesEvolucao> evolucao = consultas.evolucao(usuario, JANEIRO);
		assertThat(evolucao).hasSize(12);
		assertThat(evolucao).allSatisfy(m -> assertThat(m.saldo()).isEqualByComparingTo("0"));
	}

	@Test
	void somaCentavosSemErroDeArredondamento() {
		lanca(usuario, mercado, "2026-01-10", "0.10");
		lanca(usuario, mercado, "2026-01-11", "0.20");

		// Em double, 0.1 + 0.2 daria 0.30000000000000004.
		assertThat(consultas.totais(usuario, JANEIRO).despesas()).isEqualTo(new BigDecimal("0.30"));
	}

	@Test
	void viradaDeAnoUsaDezembroComoMesAnterior() {
		lanca(usuario, salario, "2025-11-30", "9999.00"); // fora: dois meses antes
		lanca(usuario, salario, "2025-12-05", "3000.00");
		lanca(usuario, mercado, "2025-12-31", "1000.00");
		lanca(usuario, salario, "2026-01-01", "3000.00");
		lanca(usuario, mercado, "2026-01-31", "2500.00");
		lanca(usuario, mercado, "2026-02-01", "7777.00"); // fora: primeiro dia do mês seguinte

		Totais totais = consultas.totais(usuario, JANEIRO);

		assertThat(totais.receitas()).isEqualByComparingTo("3000.00");
		assertThat(totais.despesas()).isEqualByComparingTo("2500.00");
		assertThat(totais.saldoAnterior()).isEqualByComparingTo("2000.00");
	}

	@Test
	void evolucaoAtravessaOAnoEAcumulaOSaldo() {
		lanca(usuario, salario, "2025-01-31", "5000.00"); // fora: 13 meses atrás
		lanca(usuario, salario, "2025-02-01", "1000.00");
		lanca(usuario, mercado, "2025-12-15", "400.00");
		lanca(usuario, salario, "2026-01-20", "250.50");

		List<MesEvolucao> evolucao = consultas.evolucao(usuario, JANEIRO);

		assertThat(evolucao).extracting(MesEvolucao::mes)
			.startsWith(LocalDate.of(2025, 2, 1))
			.endsWith(LocalDate.of(2026, 1, 1))
			.hasSize(12);
		assertThat(evolucao.get(0).acumulado()).isEqualByComparingTo("1000.00");
		// Março a novembro não têm lançamento: o acumulado se mantém.
		assertThat(evolucao.get(5).saldo()).isEqualByComparingTo("0");
		assertThat(evolucao.get(5).acumulado()).isEqualByComparingTo("1000.00");
		assertThat(evolucao.get(10).saldo()).isEqualByComparingTo("-400.00");
		assertThat(evolucao.get(10).acumulado()).isEqualByComparingTo("600.00");
		assertThat(evolucao.get(11).acumulado()).isEqualByComparingTo("850.50");
	}

	@Test
	void gastosPorCategoriaTrazemAFatiaDeCadaUmaEIgnoramReceita() {
		long transporte = categoria(usuario, "Transporte", "DESPESA");
		lanca(usuario, salario, "2026-01-05", "4000.00");
		lanca(usuario, mercado, "2026-01-06", "300.00");
		lanca(usuario, mercado, "2026-01-07", "200.00");
		lanca(usuario, lazer, "2026-01-08", "300.00");
		lanca(usuario, transporte, "2026-01-09", "200.00");

		List<GastoCategoria> gastos = consultas.gastosPorCategoria(usuario, JANEIRO);

		assertThat(gastos).extracting(GastoCategoria::nome).containsExactly("Mercado", "Lazer", "Transporte");
		assertThat(gastos).extracting(g -> g.percentual().toPlainString()).containsExactly("50.0", "30.0", "20.0");
		assertThat(gastos.get(0).total()).isEqualByComparingTo("500.00");
	}

	@Test
	void orcamentoMostraGastoPercentualEEstouro() {
		orcamento(usuario, lazer, "2026-01-01", "100.00");
		orcamento(usuario, mercado, "2026-01-01", "200.00");
		orcamento(usuario, mercado, "2026-02-01", "999.00"); // fora: orçamento de outro mês
		lanca(usuario, lazer, "2026-01-10", "120.50");
		lanca(usuario, lazer, "2025-12-10", "500.00"); // fora: gasto de outro mês

		List<OrcamentoRealizado> orcamentos = consultas.orcamentos(usuario, JANEIRO);

		assertThat(orcamentos).hasSize(2);
		OrcamentoRealizado estourado = orcamentos.get(0);
		assertThat(estourado.nome()).isEqualTo("Lazer");
		assertThat(estourado.gasto()).isEqualByComparingTo("120.50");
		assertThat(estourado.percentual()).isEqualByComparingTo("120.5");
		assertThat(estourado.estourado()).isTrue();
		OrcamentoRealizado semGasto = orcamentos.get(1);
		assertThat(semGasto.gasto()).isEqualByComparingTo("0");
		assertThat(semGasto.estourado()).isFalse();
	}

	@Test
	void gastoIgualAoLimiteNaoEstoura() {
		orcamento(usuario, lazer, "2026-01-01", "100.00");
		lanca(usuario, lazer, "2026-01-10", "100.00");

		assertThat(consultas.orcamentos(usuario, JANEIRO).get(0).estourado()).isFalse();
	}

	@Test
	void umUsuarioNaoEntraNaContaDoOutro() {
		long outro = novoUsuario();
		long mercadoDoOutro = categoria(outro, "Mercado", "DESPESA");
		lanca(outro, mercadoDoOutro, "2026-01-10", "900.00");
		lanca(usuario, mercado, "2026-01-10", "50.00");

		assertThat(consultas.totais(usuario, JANEIRO).despesas()).isEqualByComparingTo("50.00");
		assertThat(consultas.gastosPorCategoria(usuario, JANEIRO)).hasSize(1);
		assertThat(consultas.evolucao(usuario, JANEIRO).get(11).despesas()).isEqualByComparingTo("50.00");
	}

	private long novoUsuario() {
		return jdbc.sql("INSERT INTO usuario (nome, email, senha_hash) VALUES ('Teste', :email, 'x') RETURNING id")
			.param("email", UUID.randomUUID() + "@teste.invalid")
			.query(Long.class)
			.single();
	}

	private long categoria(long usuarioId, String nome, String tipo) {
		return jdbc.sql("INSERT INTO categoria (usuario_id, nome, tipo) VALUES (:u, :nome, :tipo) RETURNING id")
			.param("u", usuarioId)
			.param("nome", nome)
			.param("tipo", tipo)
			.query(Long.class)
			.single();
	}

	private void lanca(long usuarioId, long categoriaId, String data, String valor) {
		jdbc.sql("INSERT INTO transacao (usuario_id, categoria_id, data, valor, descricao) VALUES (:u, :c, :data, :valor, 'teste')")
			.param("u", usuarioId)
			.param("c", categoriaId)
			.param("data", LocalDate.parse(data))
			.param("valor", new BigDecimal(valor))
			.update();
	}

	private void orcamento(long usuarioId, long categoriaId, String mes, String limite) {
		jdbc.sql("INSERT INTO orcamento (usuario_id, categoria_id, mes, limite) VALUES (:u, :c, :mes, :limite)")
			.param("u", usuarioId)
			.param("c", categoriaId)
			.param("mes", LocalDate.parse(mes))
			.param("limite", new BigDecimal(limite))
			.update();
	}
}
