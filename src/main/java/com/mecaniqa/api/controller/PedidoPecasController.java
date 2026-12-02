package com.mecaniqa.api.controller;

import com.mecaniqa.api.dto.AtualizarStatusPedidoPecasDTO;
import com.mecaniqa.api.dto.CriarPedidoPecasDTO;
import com.mecaniqa.api.dto.ItemPedidoRequestDTO;
import com.mecaniqa.api.dto.PedidoPecasDTO;
import com.mecaniqa.api.service.PedidoPecasService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pedidos-pecas")
public class PedidoPecasController {
    private final PedidoPecasService service;

    public PedidoPecasController(PedidoPecasService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PedidoPecasDTO> criar(@RequestBody CriarPedidoPecasDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @PostMapping("/{codigo}/itens")
    public PedidoPecasDTO adicionarPeca(@PathVariable Long codigo, @RequestBody ItemPedidoRequestDTO dto) {
        return service.adicionarPeca(codigo, dto);
    }

    @PatchMapping("/{codigo}/status")
    public PedidoPecasDTO modificarStatus(@PathVariable Long codigo, @RequestBody AtualizarStatusPedidoPecasDTO dto) {
        return service.modificarStatus(codigo, dto);
    }
}
