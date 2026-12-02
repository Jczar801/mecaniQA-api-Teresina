package com.mecaniqa.api.service;

import com.mecaniqa.api.dto.ServicoDTO;
import com.mecaniqa.api.exception.RecursoNaoEncontradoException;
import com.mecaniqa.api.mapper.ServicoMapper;
import com.mecaniqa.api.model.Servico;
import com.mecaniqa.api.repository.ServicoRepository;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServicoService {
    private final ServicoRepository repository;
    private final ServicoMapper mapper;

    public ServicoService(ServicoRepository repository, ServicoMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<ServicoDTO> listar() {
        return repository.findAll(Sort.by("codigo")).stream().map(mapper::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public ServicoDTO buscar(Long codigo) {
        return mapper.toDTO(buscarEntidade(codigo));
    }

    @Transactional
    public ServicoDTO criar(ServicoDTO dto) {
        Servico servico = mapper.toModel(dto);
        LocalDateTime agora = agora();
        servico.setDataCriacao(agora);
        servico.setDataUltimaAtualizacao(agora);
        return mapper.toDTO(repository.save(servico));
    }

    @Transactional
    public ServicoDTO atualizar(Long codigo, ServicoDTO dto) {
        Servico servico = buscarEntidade(codigo);
        mapper.copiarCamposEditaveis(dto, servico);
        servico.setDataUltimaAtualizacao(agora());
        return mapper.toDTO(repository.save(servico));
    }

    @Transactional
    public void excluir(Long codigo) {
        if (!repository.existsById(codigo)) throw new RecursoNaoEncontradoException("Serviço não encontrado");
        repository.deleteById(codigo);
        repository.flush(); // faz eventual violação de chave estrangeira aparecer aqui (tratada como 409)
    }

    private Servico buscarEntidade(Long codigo) {
        return repository.findById(codigo).orElseThrow(() -> new RecursoNaoEncontradoException("Serviço não encontrado"));
    }

    private static LocalDateTime agora() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }
}
