

package com.example.WEG_Selection.interesse.service;


import com.example.WEG_Selection.interesse.dto.InteresseRequestDTO;
import com.example.WEG_Selection.interesse.dto.InteresseResponseDTO;
import com.example.WEG_Selection.interesse.mapper.InteresseMapper;
import com.example.WEG_Selection.interesse.model.Interesse;
import com.example.WEG_Selection.interesse.repository.InteresseRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;


import java.util.List;


/**
 * Regras de manutenção das áreas de interesse.
 *
 * <p>O cadastro nasce ativo e a exclusão é lógica ({@code ativo=false}); as
 * consultas só enxergam áreas ativas. Atende RF05-A7
 * (specs/002-conversas-e-interesses).</p>
 */
@Service
public class InteresseService {


    private final InteresseRepository repository;
    private final InteresseMapper mapper;


    public InteresseService(
            InteresseRepository repository,
            InteresseMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }


    /**
     * Cadastra uma nova área de interesse ativa.
     *
     * @param dto nome (obrigatório) e descrição (opcional)
     * @return a área de interesse cadastrada
     */
    @Transactional
    public InteresseResponseDTO criar(InteresseRequestDTO dto) {
        Interesse interesse = mapper.toEntity(dto);
        interesse.setAtivo(true);


        Interesse salvo = repository.save(interesse);
        return mapper.toResponseDTO(salvo);
    }


    /**
     * Lista as áreas de interesse ativas.
     *
     * @return áreas de interesse ativas
     */
    @Transactional(readOnly = true)
    public List<InteresseResponseDTO> listar() {
        return repository.findByAtivoTrue()
                .stream()
                .map(mapper::toResponseDTO)
                .toList();
    }


    /**
     * Busca uma área de interesse ativa pelo id.
     *
     * @param id id da área de interesse
     * @return a área de interesse encontrada
     * @throws ResponseStatusException com {@code 400} se o id não for positivo
     *                                 ou {@code 404} se não existir/estiver inativa
     */
    @Transactional(readOnly = true)
    public InteresseResponseDTO buscarPorId(Long id) {
        Interesse interesse = buscarAtivoPorId(id);


        return mapper.toResponseDTO(interesse);
    }


    /**
     * Atualiza nome e descrição de uma área de interesse ativa.
     *
     * @param id  id da área de interesse
     * @param dto novos dados
     * @return a área de interesse atualizada
     * @throws ResponseStatusException com {@code 400} se o id não for positivo
     *                                 ou {@code 404} se não existir/estiver inativa
     */
    @Transactional
    public InteresseResponseDTO atualizar(
            Long id,
            InteresseRequestDTO dto) {


        Interesse interesse = buscarAtivoPorId(id);
        mapper.updateEntity(interesse, dto);
        Interesse atualizado = repository.save(interesse);


        return mapper.toResponseDTO(atualizado);
    }


    /**
     * Inativa uma área de interesse (exclusão lógica).
     *
     * @param id id da área de interesse
     * @throws ResponseStatusException com {@code 400} se o id não for positivo
     *                                 ou {@code 404} se não existir/estiver inativa
     */
    @Transactional
    public void excluir(Long id) {
        Interesse interesse = buscarAtivoPorId(id);
        interesse.setAtivo(false);
        repository.save(interesse);
    }


    private Interesse buscarAtivoPorId(Long id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O ID deve ser um número positivo."
            );
        }


        Interesse interesse = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Área de interesse não encontrada."
                ));


        if (!interesse.isAtivo()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Área de interesse não encontrada ou inativa."
            );
        }
        return interesse;
    }
}

