package com.mecaniqa.api.mapper;

import com.mecaniqa.api.dto.CriarOrdemServicoDTO;
import com.mecaniqa.api.dto.OrdemServicoDTO;
import com.mecaniqa.api.model.OrdemServico;
import com.mecaniqa.api.model.PedidoPecas;
import com.mecaniqa.api.model.Servico;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class OrdemServicoMapper {
    private final ServicoMapper servicoMapper;
    private final PedidoPecasMapper pedidoPecasMapper;

    public OrdemServicoMapper(ServicoMapper servicoMapper, PedidoPecasMapper pedidoPecasMapper) {
        this.servicoMapper = servicoMapper;
        this.pedidoPecasMapper = pedidoPecasMapper;
    }

    public OrdemServico toModel(CriarOrdemServicoDTO dto, List<Servico> servicos, List<PedidoPecas> pedidos) {
        OrdemServico.Builder builder = OrdemServico.builder().descricao(dto.getDescricao());
        servicos.forEach(builder::adicionarServico);
        pedidos.forEach(builder::adicionarPedidoPecas);
        return builder.build();
    }

    public OrdemServicoDTO toDTO(OrdemServico ordem) {
        OrdemServicoDTO dto = new OrdemServicoDTO();
        dto.setCodigo(ordem.getCodigo());
        dto.setDescricao(ordem.getDescricao());
        dto.setStatus(ordem.getStatus());
        dto.setDataCriacao(ordem.getDataCriacao());
        dto.setDataUltimaAtualizacao(ordem.getDataUltimaAtualizacao());
        dto.setServicos(ordem.getServicos().stream().map(servicoMapper::toDTO).toList());
        dto.setPedidosPecas(ordem.getPedidosPecas().stream().map(pedidoPecasMapper::toDTO).toList());
        return dto;
    }
}
