package br.com.toolschallenge;

import com.fasterxml.jackson.annotation.JsonValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public final class PagamentoModels {
    private PagamentoModels() {}
    public enum Tipo {
        AVISTA("AVISTA"), PARCELADO_LOJA("PARCELADO LOJA"), PARCELADO_EMISSOR("PARCELADO EMISSOR");
        private final String value;
        Tipo(String value) { this.value = value; }
        @JsonValue public String value() { return value; }
        @JsonCreator public static Tipo from(String value) {
            for (Tipo tipo : values()) if (tipo.value.equals(value)) return tipo;
            throw new IllegalArgumentException("Tipo de pagamento inválido");
        }
    }
    public enum Status { AUTORIZADO, NEGADO, CANCELADO }
    public record Solicitacao(@NotNull @Valid TransacaoEntrada transacao) {}
    public record TransacaoEntrada(
        @NotBlank @Pattern(regexp="[0-9]{4}\\*+[0-9]{4}", message="deve estar mascarado, com quatro dígitos em cada extremidade") String cartao,
        @NotBlank @Size(max=100) String id,
        @NotNull @Valid DescricaoEntrada descricao,
        @NotNull @Valid FormaPagamento formaPagamento) {}
    public record DescricaoEntrada(
        @NotNull @DecimalMin(value="0.00", inclusive=false) @Digits(integer=13, fraction=2) BigDecimal valor,
        @NotBlank String dataHora,
        @NotBlank @Size(max=200) String estabelecimento) {
        @AssertTrue(message="deve seguir o formato dd/MM/yyyy HH:mm:ss e ser uma data válida")
        public boolean isDataHoraValida() {
            if (dataHora == null || dataHora.isBlank()) return true;
            try { LocalDateTime.parse(dataHora, DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)); return true; }
            catch (DateTimeParseException ex) { return false; }
        }
    }
    public record FormaPagamento(@NotNull Tipo tipo, @NotNull @Min(1) Integer parcelas) {
        @AssertTrue(message="AVISTA exige uma parcela; pagamentos parcelados exigem pelo menos duas")
        public boolean isParcelamentoValido() {
            return tipo == null || parcelas == null || (tipo == Tipo.AVISTA ? parcelas == 1 : parcelas >= 2);
        }
    }
    public record Resposta(Transacao transacao) {}
    public record Transacao(String cartao, String id, Descricao descricao, FormaPagamento formaPagamento) {}
    public record Descricao(String valor, String dataHora, String estabelecimento, String nsu, String codigoAutorizacao, Status status) {}
}
