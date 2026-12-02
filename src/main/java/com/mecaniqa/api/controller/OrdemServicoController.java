package com.mecaniqa.api.controller;

import com.mecaniqa.api.dto.AtualizarStatusOrdemServicoDTO;
import com.mecaniqa.api.dto.CriarOrdemServicoDTO;
import com.mecaniqa.api.dto.OrdemServicoDTO;
import com.mecaniqa.api.service.OrdemServicoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ordens-servico")
public class OrdemServicoController {
    private final OrdemServicoService service;

    public OrdemServicoController(OrdemServicoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<OrdemServicoDTO> criar(@RequestBody CriarOrdemServicoDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @PatchMapping("/{codigo}/status")
    public OrdemServicoDTO modificarStatus(@PathVariable Long codigo, @RequestBody AtualizarStatusOrdemServicoDTO dto) {
        return service.modificarStatus(codigo, dto);
    }
}
