package com.mecaniqa.api.mapper;

import com.mecaniqa.api.dto.ItemPedidoDTO;
import com.mecaniqa.api.dto.ItemPedidoRequestDTO;
import com.mecaniqa.api.dto.PedidoPecasDTO;
import com.mecaniqa.api.model.ItemPedido;
import com.mecaniqa.api.model.Peca;
import com.mecaniqa.api.model.PedidoPecas;
import com.mecaniqa.api.model.StatusPedidoPecas;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import org.springframework.stereotype.Component;

@Component
public class PedidoPecasMapper {

    /** Novo pedido: status, datas e código são sempre definidos pelo servidor. */
    public PedidoPecas novoPedido() {
        PedidoPecas pedido = new PedidoPecas();
        pedido.setStatus(StatusPedidoPecas.ORCANDO);
        pedido.setDataCriacao(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS));
        pedido.setDataUltimaAtualizacao(pedido.getDataCriacao());
        pedido.setItens(new ArrayList<>());
        return pedido;
    }

    public ItemPedido toModel(ItemPedidoRequestDTO dto, Peca peca, PedidoPecas pedido) {
        ItemPedido item = new ItemPedido();
        item.setPedido(pedido);
        item.setPeca(peca);
        item.setQuantidade(dto.getQuantidade());
        return item;
    }

    public PedidoPecasDTO toDTO(PedidoPecas pedido) {
        PedidoPecasDTO dto = new PedidoPecasDTO();
        dto.setCodigo(pedido.getCodigo());
        dto.setStatus(pedido.getStatus());
        dto.setDataCriacao(pedido.getDataCriacao());
        dto.setDataUltimaAtualizacao(pedido.getDataUltimaAtualizacao());
        dto.setItens(pedido.getItens().stream().map(this::toDTO).toList());
        return dto;
    }

    /** O DTO do item omite a referência de volta ao pedido, evitando recursão no JSON. */
    private ItemPedidoDTO toDTO(ItemPedido item) {
        ItemPedidoDTO resultado = new ItemPedidoDTO();
        resultado.setCodigoPeca(item.getPeca().getCodigo());
        resultado.setQuantidade(item.getQuantidade());
        return resultado;
    }
}
