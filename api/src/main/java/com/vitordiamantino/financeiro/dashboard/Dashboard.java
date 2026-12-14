package com.vitordiamantino.financeiro.dashboard;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

public record Dashboard(Resumo resumo, List<GastoCategoria> porCategoria, List<MesEvolucao> evolucao,
		List<OrcamentoRealizado> orcamentos) {

	/** Somas que o banco devolve; os indicadores derivados são calculados em {@link Resumo#de}. */
	public record Totais(BigDecimal receitas, BigDecimal despesas, BigDecimal saldoAnterior) {
	}

	public record Resumo(BigDecimal receitas, BigDecimal despesas, BigDecimal saldo, BigDecimal saldoAnterior,
			BigDecimal variacao, BigDecimal variacaoPercentual, BigDecimal taxaPoupanca) {

		private static final BigDecimal CEM = BigDecimal.valueOf(100);

		public static Resumo de(Totais t) {
			BigDecimal saldo = t.receitas().subtract(t.despesas());
			BigDecimal variacao = saldo.subtract(t.saldoAnterior());
			return new Resumo(t.receitas(), t.despesas(), saldo, t.saldoAnterior(), variacao,
					// Divide pelo valor absoluto: sair de -100 para +50 é melhora de 150%, não piora.
					percentual(variacao, t.saldoAnterior().abs()),
					// Quanto da receita sobrou no mês. Negativa quando gastou mais do que ganhou.
					percentual(saldo, t.receitas()));
		}

		/** Nulo quando a base é zero: percentual sobre zero não existe, e a tela mostra um traço. */
		private static BigDecimal percentual(BigDecimal parte, BigDecimal base) {
			return base.signum() == 0 ? null : parte.multiply(CEM).divide(base, 1, RoundingMode.HALF_EVEN);
		}
	}

	public record GastoCategoria(Long categoriaId, String nome, BigDecimal total, BigDecimal percentual) {
	}

	public record MesEvolucao(LocalDate mes, BigDecimal receitas, BigDecimal despesas, BigDecimal saldo,
			BigDecimal acumulado) {
	}

	public record OrcamentoRealizado(Long id, Long categoriaId, String nome, BigDecimal limite, BigDecimal gasto,
			BigDecimal percentual, boolean estourado) {
	}
}
