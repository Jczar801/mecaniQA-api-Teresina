package com.mecaniqa.api.service;

import com.mecaniqa.api.dto.AtualizarStatusPedidoPecasDTO;
import com.mecaniqa.api.dto.CriarPedidoPecasDTO;
import com.mecaniqa.api.dto.ItemPedidoRequestDTO;
import com.mecaniqa.api.dto.PedidoPecasDTO;
import com.mecaniqa.api.exception.RecursoNaoEncontradoException;
import com.mecaniqa.api.exception.RequisicaoInvalidaException;
import com.mecaniqa.api.mapper.PedidoPecasMapper;
import com.mecaniqa.api.model.ItemPedido;
import com.mecaniqa.api.model.Peca;
import com.mecaniqa.api.model.PedidoPecas;
import com.mecaniqa.api.repository.PecaRepository;
import com.mecaniqa.api.repository.PedidoPecasRepository;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoPecasService {
    private final PedidoPecasRepository repository;
    private final PecaRepository pecas;
    private final PedidoPecasMapper mapper;

    public PedidoPecasService(PedidoPecasRepository repository, PecaRepository pecas, PedidoPecasMapper mapper) {
        this.repository = repository;
        this.pecas = pecas;
        this.mapper = mapper;
    }

    /** US03: cria o pedido (status ORCANDO). Os itens iniciais são todos validados antes de qualquer gravação. */
    @Transactional
    public PedidoPecasDTO criar(CriarPedidoPecasDTO dto) {
        PedidoPecas pedido = mapper.novoPedido();
        if (dto.getItens() != null) {
            for (ItemPedidoRequestDTO item : dto.getItens()) adicionarItem(pedido, item);
        }
        return mapper.toDTO(repository.save(pedido));
    }

    /** US04: adiciona uma peça ao pedido; repetir a peça soma a quantidade no mesmo item. */
    @Transactional
    public PedidoPecasDTO adicionarPeca(Long codigo, ItemPedidoRequestDTO dto) {
        PedidoPecas pedido = buscarParaAtualizacao(codigo);
        adicionarItem(pedido, dto);
        pedido.setDataUltimaAtualizacao(agora());
        repository.flush();
        return mapper.toDTO(pedido);
    }

    /** US05: altera o status do pedido. */
    @Transactional
    public PedidoPecasDTO modificarStatus(Long codigo, AtualizarStatusPedidoPecasDTO dto) {
        if (dto.getStatus() == null) throw new RequisicaoInvalidaException("Status obrigatório");
        PedidoPecas pedido = buscarParaAtualizacao(codigo);
        pedido.setStatus(dto.getStatus());
        pedido.setDataUltimaAtualizacao(agora());
        repository.flush();
        return mapper.toDTO(pedido);
    }

    private PedidoPecas buscarParaAtualizacao(Long codigo) {
        return repository.buscarParaAtualizacao(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado"));
    }

    private void adicionarItem(PedidoPecas pedido, ItemPedidoRequestDTO dto) {
        if (dto == null || dto.getCodigoPeca() == null || dto.getCodigoPeca() <= 0
                || dto.getQuantidade() == null || dto.getQuantidade() <= 0) {
            throw new RequisicaoInvalidaException("Peça e quantidade positiva obrigatórias");
        }
        Peca peca = pecas.findById(dto.getCodigoPeca())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Peça não encontrada"));
        for (ItemPedido item : pedido.getItens()) {
            if (item.getPeca().getCodigo().equals(dto.getCodigoPeca())) {
                long quantidade = (long) item.getQuantidade() + dto.getQuantidade();
                if (quantidade > Integer.MAX_VALUE) throw new RequisicaoInvalidaException("Quantidade excede o limite");
                item.setQuantidade((int) quantidade);
                return;
            }
        }
        pedido.getItens().add(mapper.toModel(dto, peca, pedido));
    }

    private static LocalDateTime agora() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }
}
