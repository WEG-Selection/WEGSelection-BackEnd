package com.example.WEG_Selection.usuario.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.mapper.UsuarioMapper;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Guarda a foto de perfil do usuário numa pasta do back-end e grava no banco
 * apenas o caminho (rota) para buscá-la depois.
 */
@Service
public class FotoUsuarioService {

    /** Prefixo da rota pública da foto; combina com o mapeamento em UploadsWebConfig. */
    public static final String ROTA_FOTOS = "/uploads/usuarios/";

    private static final long TAMANHO_MAXIMO_BYTES = 5L * 1024 * 1024;

    private final UsuarioRepository usuarioRepository;
    private final UsuarioMapper usuarioMapper;
    private final Path pastaFotos;

    public FotoUsuarioService(
            UsuarioRepository usuarioRepository,
            UsuarioMapper usuarioMapper,
            @Value("${app.uploads.dir:uploads}") String pastaUploads) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioMapper = usuarioMapper;
        this.pastaFotos = Path.of(pastaUploads, "usuarios").toAbsolutePath().normalize();
    }

    /**
     * Salva (ou troca) a foto do usuário.
     *
     * @param usuarioId id do usuário dono da foto
     * @param arquivo   imagem enviada (JPG, PNG ou WEBP, até 5 MB)
     * @return o usuário atualizado, já com {@code fotoUrl}
     * @throws RecursoNaoEncontradoException se o usuário não existir
     * @throws RequisicaoInvalidaException   se o arquivo estiver vazio, for grande demais ou não for imagem aceita
     */
    @Transactional
    public UsuarioResponseDTO salvarFoto(Long usuarioId, MultipartFile arquivo) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Usuário não encontrado com id: " + usuarioId));

        if (arquivo == null || arquivo.isEmpty()) {
            throw new RequisicaoInvalidaException("Envie um arquivo de imagem.");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO_BYTES) {
            throw new RequisicaoInvalidaException("A foto deve ter no máximo 5 MB.");
        }

        String extensao = detectarExtensao(arquivo);
        String nomeArquivo = "usuario-" + usuarioId + "-" + UUID.randomUUID() + "." + extensao;
        Path destino = pastaFotos.resolve(nomeArquivo).normalize();

        if (!destino.startsWith(pastaFotos)) {
            throw new RequisicaoInvalidaException("Nome de arquivo inválido.");
        }

        try {
            Files.createDirectories(pastaFotos);
            try (InputStream entrada = arquivo.getInputStream()) {
                Files.copy(entrada, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível gravar a foto.", e);
        }

        String fotoAnterior = usuario.getFotoUrl();
        usuario.setFotoUrl(ROTA_FOTOS + nomeArquivo);
        Usuario salvo = usuarioRepository.save(usuario);

        apagarFotoAnterior(fotoAnterior);

        return usuarioMapper.toResponse(salvo);
    }

    /** Descobre o tipo real pelos primeiros bytes (não confia no nome nem no content-type enviado). */
    private String detectarExtensao(MultipartFile arquivo) {
        byte[] inicio = new byte[12];
        int lidos;
        try (InputStream entrada = arquivo.getInputStream()) {
            lidos = entrada.readNBytes(inicio, 0, inicio.length);
        } catch (IOException e) {
            throw new RequisicaoInvalidaException("Não foi possível ler o arquivo enviado.");
        }

        if (lidos >= 3
                && (inicio[0] & 0xFF) == 0xFF && (inicio[1] & 0xFF) == 0xD8 && (inicio[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (lidos >= 8
                && (inicio[0] & 0xFF) == 0x89 && inicio[1] == 'P' && inicio[2] == 'N' && inicio[3] == 'G') {
            return "png";
        }
        if (lidos >= 12
                && inicio[0] == 'R' && inicio[1] == 'I' && inicio[2] == 'F' && inicio[3] == 'F'
                && inicio[8] == 'W' && inicio[9] == 'E' && inicio[10] == 'B' && inicio[11] == 'P') {
            return "webp";
        }
        throw new RequisicaoInvalidaException("Formato não aceito. Envie uma imagem JPG, PNG ou WEBP.");
    }

    private void apagarFotoAnterior(String fotoUrlAnterior) {
        if (fotoUrlAnterior == null || !fotoUrlAnterior.startsWith(ROTA_FOTOS)) {
            return;
        }
        Path antiga = pastaFotos.resolve(fotoUrlAnterior.substring(ROTA_FOTOS.length())).normalize();
        if (antiga.startsWith(pastaFotos)) {
            try {
                Files.deleteIfExists(antiga);
            } catch (IOException ignorada) {
                // foto antiga que não pôde ser apagada não impede a troca
            }
        }
    }
}