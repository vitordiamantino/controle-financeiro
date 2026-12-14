package com.vitordiamantino.financeiro.transacao;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.vitordiamantino.financeiro.categoria.Categoria;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class Transacao {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private Long usuarioId;
	@ManyToOne(optional = false)
	private Categoria categoria;
	private LocalDate data;
	// Dinheiro é BigDecimal no Java e NUMERIC(14,2) no banco. double erra centavo (0.1 + 0.2 != 0.3).
	private BigDecimal valor;
	private String descricao;

	protected Transacao() {
	}

	public Transacao(Long usuarioId, Categoria categoria, LocalDate data, BigDecimal valor, String descricao) {
		this.usuarioId = usuarioId;
		alterar(categoria, data, valor, descricao);
	}

	public void alterar(Categoria categoria, LocalDate data, BigDecimal valor, String descricao) {
		this.categoria = categoria;
		this.data = data;
		this.valor = valor;
		this.descricao = descricao;
	}

	public Long getId() {
		return id;
	}

	public Categoria getCategoria() {
		return categoria;
	}

	public LocalDate getData() {
		return data;
	}

	public BigDecimal getValor() {
		return valor;
	}

	public String getDescricao() {
		return descricao;
	}
}
