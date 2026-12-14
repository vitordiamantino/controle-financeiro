package com.vitordiamantino.financeiro.dashboard;

import java.time.YearMonth;

import com.vitordiamantino.financeiro.auth.UsuarioLogado;
import com.vitordiamantino.financeiro.config.Periodo;
import com.vitordiamantino.financeiro.dashboard.Dashboard.Resumo;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
class DashboardController {

	private final DashboardRepository consultas;

	DashboardController(DashboardRepository consultas) {
		this.consultas = consultas;
	}

	@GetMapping
	Dashboard ver(@RequestParam(required = false) YearMonth mes, @AuthenticationPrincipal UsuarioLogado usuario) {
		YearMonth periodo = Periodo.mes(mes);
		Long uid = usuario.id();
		return new Dashboard(Resumo.de(consultas.totais(uid, periodo)), consultas.gastosPorCategoria(uid, periodo),
				consultas.evolucao(uid, periodo), consultas.orcamentos(uid, periodo));
	}
}
