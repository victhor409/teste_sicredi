# ToolsChallenge

API REST de pagamentos em Java 21 e Spring Boot para o desafio Tools Java Challenge [B]. Os dados ficam em memória e são perdidos quando a aplicação é encerrada. Não há integração com banco ou adquirente: a autorização é simulada e aprova os pagamentos válidos.

## Executar

Pré-requisitos: JDK 21 e Maven 3.6.3 ou superior. Na pasta do projeto:

```bash
mvn test
mvn spring-boot:run
```

A API estará disponível em `http://localhost:8080`.

## Operações

| Método | Caminho | Descrição |
| --- | --- | --- |
| POST | `/pagamentos` | Cria pagamento; retorna 201 e cabeçalho Location. |
| GET | `/pagamentos` | Lista pagamentos; retorna 200 e uma lista, mesmo vazia. |
| GET | `/pagamentos/{id}` | Consulta por ID; retorna 200 ou 404. |
| POST | `/pagamentos/{id}/estorno` | Estorna pagamento autorizado; retorna 200, 404 ou 409. |

Exemplo de pagamento:

```bash
curl -X POST http://localhost:8080/pagamentos -H "Content-Type: application/json" -d '{"transacao":{"cartao":"4444********1234","id":"100023568900001","descricao":{"valor":"500.50","dataHora":"01/05/2021 18:30:00","estabelecimento":"PetShop Mundo cão"},"formaPagamento":{"tipo":"AVISTA","parcelas":"1"}}}'
```

A resposta mantém a estrutura da solicitação e acrescenta em `descricao` os campos `nsu`, `codigoAutorizacao` e `status`. Os códigos são UUIDs gerados pela simulação. O exemplo do PDF apresenta valores diferentes na solicitação e na resposta; a API preserva o valor recebido. Após o estorno, a consulta retorna `CANCELADO`.

## Regras e decisões

- O ID é fornecido pelo cliente e deve ser único; duplicatas retornam 409. A inserção e o estorno são atômicos no armazenamento em memória.
- O cartão deve chegar mascarado com quatro dígitos nas extremidades e pelo menos um asterisco no meio. Não envie dados reais.
- O valor deve ser positivo e ter no máximo duas casas decimais; a data deve ser válida no formato `dd/MM/yyyy HH:mm:ss`.
- Os tipos aceitos são `AVISTA`, `PARCELADO LOJA` e `PARCELADO EMISSOR`. À vista exige uma parcela; parcelado exige ao menos duas.
- O enunciado prevê os estados `AUTORIZADO` e `NEGADO`, mas não define critérios de recusa. Por isso o autorizador simulado sempre aprova dados válidos; a interface permite substituí-lo por outra implementação capaz de retornar `NEGADO`.
- Apenas pagamentos autorizados podem ser estornados. Um estorno repetido retorna 409. O estado `CANCELADO` segue o exemplo de resposta do PDF.
- JSON inválido ou dados inválidos retornam 400 com uma mensagem em JSON. IDs ausentes retornam 404.

A aplicação separa controlador HTTP, serviço, interface de autorização e repositório, permitindo trocar o autorizador e o armazenamento sem alterar o contrato HTTP. Os testes cobrem o fluxo principal, validação, conflitos e recursos inexistentes.
