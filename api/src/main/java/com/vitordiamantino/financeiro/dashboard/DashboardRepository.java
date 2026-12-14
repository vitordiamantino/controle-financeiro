package com.vitordiamantino.financeiro.dashboard;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import com.vitordiamantino.financeiro.dashboard.Dashboard.GastoCategoria;
import com.vitordiamantino.financeiro.dashboard.Dashboard.MesEvolucao;
import com.vitordiamantino.financeiro.dashboard.Dashboard.OrcamentoRealizado;
import com.vitordiamantino.financeiro.dashboard.Dashboard.Totais;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * As agregações do dashboard, em SQL. Somar no banco evita trazer milhares de linhas para a memória e deixa o índice
 * (usuario_id, data) fazer o trabalho. Todas as consultas filtram pelo usuário e por um intervalo [início, fim).
 */
@Repository
public class DashboardRepository {

	private final JdbcClient jdbc;

	DashboardRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	/** Receitas e despesas do mês e o saldo do mês anterior, lendo a tabela uma vez só. */
	Totais totais(Long usuarioId, YearMonth mes) {
		return jdbc.sql("""
				SELECT COALESCE(SUM(t.valor) FILTER (WHERE c.tipo = 'RECEITA' AND t.data >= :inicio), 0) AS receitas,
				       COALESCE(SUM(t.valor) FILTER (WHERE c.tipo = 'DESPESA' AND t.data >= :inicio), 0) AS despesas,
				       COALESCE(SUM(CASE c.tipo WHEN 'RECEITA' THEN t.valor ELSE -t.valor END)
				                FILTER (WHERE t.data < :inicio), 0) AS saldo_anterior
				FROM transacao t
				JOIN categoria c ON c.id = t.categoria_id
				WHERE t.usuario_id = :usuarioId
				  AND t.data >= :inicioAnterior
				  AND t.data < :fim
				""")
			.param("usuarioId", usuarioId)
			.param("inicioAnterior", mes.minusMonths(1).atDay(1))
			.param("inicio", mes.atDay(1))
			.param("fim", mes.plusMonths(1).atDay(1))
			.query(Totais.class)
			.single();
	}

	/** Despesas do mês por categoria. A função de janela sobre a soma dá a fatia de cada uma no total. */
	List<GastoCategoria> gastosPorCategoria(Long usuarioId, YearMonth mes) {
		return jdbc.sql("""
				SELECT c.id AS categoria_id,
				       c.nome,
				       SUM(t.valor) AS total,
				       ROUND(SUM(t.valor) * 100 / SUM(SUM(t.valor)) OVER (), 1) AS percentual
				FROM transacao t
				JOIN categoria c ON c.id = t.categoria_id
				WHERE t.usuario_id = :usuarioId
				  AND c.tipo = 'DESPESA'
				  AND t.data >= :inicio
				  AND t.data < :fim
				GROUP BY c.id, c.nome
				ORDER BY total DESC, c.nome
				""")
			.param("usuarioId", usuarioId)
			.param("inicio", mes.atDay(1))
			.param("fim", mes.plusMonths(1).atDay(1))
			.query(GastoCategoria.class)
			.list();
	}

	/**
	 * Os 12 meses que terminam no mês pedido. generate_series garante uma linha por mês mesmo sem lançamento, e a
	 * janela ordenada por mês acumula o saldo ao longo do período.
	 */
	List<MesEvolucao> evolucao(Long usuarioId, YearMonth mes) {
		return jdbc.sql("""
				WITH meses AS (
				    SELECT CAST(generate_series(CAST(:primeiro AS date), CAST(:inicio AS date), INTERVAL '1 month') AS date) AS mes
				),
				movimento AS (
				    SELECT CAST(date_trunc('month', t.data) AS date) AS mes,
				           COALESCE(SUM(t.valor) FILTER (WHERE c.tipo = 'RECEITA'), 0) AS receitas,
				           COALESCE(SUM(t.valor) FILTER (WHERE c.tipo = 'DESPESA'), 0) AS despesas
				    FROM transacao t
				    JOIN categoria c ON c.id = t.categoria_id
				    WHERE t.usuario_id = :usuarioId
				      AND t.data >= :primeiro
				      AND t.data < :fim
				    GROUP BY 1
				)
				SELECT m.mes,
				       COALESCE(v.receitas, 0) AS receitas,
				       COALESCE(v.despesas, 0) AS despesas,
				       COALESCE(v.receitas, 0) - COALESCE(v.despesas, 0) AS saldo,
				       SUM(COALESCE(v.receitas, 0) - COALESCE(v.despesas, 0)) OVER (ORDER BY m.mes) AS acumulado
				FROM meses m
				LEFT JOIN movimento v ON v.mes = m.mes
				ORDER BY m.mes
				""")
			.param("usuarioId", usuarioId)
			.param("primeiro", mes.minusMonths(11).atDay(1))
			.param("inicio", mes.atDay(1))
			.param("fim", mes.plusMonths(1).atDay(1))
			.query(MesEvolucao.class)
			.list();
	}

	/** Limite de cada orçamento do mês contra o que já foi gasto na categoria. LEFT JOIN: orçamento sem gasto aparece com zero. */
	public List<OrcamentoRealizado> orcamentos(Long usuarioId, YearMonth mes) {
		LocalDate inicio = mes.atDay(1);
		return jdbc.sql("""
				SELECT o.id,
				       c.id AS categoria_id,
				       c.nome,
				       o.limite,
				       COALESCE(SUM(t.valor), 0) AS gasto,
				       ROUND(COALESCE(SUM(t.valor), 0) * 100 / o.limite, 1) AS percentual,
				       COALESCE(SUM(t.valor), 0) > o.limite AS estourado
				FROM orcamento o
				JOIN categoria c ON c.id = o.categoria_id
				LEFT JOIN transacao t ON t.categoria_id = c.id
				                     AND t.usuario_id = o.usuario_id
				                     AND t.data >= :inicio
				                     AND t.data < :fim
				WHERE o.usuario_id = :usuarioId
				  AND o.mes = :inicio
				GROUP BY o.id, c.id, c.nome, o.limite
				ORDER BY percentual DESC, c.nome
				""")
			.param("usuarioId", usuarioId)
			.param("inicio", inicio)
			.param("fim", mes.plusMonths(1).atDay(1))
			.query(OrcamentoRealizado.class)
			.list();
	}
}
