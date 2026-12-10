package com.habili.recursos;

import java.time.Duration;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.habili.services.ArmazenamentoService;
import com.habili.services.TipoImagem;

// entrega as imagens salvas (fotos de perfil, portfólio, fotos de avaliação); público
@RestController
public class ArquivoRecurso {

    private final ArmazenamentoService armazenamento;

    public ArquivoRecurso(ArmazenamentoService armazenamento) {
        this.armazenamento = armazenamento;
    }

    @GetMapping("/arquivos/{nome}")
    public ResponseEntity<Resource> baixar(@PathVariable String nome) {
        Resource arquivo = armazenamento.carregar(nome);
        TipoImagem tipo = TipoImagem.daExtensao(nome);
        // o nome é um UUID que nunca muda de conteúdo, então o navegador pode guardar por bastante tempo
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(tipo.mime()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic().immutable())
                .header("X-Content-Type-Options", "nosniff")
                .body(arquivo);
    }
}
