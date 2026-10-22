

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


    @Transactional
    public InteresseResponseDTO criar(InteresseRequestDTO dto) {
        Interesse interesse = mapper.toEntity(dto);
        interesse.setAtivo(true);


        Interesse salvo = repository.save(interesse);
        return mapper.toResponseDTO(salvo);
    }


    @Transactional(readOnly = true)
    public List<InteresseResponseDTO> listar() {
        return repository.findByAtivoTrue()
                .stream()
                .map(mapper::toResponseDTO)
                .toList();
    }


    @Transactional(readOnly = true)
    public InteresseResponseDTO buscarPorId(Long id) {
        Interesse interesse = buscarAtivoPorId(id);


        return mapper.toResponseDTO(interesse);
    }


    @Transactional
    public InteresseResponseDTO atualizar(
            Long id,
            InteresseRequestDTO dto) {


        Interesse interesse = buscarAtivoPorId(id);
        mapper.updateEntity(interesse, dto);
        Interesse atualizado = repository.save(interesse);


        return mapper.toResponseDTO(atualizado);
    }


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

