package br.com.toolschallenge;

import static br.com.toolschallenge.PagamentoModels.*;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;

interface PagamentoRepository {
    boolean inserir(Resposta pagamento);
    Resposta buscar(String id);
    List<Resposta> listar();
    Resposta cancelar(String id);
}
@Repository
class PagamentoEmMemoria implements PagamentoRepository {
    private final ConcurrentMap<String, Resposta> pagamentos = new ConcurrentHashMap<>();
    public boolean inserir(Resposta pagamento) { return pagamentos.putIfAbsent(pagamento.transacao().id(), pagamento) == null; }
    public Resposta buscar(String id) { return pagamentos.get(id); }
    public List<Resposta> listar() { return pagamentos.values().stream().sorted(java.util.Comparator.comparing(p -> p.transacao().id())).toList(); }
    public Resposta cancelar(String id) {
        Resposta resposta = pagamentos.computeIfPresent(id, (key, atual) -> {
            Transacao t = atual.transacao(); Descricao d = t.descricao();
            if (d.status() != Status.AUTORIZADO) throw new ConflitoException("Somente pagamentos autorizados podem ser estornados");
            return new Resposta(new Transacao(t.cartao(), t.id(), new Descricao(d.valor(), d.dataHora(), d.estabelecimento(), d.nsu(), d.codigoAutorizacao(), Status.CANCELADO), t.formaPagamento()));
        });
        if (resposta == null) throw new NaoEncontradoException("Pagamento não encontrado");
        return resposta;
    }
}
interface AutorizadorPagamento { ResultadoAutorizacao autorizar(TransacaoEntrada transacao); }
record ResultadoAutorizacao(Status status, String nsu, String codigoAutorizacao) {}
@Service
class AutorizadorSimulado implements AutorizadorPagamento {
    public ResultadoAutorizacao autorizar(TransacaoEntrada transacao) {
        return new ResultadoAutorizacao(Status.AUTORIZADO, UUID.randomUUID().toString(), UUID.randomUUID().toString());
    }
}
@Service
class PagamentoService {
    private final PagamentoRepository repository;
    private final AutorizadorPagamento autorizador;
    PagamentoService(PagamentoRepository repository, AutorizadorPagamento autorizador) { this.repository = repository; this.autorizador = autorizador; }
    Resposta pagar(Solicitacao solicitacao) {
        TransacaoEntrada t = solicitacao.transacao(); DescricaoEntrada d = t.descricao();
        ResultadoAutorizacao resultado = autorizador.autorizar(t);
        Resposta resposta = new Resposta(new Transacao(t.cartao(), t.id(), new Descricao(d.valor().toPlainString(), d.dataHora(), d.estabelecimento(), resultado.nsu(), resultado.codigoAutorizacao(), resultado.status()), t.formaPagamento()));
        if (!repository.inserir(resposta)) throw new ConflitoException("Já existe pagamento com este ID");
        return resposta;
    }
    Resposta buscar(String id) { Resposta resposta = repository.buscar(id); if (resposta == null) throw new NaoEncontradoException("Pagamento não encontrado"); return resposta; }
    List<Resposta> listar() { return repository.listar(); }
    Resposta estornar(String id) { return repository.cancelar(id); }
}
class NaoEncontradoException extends RuntimeException { NaoEncontradoException(String message) { super(message); } }
class ConflitoException extends RuntimeException { ConflitoException(String message) { super(message); } }
