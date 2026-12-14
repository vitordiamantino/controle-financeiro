package com.vitordiamantino.financeiro.transacao;

import java.time.LocalDate;
import java.util.Optional;

import com.vitordiamantino.financeiro.categoria.TipoCategoria;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {

	Optional<Transacao> findByIdAndUsuarioId(Long id, Long usuarioId);

	boolean existsByCategoriaId(Long categoriaId);

	// join fetch traz a categoria na mesma consulta (sem N+1). Os filtros opcionais chegam nulos quando não usados.
	@Query(value = """
			select t from Transacao t join fetch t.categoria c
			where t.usuarioId = :usuarioId and t.data >= :inicio and t.data < :fim
			  and (:categoriaId is null or c.id = :categoriaId)
			  and (:tipo is null or c.tipo = :tipo)
			""", countQuery = """
			select count(t) from Transacao t join t.categoria c
			where t.usuarioId = :usuarioId and t.data >= :inicio and t.data < :fim
			  and (:categoriaId is null or c.id = :categoriaId)
			  and (:tipo is null or c.tipo = :tipo)
			""")
	Page<Transacao> filtrar(Long usuarioId, LocalDate inicio, LocalDate fim, Long categoriaId, TipoCategoria tipo,
			Pageable pagina);
}
