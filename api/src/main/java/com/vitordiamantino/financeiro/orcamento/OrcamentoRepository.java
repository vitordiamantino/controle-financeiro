package com.vitordiamantino.financeiro.orcamento;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrcamentoRepository extends JpaRepository<Orcamento, Long> {

	Optional<Orcamento> findByIdAndUsuarioId(Long id, Long usuarioId);

	Optional<Orcamento> findByUsuarioIdAndCategoriaIdAndMes(Long usuarioId, Long categoriaId, LocalDate mes);
}
