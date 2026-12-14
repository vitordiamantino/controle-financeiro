package com.vitordiamantino.financeiro.categoria;

import java.util.List;

import com.vitordiamantino.financeiro.auth.UsuarioLogado;
import com.vitordiamantino.financeiro.transacao.TransacaoRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/categorias")
class CategoriaController {

	record Nova(@NotBlank(message = "Informe o nome") @Size(max = 60, message = "Nome com até 60 caracteres") String nome,
			@NotNull(message = "Informe o tipo") TipoCategoria tipo) {
	}

	// O tipo não muda depois de criado: trocar receita por despesa inverteria o sinal de todo o histórico.
	record Edicao(@NotBlank(message = "Informe o nome") @Size(max = 60, message = "Nome com até 60 caracteres") String nome) {
	}

	record Resposta(Long id, String nome, TipoCategoria tipo) {

		static Resposta de(Categoria c) {
			return new Resposta(c.getId(), c.getNome(), c.getTipo());
		}
	}

	private final CategoriaRepository categorias;
	private final TransacaoRepository transacoes;

	CategoriaController(CategoriaRepository categorias, TransacaoRepository transacoes) {
		this.categorias = categorias;
		this.transacoes = transacoes;
	}

	@GetMapping
	List<Resposta> listar(@AuthenticationPrincipal UsuarioLogado usuario) {
		return categorias.findByUsuarioIdOrderByTipoAscNomeAsc(usuario.id()).stream().map(Resposta::de).toList();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	Resposta criar(@Valid @RequestBody Nova dados, @AuthenticationPrincipal UsuarioLogado usuario) {
		return Resposta.de(categorias.save(new Categoria(usuario.id(), dados.nome().trim(), dados.tipo())));
	}

	@PutMapping("/{id}")
	Resposta editar(@PathVariable Long id, @Valid @RequestBody Edicao dados,
			@AuthenticationPrincipal UsuarioLogado usuario) {
		Categoria categoria = buscar(id, usuario);
		categoria.setNome(dados.nome().trim());
		return Resposta.de(categorias.save(categoria));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void apagar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario) {
		Categoria categoria = buscar(id, usuario);
		if (transacoes.existsByCategoriaId(id)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Esta categoria tem lançamentos. Mova ou apague os lançamentos antes.");
		}
		categorias.delete(categoria);
	}

	private Categoria buscar(Long id, UsuarioLogado usuario) {
		return categorias.findByIdAndUsuarioId(id, usuario.id())
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoria não encontrada"));
	}
}
