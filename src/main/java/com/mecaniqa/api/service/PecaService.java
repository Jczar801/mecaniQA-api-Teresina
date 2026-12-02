package com.mecaniqa.api.service;

import com.mecaniqa.api.dto.PecaDTO;
import com.mecaniqa.api.exception.RecursoNaoEncontradoException;
import com.mecaniqa.api.exception.RequisicaoInvalidaException;
import com.mecaniqa.api.mapper.PecaMapper;
import com.mecaniqa.api.model.Peca;
import com.mecaniqa.api.repository.PecaRepository;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PecaService {
    private final PecaRepository repository;
    private final PecaMapper mapper;

    public PecaService(PecaRepository repository, PecaMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<PecaDTO> listar() {
        return repository.findAll(Sort.by("codigo")).stream().map(mapper::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public PecaDTO buscar(Long codigo) {
        return mapper.toDTO(buscarEntidade(codigo));
    }

    @Transactional
    public PecaDTO criar(PecaDTO dto) {
        Peca peca = mapper.toModel(dto);
        if (peca.getCategoria() == null) throw new RequisicaoInvalidaException("Categoria da peça é obrigatória");
        LocalDateTime agora = agora();
        peca.setDataCadastro(agora);
        peca.setDataUltimaAtualizacao(agora);
        return mapper.toDTO(repository.save(peca));
    }

    @Transactional
    public PecaDTO atualizar(Long codigo, PecaDTO dto) {
        Peca peca = buscarEntidade(codigo);
        mapper.copiarCamposEditaveis(dto, peca);
        peca.setDataUltimaAtualizacao(agora());
        return mapper.toDTO(repository.save(peca));
    }

    @Transactional
    public void excluir(Long codigo) {
        if (!repository.existsById(codigo)) throw new RecursoNaoEncontradoException("Peça não encontrada");
        repository.deleteById(codigo);
        repository.flush(); // faz eventual violação de chave estrangeira aparecer aqui (tratada como 409)
    }

    private Peca buscarEntidade(Long codigo) {
        return repository.findById(codigo).orElseThrow(() -> new RecursoNaoEncontradoException("Peça não encontrada"));
    }

    private static LocalDateTime agora() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }
}
