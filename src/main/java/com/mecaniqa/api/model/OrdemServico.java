package com.mecaniqa.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Ordem de Serviço. Continua sendo criada pela aplicação apenas pelo Builder (OAT 2);
 * o construtor sem argumentos é protegido e existe só porque o JPA o exige.
 */
@Entity
@Table(name = "ordem_servico")
public class OrdemServico {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "codigo")
    private Long codigo;

    @Column(name = "descricao", length = 255)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", columnDefinition = "VARCHAR(30)")
    private StatusOrdemServico status;

    @Column(name = "data_criacao", updatable = false)
    private LocalDateTime dataCriacao;

    @Column(name = "data_ultima_atualizacao")
    private LocalDateTime dataUltimaAtualizacao;

    @ManyToMany
    @JoinTable(name = "ordem_servico_servico",
            joinColumns = @JoinColumn(name = "ordem_servico_codigo"),
            inverseJoinColumns = @JoinColumn(name = "servico_codigo"))
    @OrderBy("codigo ASC")
    private List<Servico> servicos = new ArrayList<>();

    @ManyToMany
    @JoinTable(name = "ordem_servico_pedido_pecas",
            joinColumns = @JoinColumn(name = "ordem_servico_codigo"),
            inverseJoinColumns = @JoinColumn(name = "pedido_pecas_codigo"))
    @OrderBy("codigo ASC")
    private List<PedidoPecas> pedidosPecas = new ArrayList<>();

    /** Construtor padrão exigido pelo JPA. Não use diretamente: use {@link #builder()}. */
    protected OrdemServico() {}

    private OrdemServico(Builder builder) {
        descricao = builder.descricao;
        status = StatusOrdemServico.ABERTO;
        dataCriacao = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        dataUltimaAtualizacao = dataCriacao;
        servicos = new ArrayList<>(builder.servicos);
        pedidosPecas = new ArrayList<>(builder.pedidosPecas);
    }

    public static Builder builder() { return new Builder(); }
    public Long getCodigo() { return codigo; }
    public String getDescricao() { return descricao; }
    public StatusOrdemServico getStatus() { return status; }
    public void setStatus(StatusOrdemServico status) { this.status = Objects.requireNonNull(status); }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public LocalDateTime getDataUltimaAtualizacao() { return dataUltimaAtualizacao; }
    public void setDataUltimaAtualizacao(LocalDateTime data) { dataUltimaAtualizacao = data; }
    /** Visão somente leitura: as associações são definidas pelo Builder. */
    public List<Servico> getServicos() { return Collections.unmodifiableList(servicos); }
    /** Visão somente leitura: as associações são definidas pelo Builder. */
    public List<PedidoPecas> getPedidosPecas() { return Collections.unmodifiableList(pedidosPecas); }

    public static class Builder {
        private String descricao;
        private final List<Servico> servicos = new ArrayList<>();
        private final List<PedidoPecas> pedidosPecas = new ArrayList<>();

        private Builder() {}
        public Builder descricao(String descricao) { this.descricao = descricao; return this; }
        public Builder adicionarServico(Servico servico) {
            servicos.add(Objects.requireNonNull(servico));
            return this;
        }
        public Builder adicionarPedidoPecas(PedidoPecas pedido) {
            pedidosPecas.add(Objects.requireNonNull(pedido));
            return this;
        }
        public OrdemServico build() { return new OrdemServico(this); }
    }
}
