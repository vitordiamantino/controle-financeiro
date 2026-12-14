package com.vitordiamantino.financeiro.dashboard;

import java.math.BigDecimal;

import com.vitordiamantino.financeiro.dashboard.Dashboard.Resumo;
import com.vitordiamantino.financeiro.dashboard.Dashboard.Totais;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResumoTest {

	@Test
	void calculaSaldoVariacaoETaxaDePoupanca() {
		Resumo r = Resumo.de(totais("5000.00", "3500.00", "1000.00"));

		assertThat(r.saldo()).isEqualByComparingTo("1500.00");
		assertThat(r.variacao()).isEqualByComparingTo("500.00");
		assertThat(r.variacaoPercentual()).isEqualByComparingTo("50.0");
		assertThat(r.taxaPoupanca()).isEqualByComparingTo("30.0");
	}

	@Test
	void sairDoNegativoParaOPositivoContaComoMelhora() {
		Resumo r = Resumo.de(totais("1000.00", "950.00", "-100.00"));

		assertThat(r.variacao()).isEqualByComparingTo("150.00");
		assertThat(r.variacaoPercentual()).isEqualByComparingTo("150.0");
	}

	@Test
	void gastarMaisDoQueGanhouDaTaxaDePoupancaNegativa() {
		assertThat(Resumo.de(totais("1000.00", "1250.00", "0.00")).taxaPoupanca()).isEqualByComparingTo("-25.0");
	}

	@Test
	void percentualSobreZeroNaoExiste() {
		Resumo r = Resumo.de(totais("0.00", "200.00", "0.00"));

		assertThat(r.saldo()).isEqualByComparingTo("-200.00");
		assertThat(r.variacaoPercentual()).isNull();
		assertThat(r.taxaPoupanca()).isNull();
	}

	private static Totais totais(String receitas, String despesas, String saldoAnterior) {
		return new Totais(new BigDecimal(receitas), new BigDecimal(despesas), new BigDecimal(saldoAnterior));
	}
}
