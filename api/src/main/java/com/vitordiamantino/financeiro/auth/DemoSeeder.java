package com.vitordiamantino.financeiro.auth;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import com.vitordiamantino.financeiro.categoria.Categoria;
import com.vitordiamantino.financeiro.categoria.CategoriaRepository;
import com.vitordiamantino.financeiro.categoria.TipoCategoria;
import com.vitordiamantino.financeiro.orcamento.Orcamento;
import com.vitordiamantino.financeiro.orcamento.OrcamentoRepository;
import com.vitordiamantino.financeiro.transacao.Transacao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cria a conta de demonstração: um usuário descartável com 12 meses de lançamentos fictícios, para quem visita ver o
 * dashboard cheio sem precisar se cadastrar. As contas somem depois de 24 horas.
 */
@Component
public class DemoSeeder {

	private final UsuarioRepository usuarios;
	private final CategoriaRepository categorias;
	private final JdbcTemplate jdbc;
	private final OrcamentoRepository orcamentos;
	private final PasswordEncoder encoder;

	DemoSeeder(UsuarioRepository usuarios, CategoriaRepository categorias, JdbcTemplate jdbc,
			OrcamentoRepository orcamentos, PasswordEncoder encoder) {
		this.usuarios = usuarios;
		this.categorias = categorias;
		this.jdbc = jdbc;
		this.orcamentos = orcamentos;
		this.encoder = encoder;
	}

	@Transactional
	public Usuario criar() {
		// Ninguém conhece esta senha: a conta de demonstração só é aberta pelo botão.
		Usuario usuario = usuarios.save(new Usuario("Visitante", "demo-" + UUID.randomUUID() + "@demo.invalid",
				encoder.encode(UUID.randomUUID().toString()), true));
		Long uid = usuario.getId();

		Categoria salario = categoria(uid, "Salário", TipoCategoria.RECEITA);
		Categoria freelance = categoria(uid, "Freelance", TipoCategoria.RECEITA);
		Categoria moradia = categoria(uid, "Moradia", TipoCategoria.DESPESA);
		Categoria mercado = categoria(uid, "Mercado", TipoCategoria.DESPESA);
		Categoria transporte = categoria(uid, "Transporte", TipoCategoria.DESPESA);
		Categoria lazer = categoria(uid, "Lazer", TipoCategoria.DESPESA);
		Categoria saude = categoria(uid, "Saúde", TipoCategoria.DESPESA);
		Categoria assinaturas = categoria(uid, "Assinaturas", TipoCategoria.DESPESA);
		Categoria educacao = categoria(uid, "Educação", TipoCategoria.DESPESA);

		LocalDate hoje = LocalDate.now();
		YearMonth mesAtual = YearMonth.from(hoje);
		Random sorteio = new Random(42);
		List<Transacao> lista = new ArrayList<>();
		BigDecimal lazerNoMesAtual = BigDecimal.ZERO;

		for (int atras = 11; atras >= 0; atras--) {
			YearMonth mes = mesAtual.minusMonths(atras);
			// No mês corrente só existem lançamentos até hoje.
			int ultimoDia = atras == 0 ? hoje.getDayOfMonth() : mes.lengthOfMonth();

			fixo(lista, uid, salario, mes, 5, ultimoDia, "4800.00", "Salário");
			fixo(lista, uid, moradia, mes, 10, ultimoDia, "1450.00", "Aluguel");
			fixo(lista, uid, educacao, mes, 8, ultimoDia, "289.00", "Mensalidade do curso");
			fixo(lista, uid, assinaturas, mes, 15, ultimoDia, "39.90", "Streaming de vídeo");
			fixo(lista, uid, assinaturas, mes, 15, ultimoDia, "21.90", "Streaming de música");
			if (sorteio.nextInt(3) == 0) {
				variavel(lista, uid, freelance, mes, ultimoDia, sorteio, 1, 600, 1800, "Projeto freelance");
			}
			variavel(lista, uid, mercado, mes, ultimoDia, sorteio, 4 + sorteio.nextInt(3), 120, 380, "Compra no mercado");
			variavel(lista, uid, transporte, mes, ultimoDia, sorteio, 6 + sorteio.nextInt(5), 12, 45, "Corrida de aplicativo");
			int antes = lista.size();
			variavel(lista, uid, lazer, mes, ultimoDia, sorteio, 2 + sorteio.nextInt(3), 40, 220, "Cinema e restaurante");
			if (atras == 0) {
				lazerNoMesAtual = lista.subList(antes, lista.size())
					.stream()
					.map(Transacao::getValor)
					.reduce(BigDecimal.ZERO, BigDecimal::add);
			}
			variavel(lista, uid, saude, mes, ultimoDia, sorteio, sorteio.nextInt(2), 90, 260, "Farmácia");
		}
		// Um lote só, na mesma transação: com chave IDENTITY o Hibernate manda um INSERT por lançamento, e cada ida ao
		// banco pesa quando a API e o banco ficam em regiões diferentes.
		jdbc.batchUpdate("INSERT INTO transacao (usuario_id, categoria_id, data, valor, descricao) VALUES (?, ?, ?, ?, ?)",
				lista, lista.size(), (ps, t) -> {
					ps.setLong(1, uid);
					ps.setLong(2, t.getCategoria().getId());
					ps.setObject(3, t.getData());
					ps.setBigDecimal(4, t.getValor());
					ps.setString(5, t.getDescricao());
				});

		LocalDate inicio = mesAtual.atDay(1);
		// O limite de lazer fica abaixo do gasto de propósito, para a demonstração mostrar um orçamento estourado.
		BigDecimal limiteLazer = lazerNoMesAtual.multiply(new BigDecimal("0.8"))
			.setScale(0, RoundingMode.DOWN)
			.max(new BigDecimal("50"));
		orcamentos.saveAll(List.of(new Orcamento(uid, mercado, inicio, new BigDecimal("1400.00")),
				new Orcamento(uid, transporte, inicio, new BigDecimal("350.00")),
				new Orcamento(uid, lazer, inicio, limiteLazer)));
		return usuario;
	}

	// De hora em hora, e não em horário fixo: na hospedagem gratuita a API dorme e um cron diário poderia nunca rodar.
	@Scheduled(initialDelay = 60_000, fixedDelay = 3_600_000)
	@Transactional
	void apagarDemosAntigos() {
		usuarios.apagarDemosAntigos();
	}

	private Categoria categoria(Long uid, String nome, TipoCategoria tipo) {
		return categorias.save(new Categoria(uid, nome, tipo));
	}

	private static void fixo(List<Transacao> lista, Long uid, Categoria categoria, YearMonth mes, int dia,
			int ultimoDia, String valor, String descricao) {
		if (dia <= ultimoDia) {
			lista.add(new Transacao(uid, categoria, mes.atDay(dia), new BigDecimal(valor), descricao));
		}
	}

	private static void variavel(List<Transacao> lista, Long uid, Categoria categoria, YearMonth mes, int ultimoDia,
			Random sorteio, int quantidade, int minimo, int maximo, String descricao) {
		// No mês corrente a quantidade acompanha os dias já passados: meio mês, metade das compras.
		int proporcional = (int) Math.ceil(quantidade * (double) ultimoDia / mes.lengthOfMonth());
		for (int i = 0; i < proporcional; i++) {
			long centavos = (minimo * 100L) + sorteio.nextInt((maximo - minimo) * 100);
			lista.add(new Transacao(uid, categoria, mes.atDay(1 + sorteio.nextInt(ultimoDia)),
					BigDecimal.valueOf(centavos, 2), descricao));
		}
	}
}
