package com.habili.services;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.habili.excecoes.RegraNegocioException;

/**
 * Guarda as imagens enviadas em uma pasta do servidor (habili.upload.dir). O nome salvo é gerado pelo sistema
 * (UUID + extensão do tipo detectado), então o nome enviado pelo usuário nunca vira caminho de arquivo.
 * Em hospedagens com disco temporário (Render, Heroku...) use um volume persistente ou outro storage.
 */
@Service
public class ArmazenamentoService {

    public static final long TAMANHO_MAXIMO = 5L * 1024 * 1024;
    private static final Pattern NOME_VALIDO = Pattern.compile("[0-9a-f]{32}\\.(jpg|png|webp)");

    private final Path pasta;

    public ArmazenamentoService(@Value("${habili.upload.dir:uploads}") String dir) throws IOException {
        this.pasta = Path.of(dir).toAbsolutePath().normalize();
        Files.createDirectories(pasta);
    }

    /** Valida (tamanho e tipo pelo conteúdo) e grava. Devolve o nome salvo. */
    public String salvarImagem(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new RegraNegocioException("envie uma imagem");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO) {
            throw new RegraNegocioException("a imagem deve ter no máximo 5 MB");
        }
        try (InputStream in = arquivo.getInputStream()) {
            byte[] inicio = in.readNBytes(16);
            TipoImagem tipo = TipoImagem.detectar(inicio);
            if (tipo == null) {
                throw new RegraNegocioException("formato não aceito: envie JPG, PNG ou WEBP");
            }
            String nome = UUID.randomUUID().toString().replace("-", "") + "." + tipo.extensao();
            Path destino = pasta.resolve(nome).normalize();
            if (!destino.startsWith(pasta)) {
                throw new RegraNegocioException("nome de arquivo inválido");
            }
            // grava os bytes já lidos e o resto do fluxo
            try (var saida = Files.newOutputStream(destino)) {
                saida.write(inicio);
                in.transferTo(saida);
            }
            return nome;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "não foi possível salvar a imagem");
        }
    }

    /** Abre um arquivo salvo; 404 se o nome não for um dos nossos ou não existir. */
    public Resource carregar(String nome) {
        if (nome == null || !NOME_VALIDO.matcher(nome).matches()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "arquivo não encontrado");
        }
        Path caminho = pasta.resolve(nome).normalize();
        if (!caminho.startsWith(pasta) || !Files.isRegularFile(caminho)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "arquivo não encontrado");
        }
        return new PathResource(caminho);
    }

    /** Apaga sem erro se já não existir. */
    public void excluir(String nome) {
        if (nome == null || !NOME_VALIDO.matcher(nome).matches()) {
            return;
        }
        try {
            Files.deleteIfExists(pasta.resolve(nome).normalize());
        } catch (IOException e) {
            // arquivo órfão não impede a operação
        }
    }

    /** Caminho público (relativo à API) de um arquivo salvo; null se não houver. */
    public static String url(String nome) {
        return nome == null ? null : "/arquivos/" + nome;
    }
}
