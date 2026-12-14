package com.vitordiamantino.financeiro.orcamento;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.vitordiamantino.financeiro.categoria.Categoria;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class Orcamento {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private Long usuarioId;
	@ManyToOne(optional = false)
	private Categoria categoria;
	/** Sempre o dia 1 do mês a que o limite se refere. */
	private LocalDate mes;
	private BigDecimal limite;

	protected Orcamento() {
	}

	public Orcamento(Long usuarioId, Categoria categoria, LocalDate mes, BigDecimal limite) {
		this.usuarioId = usuarioId;
		this.categoria = categoria;
		this.mes = mes;
		this.limite = limite;
	}

	public void setLimite(BigDecimal limite) {
		this.limite = limite;
	}
}
