package com.defulo.api;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DeFuloBackendApplication {

	public static void main(String[] args) {
		// Datas são gravadas sem fuso: o servidor trabalha sempre em UTC, onde quer que rode.
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
		SpringApplication.run(DeFuloBackendApplication.class, args);
	}

}
