package com.mecaniqa.api.controller;

import com.mecaniqa.api.dto.ServicoDTO;
import com.mecaniqa.api.service.ServicoService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/servicos")
public class ServicoController {
    private final ServicoService service;

    public ServicoController(ServicoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ServicoDTO> criar(@RequestBody ServicoDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @GetMapping
    public List<ServicoDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{codigo}")
    public ServicoDTO buscar(@PathVariable Long codigo) {
        return service.buscar(codigo);
    }

    @PutMapping("/{codigo}")
    public ServicoDTO atualizar(@PathVariable Long codigo, @RequestBody ServicoDTO dto) {
        return service.atualizar(codigo, dto);
    }

    @DeleteMapping("/{codigo}")
    public ResponseEntity<Void> excluir(@PathVariable Long codigo) {
        service.excluir(codigo);
        return ResponseEntity.noContent().build();
    }
}
