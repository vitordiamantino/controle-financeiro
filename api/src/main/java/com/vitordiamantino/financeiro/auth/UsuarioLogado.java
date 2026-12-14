package com.vitordiamantino.financeiro.auth;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Quem está na sessão. Os controllers recebem este objeto e tiram dele o id do dono dos dados: o id do usuário nunca
 * vem do corpo nem da URL da requisição.
 */
public record UsuarioLogado(Long id, String nome, String email, String senhaHash, boolean demo) implements UserDetails {

	public static UsuarioLogado de(Usuario u) {
		return new UsuarioLogado(u.getId(), u.getNome(), u.getEmail(), u.getSenhaHash(), u.isDemo());
	}

	/** Cópia que vai para a sessão: o hash da senha só existe durante a conferência do login. */
	UsuarioLogado semSenha() {
		return new UsuarioLogado(id, nome, email, null, demo);
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return List.of(new SimpleGrantedAuthority("ROLE_USER"));
	}

	@Override
	public String getPassword() {
		return senhaHash;
	}

	@Override
	public String getUsername() {
		return email;
	}
}
