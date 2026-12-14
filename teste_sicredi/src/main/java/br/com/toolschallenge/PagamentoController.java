package br.com.toolschallenge;

import static br.com.toolschallenge.PagamentoModels.*;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/pagamentos")
class PagamentoController {
    private final PagamentoService service;
    PagamentoController(PagamentoService service) { this.service = service; }
    @PostMapping ResponseEntity<Resposta> pagar(@Valid @RequestBody Solicitacao solicitacao, UriComponentsBuilder uri) {
        Resposta resposta = service.pagar(solicitacao);
        URI location = uri.path("/pagamentos/{id}").buildAndExpand(resposta.transacao().id()).encode().toUri();
        return ResponseEntity.created(location).body(resposta);
    }
    @GetMapping List<Resposta> listar() { return service.listar(); }
    @GetMapping("/{id}") Resposta buscar(@PathVariable String id) { return service.buscar(id); }
    @PostMapping("/{id}/estorno") Resposta estornar(@PathVariable String id) { return service.estornar(id); }
}
@RestControllerAdvice
class TratadorErros {
    @ExceptionHandler(NaoEncontradoException.class) ResponseEntity<Map<String, Object>> naoEncontrado(NaoEncontradoException ex) { return erro(HttpStatus.NOT_FOUND, ex.getMessage()); }
    @ExceptionHandler(ConflitoException.class) ResponseEntity<Map<String, Object>> conflito(ConflitoException ex) { return erro(HttpStatus.CONFLICT, ex.getMessage()); }
    @ExceptionHandler(HttpMessageNotReadableException.class) ResponseEntity<Map<String, Object>> jsonInvalido() { return erro(HttpStatus.BAD_REQUEST, "JSON inválido ou campo com tipo/valor inválido"); }
    @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<Map<String, Object>> validacao(MethodArgumentNotValidException ex) {
        var detalhes = ex.getBindingResult().getFieldErrors().stream().map(e -> e.getField() + ": " + e.getDefaultMessage()).toList();
        return ResponseEntity.badRequest().body(Map.of("status", 400, "erro", "Dados inválidos", "detalhes", detalhes));
    }
    private ResponseEntity<Map<String, Object>> erro(HttpStatus status, String mensagem) { return ResponseEntity.status(status).body(Map.of("status", status.value(), "erro", mensagem)); }
}
