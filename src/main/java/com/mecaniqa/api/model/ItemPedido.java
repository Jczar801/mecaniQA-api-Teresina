package com.mecaniqa.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/** Entidade associativa entre PedidoPecas e Peca, com a quantidade pedida. */
@Entity
@Table(name = "item_pedido")
public class ItemPedido {
    @EmbeddedId
    private ItemPedidoId id = new ItemPedidoId();

    @MapsId("pedidoCodigo")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_codigo", nullable = false)
    private PedidoPecas pedido;

    @MapsId("pecaCodigo")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "peca_codigo", nullable = false)
    private Peca peca;

    @Column(name = "quantidade", nullable = false)
    private Integer quantidade;

    /** Construtor padrão exigido pelo JPA. */
    public ItemPedido() {}

    public ItemPedidoId getId() { return id; }
    public PedidoPecas getPedido() { return pedido; }
    public void setPedido(PedidoPecas pedido) { this.pedido = pedido; }
    public Peca getPeca() { return peca; }
    public void setPeca(Peca peca) { this.peca = peca; }
    public Integer getQuantidade() { return quantidade; }
    public void setQuantidade(Integer quantidade) { this.quantidade = quantidade; }
}
