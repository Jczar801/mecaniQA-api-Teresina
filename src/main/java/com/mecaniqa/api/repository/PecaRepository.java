package com.mecaniqa.api.repository;

import com.mecaniqa.api.model.Peca;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PecaRepository extends JpaRepository<Peca, Long> {
    /** Substitui a consulta manual "SELECT * FROM peca WHERE codigo_barras = ?" da OAT 3 (derived query). */
    Optional<Peca> findByCodigoBarras(String codigoBarras);
}
