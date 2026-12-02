package com.mecaniqa.api.repository;

import com.mecaniqa.api.model.PedidoPecas;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PedidoPecasRepository extends JpaRepository<PedidoPecas, Long> {

    /** Carrega o pedido já com os itens e as peças (evita LazyInitializationException fora da transação). */
    @EntityGraph(attributePaths = {"itens", "itens.peca"})
    Optional<PedidoPecas> findComItensByCodigo(Long codigo);

    /**
     * Busca o pedido travando a linha até o fim da transação (SELECT ... FOR UPDATE).
     * Substitui os blocos synchronized da OAT 3 ao alterar itens e status.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PedidoPecas p WHERE p.codigo = :codigo")
    Optional<PedidoPecas> buscarParaAtualizacao(@Param("codigo") Long codigo);
}
