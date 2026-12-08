package com.habili.seguranca;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

// configurações do CORS
@ConfigurationProperties(prefix = "habili.cors")
public record CorsPropriedades(List<String> origens) {
}
