package com.vitordiamantino.financeiro.categoria;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Categoria {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private Long usuarioId;
	private String nome;
	@Enumerated(EnumType.STRING)
	private TipoCategoria tipo;

	protected Categoria() {
	}

	public Categoria(Long usuarioId, String nome, TipoCategoria tipo) {
		this.usuarioId = usuarioId;
		this.nome = nome;
		this.tipo = tipo;
	}

	public Long getId() {
		return id;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public TipoCategoria getTipo() {
		return tipo;
	}
}
