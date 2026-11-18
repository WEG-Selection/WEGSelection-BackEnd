package com.example.WEG_Selection.usuario.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.mapper.UsuarioMapper;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Regras de {@link FotoUsuarioService}: limite de 5 MB, tipos aceitos pelo conteúdo do
 * arquivo e troca da foto. Os arquivos são gravados em uma pasta temporária do teste.
 */
@DisplayName("FotoUsuarioService · regras de upload")
class FotoUsuarioServiceTest {

    private static final int CINCO_MB = 5 * 1024 * 1024;
    private static final byte[] CABECALHO_JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};

    @TempDir
    Path pastaTemporaria;

    private UsuarioRepository usuarioRepository;
    private UsuarioMapper usuarioMapper;
    private FotoUsuarioService fotoUsuarioService;
    private Usuario usuario;

    @BeforeEach
    void prepararServico() {
        usuarioRepository = mock(UsuarioRepository.class);
        usuarioMapper = mock(UsuarioMapper.class);
        fotoUsuarioService = new FotoUsuarioService(usuarioRepository, usuarioMapper, pastaTemporaria.toString());

        usuario = new Usuario();
        usuario.setId(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(chamada -> chamada.getArgument(0));
        when(usuarioMapper.toResponse(any(Usuario.class))).thenReturn(UsuarioResponseDTO.builder().id(1L).build());
    }

    private static MockMultipartFile arquivo(byte[] conteudo) {
        return new MockMultipartFile("arquivo", "foto-ficticia.jpg", "image/jpeg", conteudo);
    }

    private static byte[] jpgComTamanho(int tamanho) {
        byte[] conteudo = new byte[tamanho];
        System.arraycopy(CABECALHO_JPG, 0, conteudo, 0, CABECALHO_JPG.length);
        return conteudo;
    }

    private Path arquivoGravado(String fotoUrl) {
        String nome = fotoUrl.substring(FotoUsuarioService.ROTA_FOTOS.length());
        return pastaTemporaria.resolve("usuarios").resolve(nome);
    }

    @Test
    @DisplayName("CT-FOT-01 · JPG válido é gravado e fotoUrl é atualizada")
    void deveGravarArquivoQuandoFotoForValida() {
        // Quando
        fotoUsuarioService.salvarFoto(1L, arquivo(CABECALHO_JPG));

        // Então
        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(salvo.capture());
        assertThat(salvo.getValue().getFotoUrl()).startsWith(FotoUsuarioService.ROTA_FOTOS).endsWith(".jpg");
        assertThat(arquivoGravado(salvo.getValue().getFotoUrl())).exists();
    }

    @Test
    @DisplayName("CT-FOT-02 · arquivo com exatamente 5 MB é aceito (valor-limite)")
    void deveAceitarFotoQuandoTiverExatamenteCincoMegabytes() {
        fotoUsuarioService.salvarFoto(1L, arquivo(jpgComTamanho(CINCO_MB)));

        verify(usuarioRepository).save(usuario);
    }

    @Test
    @DisplayName("CT-FOT-02 · arquivo com 5 MB + 1 byte é recusado (valor-limite)")
    void deveRecusarFotoQuandoUltrapassarCincoMegabytes() {
        MockMultipartFile grande = arquivo(jpgComTamanho(CINCO_MB + 1));

        assertThatThrownBy(() -> fotoUsuarioService.salvarFoto(1L, grande))
                .isInstanceOf(RequisicaoInvalidaException.class)
                .hasMessageContaining("5 MB");
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("CT-FOT-03 · conteúdo que não é JPG, PNG ou WEBP é recusado")
    void deveRecusarArquivoQuandoConteudoNaoForImagemAceita() {
        MockMultipartFile texto = arquivo("conteudo ficticio em texto".getBytes());

        assertThatThrownBy(() -> fotoUsuarioService.salvarFoto(1L, texto))
                .isInstanceOf(RequisicaoInvalidaException.class)
                .hasMessageContaining("Formato não aceito");
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("CT-FOT-03 · arquivo vazio é recusado")
    void deveRecusarArquivoQuandoEstiverVazio() {
        MockMultipartFile vazio = arquivo(new byte[0]);

        assertThatThrownBy(() -> fotoUsuarioService.salvarFoto(1L, vazio))
                .isInstanceOf(RequisicaoInvalidaException.class);
    }

    @Test
    @DisplayName("CT-FOT-05 · usuário inexistente gera RecursoNaoEncontradoException")
    void deveLancarExcecaoQuandoUsuarioNaoExistir() {
        when(usuarioRepository.findById(999L)).thenReturn(Optional.empty());
        MockMultipartFile foto = arquivo(CABECALHO_JPG);

        assertThatThrownBy(() -> fotoUsuarioService.salvarFoto(999L, foto))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("CT-FOT-01 · a troca da foto apaga o arquivo anterior")
    void deveApagarArquivoAnteriorQuandoTrocarFoto() throws IOException {
        // Dado
        Path pastaFotos = Files.createDirectories(pastaTemporaria.resolve("usuarios"));
        Path anterior = Files.write(pastaFotos.resolve("anterior.jpg"), CABECALHO_JPG);
        usuario.setFotoUrl(FotoUsuarioService.ROTA_FOTOS + "anterior.jpg");

        // Quando
        fotoUsuarioService.salvarFoto(1L, arquivo(CABECALHO_JPG));

        // Então
        assertThat(anterior).doesNotExist();
    }
}
