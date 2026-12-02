package com.mecaniqa.api.controller;

import com.mecaniqa.api.dto.PecaDTO;
import com.mecaniqa.api.service.PecaService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pecas")
public class PecaController {
    private final PecaService service;

    public PecaController(PecaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PecaDTO> criar(@RequestBody PecaDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @GetMapping
    public List<PecaDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{codigo}")
    public PecaDTO buscar(@PathVariable Long codigo) {
        return service.buscar(codigo);
    }

    @PutMapping("/{codigo}")
    public PecaDTO atualizar(@PathVariable Long codigo, @RequestBody PecaDTO dto) {
        return service.atualizar(codigo, dto);
    }

    @DeleteMapping("/{codigo}")
    public ResponseEntity<Void> excluir(@PathVariable Long codigo) {
        service.excluir(codigo);
        return ResponseEntity.noContent().build();
    }
}
