package com.vitordiamantino.financeiro.orcamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import com.vitordiamantino.financeiro.auth.UsuarioLogado;
import com.vitordiamantino.financeiro.config.Periodo;
import com.vitordiamantino.financeiro.categoria.Categoria;
import com.vitordiamantino.financeiro.categoria.CategoriaRepository;
import com.vitordiamantino.financeiro.categoria.TipoCategoria;
import com.vitordiamantino.financeiro.dashboard.Dashboard.OrcamentoRealizado;
import com.vitordiamantino.financeiro.dashboard.DashboardRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/orcamentos")
class OrcamentoController {

	record Dados(@NotNull(message = "Escolha a categoria") Long categoriaId,
			@NotNull(message = "Informe o mês") YearMonth mes,
			@NotNull(message = "Informe o limite") @Positive(message = "O limite deve ser maior que zero")
			@Digits(integer = 12, fraction = 2, message = "Limite com até 2 casas decimais") BigDecimal limite) {
	}

	private final OrcamentoRepository orcamentos;
	private final CategoriaRepository categorias;
	private final DashboardRepository dashboard;

	OrcamentoController(OrcamentoRepository orcamentos, CategoriaRepository categorias, DashboardRepository dashboard) {
		this.orcamentos = orcamentos;
		this.categorias = categorias;
		this.dashboard = dashboard;
	}

	/** Cada orçamento do mês já com o gasto realizado, pela mesma consulta que alimenta o dashboard. */
	@GetMapping
	List<OrcamentoRealizado> listar(@RequestParam(required = false) YearMonth mes,
			@AuthenticationPrincipal UsuarioLogado usuario) {
		return dashboard.orcamentos(usuario.id(), Periodo.mes(mes));
	}

	/** Define o limite da categoria no mês: cria se não existe, atualiza se existe (um por categoria e mês). */
	@PutMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void definir(@Valid @RequestBody Dados dados, @AuthenticationPrincipal UsuarioLogado usuario) {
		Categoria categoria = categorias.findByIdAndUsuarioId(dados.categoriaId(), usuario.id())
			.filter(c -> c.getTipo() == TipoCategoria.DESPESA)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
					"Escolha uma categoria de despesa"));
		LocalDate inicio = Periodo.mes(dados.mes()).atDay(1);
		Orcamento orcamento = orcamentos.findByUsuarioIdAndCategoriaIdAndMes(usuario.id(), categoria.getId(), inicio)
			.orElseGet(() -> new Orcamento(usuario.id(), categoria, inicio, dados.limite()));
		orcamento.setLimite(dados.limite());
		orcamentos.save(orcamento);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void apagar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario) {
		orcamentos.delete(orcamentos.findByIdAndUsuarioId(id, usuario.id())
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Orçamento não encontrado")));
	}
}
