package com.mecaniqa.api.mapper;

import com.mecaniqa.api.dto.PecaDTO;
import com.mecaniqa.api.model.Peca;
import org.springframework.stereotype.Component;

@Component
public class PecaMapper {

    public Peca toModel(PecaDTO origem) {
        Peca destino = new Peca();
        copiarCamposEditaveis(origem, destino);
        return destino;
    }

    /** Copia para uma peça já existente os campos que o cliente pode alterar (código e datas ficam com o servidor). */
    public void copiarCamposEditaveis(PecaDTO origem, Peca destino) {
        destino.setCodigoBarras(origem.getCodigoBarras());
        destino.setFornecedorMarca(origem.getFornecedorMarca());
        destino.setQuantidadeEstoque(origem.getQuantidadeEstoque());
        destino.setPrecoCusto(origem.getPrecoCusto());
        destino.setPrecoVenda(origem.getPrecoVenda());
        destino.setTamanho(origem.getTamanho());
        destino.setCor(origem.getCor());
        destino.setCategoria(origem.getCategoria());
    }

    public PecaDTO toDTO(Peca origem) {
        PecaDTO destino = new PecaDTO();
        destino.setCodigo(origem.getCodigo());
        destino.setCodigoBarras(origem.getCodigoBarras());
        destino.setFornecedorMarca(origem.getFornecedorMarca());
        destino.setQuantidadeEstoque(origem.getQuantidadeEstoque());
        destino.setPrecoCusto(origem.getPrecoCusto());
        destino.setPrecoVenda(origem.getPrecoVenda());
        destino.setDataCadastro(origem.getDataCadastro());
        destino.setDataUltimaAtualizacao(origem.getDataUltimaAtualizacao());
        destino.setTamanho(origem.getTamanho());
        destino.setCor(origem.getCor());
        destino.setCategoria(origem.getCategoria());
        return destino;
    }
}
