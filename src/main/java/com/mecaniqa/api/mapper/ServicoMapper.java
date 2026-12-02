package com.mecaniqa.api.mapper;

import com.mecaniqa.api.dto.ServicoDTO;
import com.mecaniqa.api.model.Servico;
import org.springframework.stereotype.Component;

@Component
public class ServicoMapper {

    public Servico toModel(ServicoDTO origem) {
        Servico destino = new Servico();
        copiarCamposEditaveis(origem, destino);
        return destino;
    }

    /** Copia para um serviço já existente os campos que o cliente pode alterar (código e datas ficam com o servidor). */
    public void copiarCamposEditaveis(ServicoDTO origem, Servico destino) {
        destino.setNome(origem.getNome());
        destino.setTempoEstimadoMinutos(origem.getTempoEstimadoMinutos());
        destino.setCustoTabelado(origem.getCustoTabelado());
    }

    public ServicoDTO toDTO(Servico origem) {
        ServicoDTO destino = new ServicoDTO();
        destino.setCodigo(origem.getCodigo());
        destino.setNome(origem.getNome());
        destino.setTempoEstimadoMinutos(origem.getTempoEstimadoMinutos());
        destino.setCustoTabelado(origem.getCustoTabelado());
        destino.setDataCriacao(origem.getDataCriacao());
        destino.setDataUltimaAtualizacao(origem.getDataUltimaAtualizacao());
        return destino;
    }
}
