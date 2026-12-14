package com.vitordiamantino.financeiro.config;

import java.time.LocalDate;
import java.time.YearMonth;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Faixa de datas que a API aceita. Todo mês e toda data vindos do cliente passam por aqui antes de chegar ao banco:
 * um ano absurdo (por exemplo -9999) fazia a série de meses do painel não terminar.
 */
public final class Periodo {

	static final int ANO_MINIMO = 1900;
	static final int ANO_MAXIMO = 2100;

	private Periodo() {
	}

	/** O mês pedido, ou o mês atual quando o cliente não mandou nenhum. */
	public static YearMonth mes(YearMonth pedido) {
		if (pedido == null) {
			return YearMonth.now();
		}
		conferir(pedido.getYear());
		return pedido;
	}

	public static LocalDate data(LocalDate data) {
		conferir(data.getYear());
		return data;
	}

	private static void conferir(int ano) {
		if (ano < ANO_MINIMO || ano > ANO_MAXIMO) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Data fora do intervalo aceito (%d a %d)".formatted(ANO_MINIMO, ANO_MAXIMO));
		}
	}
}
