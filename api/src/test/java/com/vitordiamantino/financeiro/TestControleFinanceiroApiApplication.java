package com.vitordiamantino.financeiro;

import org.springframework.boot.SpringApplication;

public class TestControleFinanceiroApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(ControleFinanceiroApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
