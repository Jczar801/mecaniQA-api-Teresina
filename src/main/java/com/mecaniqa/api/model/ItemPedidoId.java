package com.mecaniqa.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

/** Chave composta da tabela item_pedido: (pedido_codigo, peca_codigo). */
@Embeddable
public class ItemPedidoId implements Serializable {
    @Column(name = "pedido_codigo")
    private Long pedidoCodigo;

    @Column(name = "peca_codigo")
    private Long pecaCodigo;

    public ItemPedidoId() {}

    public ItemPedidoId(Long pedidoCodigo, Long pecaCodigo) {
        this.pedidoCodigo = pedidoCodigo;
        this.pecaCodigo = pecaCodigo;
    }

    public Long getPedidoCodigo() { return pedidoCodigo; }
    public void setPedidoCodigo(Long pedidoCodigo) { this.pedidoCodigo = pedidoCodigo; }
    public Long getPecaCodigo() { return pecaCodigo; }
    public void setPecaCodigo(Long pecaCodigo) { this.pecaCodigo = pecaCodigo; }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) return true;
        if (!(outro instanceof ItemPedidoId id)) return false;
        return Objects.equals(pedidoCodigo, id.pedidoCodigo) && Objects.equals(pecaCodigo, id.pecaCodigo);
    }

    @Override
    public int hashCode() { return Objects.hash(pedidoCodigo, pecaCodigo); }
}
