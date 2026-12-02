package com.mecaniqa.api.service;

import com.mecaniqa.api.dto.AtualizarStatusOrdemServicoDTO;
import com.mecaniqa.api.dto.CriarOrdemServicoDTO;
import com.mecaniqa.api.dto.OrdemServicoDTO;
import com.mecaniqa.api.exception.RecursoNaoEncontradoException;
import com.mecaniqa.api.exception.RequisicaoInvalidaException;
import com.mecaniqa.api.mapper.OrdemServicoMapper;
import com.mecaniqa.api.model.OrdemServico;
import com.mecaniqa.api.model.PedidoPecas;
import com.mecaniqa.api.model.Servico;
import com.mecaniqa.api.repository.OrdemServicoRepository;
import com.mecaniqa.api.repository.PedidoPecasRepository;
import com.mecaniqa.api.repository.ServicoRepository;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrdemServicoService {
    private final OrdemServicoRepository repository;
    private final ServicoRepository servicos;
    private final PedidoPecasRepository pedidos;
    private final OrdemServicoMapper mapper;

    public OrdemServicoService(OrdemServicoRepository repository, ServicoRepository servicos,
            PedidoPecasRepository pedidos, OrdemServicoMapper mapper) {
        this.repository = repository;
        this.servicos = servicos;
        this.pedidos = pedidos;
        this.mapper = mapper;
    }

    /** US01: cria a OS pelo Builder (status ABERTO) com os serviços e pedidos de peças informados. */
    @Transactional
    public OrdemServicoDTO criar(CriarOrdemServicoDTO dto) {
        List<Servico> selecionados = ids(dto.getCodigosServicos()).stream()
                .map(codigo -> servicos.findById(codigo)
                        .orElseThrow(() -> new RecursoNaoEncontradoException("Serviço não encontrado")))
                .toList();
        List<PedidoPecas> materiais = ids(dto.getCodigosPedidosPecas()).stream()
                .map(codigo -> pedidos.findById(codigo)
                        .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado")))
                .toList();
        OrdemServico ordem = mapper.toModel(dto, selecionados, materiais);
        return mapper.toDTO(repository.save(ordem));
    }

    /** US02: altera o status da OS, preservando a data de criação. */
    @Transactional
    public OrdemServicoDTO modificarStatus(Long codigo, AtualizarStatusOrdemServicoDTO dto) {
        if (dto.getStatus() == null) throw new RequisicaoInvalidaException("Status obrigatório");
        OrdemServico ordem = repository.findById(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Ordem de serviço não encontrada"));
        ordem.setStatus(dto.getStatus());
        ordem.setDataUltimaAtualizacao(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS));
        repository.flush();
        return mapper.toDTO(ordem);
    }

    private List<Long> ids(List<Long> codigos) {
        if (codigos == null) return List.of();
        if (codigos.stream().anyMatch(codigo -> codigo == null || codigo <= 0)) {
            throw new RequisicaoInvalidaException("Códigos devem ser positivos");
        }
        return codigos.stream().distinct().toList();
    }
}
