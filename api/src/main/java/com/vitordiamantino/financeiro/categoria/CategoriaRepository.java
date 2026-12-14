package com.vitordiamantino.financeiro.categoria;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

	List<Categoria> findByUsuarioIdOrderByTipoAscNomeAsc(Long usuarioId);

	// Buscar sempre por id E dono: a categoria de outro usuário se comporta como inexistente (404).
	Optional<Categoria> findByIdAndUsuarioId(Long id, Long usuarioId);
}
