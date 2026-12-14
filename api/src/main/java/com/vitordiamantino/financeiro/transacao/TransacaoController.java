package com.vitordiamantino.financeiro.transacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import com.vitordiamantino.financeiro.auth.UsuarioLogado;
import com.vitordiamantino.financeiro.config.Periodo;
import com.vitordiamantino.financeiro.categoria.Categoria;
import com.vitordiamantino.financeiro.categoria.CategoriaRepository;
import com.vitordiamantino.financeiro.categoria.TipoCategoria;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/transacoes")
class TransacaoController {

	private static final int TAMANHO_MAXIMO = 100;
	// Acima disso o deslocamento da consulta estoura o inteiro; ninguém navega até lá.
	private static final int PAGINA_MAXIMA = 10_000;

	record Dados(@NotNull(message = "Escolha a categoria") Long categoriaId,
			@NotNull(message = "Informe a data") LocalDate data,
			@NotNull(message = "Informe o valor") @Positive(message = "O valor deve ser maior que zero")
			@Digits(integer = 12, fraction = 2, message = "Valor com até 2 casas decimais") BigDecimal valor,
			@NotBlank(message = "Informe a descrição") @Size(max = 140, message = "Descrição com até 140 caracteres") String descricao) {
	}

	record CategoriaResumo(Long id, String nome, TipoCategoria tipo) {
	}

	record Resposta(Long id, LocalDate data, BigDecimal valor, String descricao, CategoriaResumo categoria) {

		static Resposta de(Transacao t) {
			Categoria c = t.getCategoria();
			return new Resposta(t.getId(), t.getData(), t.getValor(), t.getDescricao(),
					new CategoriaResumo(c.getId(), c.getNome(), c.getTipo()));
		}
	}

	record Pagina(List<Resposta> itens, int pagina, int tamanho, long total, int totalPaginas) {
	}

	private final TransacaoRepository transacoes;
	private final CategoriaRepository categorias;

	TransacaoController(TransacaoRepository transacoes, CategoriaRepository categorias) {
		this.transacoes = transacoes;
		this.categorias = categorias;
	}

	@GetMapping
	Pagina listar(@RequestParam(required = false) YearMonth mes, @RequestParam(required = false) Long categoriaId,
			@RequestParam(required = false) TipoCategoria tipo, @RequestParam(defaultValue = "0") int pagina,
			@RequestParam(defaultValue = "20") int tamanho, @RequestParam(defaultValue = "data") String ordenar,
			@RequestParam(defaultValue = "desc") String direcao, @AuthenticationPrincipal UsuarioLogado usuario) {
		YearMonth periodo = Periodo.mes(mes);
		// Só duas colunas podem ordenar: o nome da coluna nunca vem direto da URL para a consulta.
		String coluna = "valor".equals(ordenar) ? "valor" : "data";
		Sort.Direction sentido = "asc".equalsIgnoreCase(direcao) ? Sort.Direction.ASC : Sort.Direction.DESC;
		// O id como desempate mantém a ordem estável entre uma página e outra.
		PageRequest pedido = PageRequest.of(Math.clamp(pagina, 0, PAGINA_MAXIMA), Math.clamp(tamanho, 1, TAMANHO_MAXIMO),
				Sort.by(sentido, coluna).and(Sort.by(Sort.Direction.DESC, "id")));
		Page<Transacao> resultado = transacoes.filtrar(usuario.id(), periodo.atDay(1), periodo.plusMonths(1).atDay(1),
				categoriaId, tipo, pedido);
		return new Pagina(resultado.map(Resposta::de).getContent(), resultado.getNumber(), resultado.getSize(),
				resultado.getTotalElements(), resultado.getTotalPages());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	Resposta criar(@Valid @RequestBody Dados dados, @AuthenticationPrincipal UsuarioLogado usuario) {
		Categoria categoria = categoriaDoUsuario(dados.categoriaId(), usuario);
		return Resposta.de(transacoes
			.save(new Transacao(usuario.id(), categoria, Periodo.data(dados.data()), dados.valor(), dados.descricao().trim())));
	}

	@PutMapping("/{id}")
	Resposta editar(@PathVariable Long id, @Valid @RequestBody Dados dados,
			@AuthenticationPrincipal UsuarioLogado usuario) {
		Transacao transacao = buscar(id, usuario);
		transacao.alterar(categoriaDoUsuario(dados.categoriaId(), usuario), Periodo.data(dados.data()), dados.valor(),
				dados.descricao().trim());
		return Resposta.de(transacoes.save(transacao));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void apagar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario) {
		transacoes.delete(buscar(id, usuario));
	}

	private Transacao buscar(Long id, UsuarioLogado usuario) {
		return transacoes.findByIdAndUsuarioId(id, usuario.id())
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lançamento não encontrado"));
	}

	// A categoria também é conferida contra o dono: ninguém lança na categoria de outra pessoa.
	private Categoria categoriaDoUsuario(Long categoriaId, UsuarioLogado usuario) {
		return categorias.findByIdAndUsuarioId(categoriaId, usuario.id())
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Categoria inválida"));
	}
}
