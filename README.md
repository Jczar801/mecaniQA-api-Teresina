# MecâniQA API - Teresina

API REST em Java 21, Spring Boot 3.5.5 e Gradle. A OAT 2 evolui o CRUD de peças e serviços da OAT 1 com ordens de serviço e pedidos de peças; a OAT 3 substitui a persistência em memória por JDBC puro sobre MySQL; e a **OAT 4 migra a persistência para Spring Data JPA/Hibernate**, com injeção de dependências pelo container do Spring, camada de Services transacional e tratamento global de exceções. Toda a migração da OAT 4 foi conduzida com IA Generativa (ver [documentacao/oat4-migracao-ia.md](documentacao/oat4-migracao-ia.md)).

## Banco de dados

O banco oficial continua sendo o **MySQL**, agora acessado por **Spring Data JPA / Hibernate**. A conexão é configurada em `src/main/resources/application.properties` (`spring.datasource.url`, `spring.datasource.username`, `spring.datasource.password`). A URL usa `createDatabaseIfNotExist=true` e `spring.jpa.hibernate.ddl-auto=update`, então basta ter o MySQL no ar: o banco `mecaniqa` e as tabelas são criados automaticamente. O `script_mecaniqa.sql` continua válido e gera exatamente o mesmo schema mapeado pelas entidades, caso a equipe prefira criá-lo manualmente:

```powershell
mysql -h 127.0.0.1 -u root < script_mecaniqa.sql
```

## Execução e testes

É necessário um JDK 21 e o MySQL acessível com as credenciais do `application.properties`. Configure `JAVA_HOME` para esse JDK.

```powershell
.\gradlew.bat bootRun
.\gradlew.bat test
```

No Linux/macOS, use `./gradlew bootRun` e `./gradlew test`. URL base: `http://localhost:8080`.

## Arquitetura (OAT 4)

| Camada | Pacote | Annotation | Responsabilidade |
|---|---|---|---|
| Controller | `controller` | `@RestController` | Recebe e devolve DTOs; só conversa com Services; sem `try/catch` |
| Service | `service` | `@Service`, `@Transactional` | Regras de negócio, validações e controle transacional |
| Repository | `repository` | `@Repository` | Interfaces que estendem `JpaRepository<Entidade, Long>` |
| Mapper | `mapper` | `@Component` | Conversão Entidade ⇄ DTO |
| Entidade | `model` | `@Entity`, `@Table`, `@Id`, `@Column`... | Mapeamento objeto-relacional |
| Exceções | `exception` | `@RestControllerAdvice`, `@ExceptionHandler` | `GlobalExceptionHandler` com payload JSON padronizado |

Todas as dependências são injetadas **via construtor** pelo container IoC do Spring. Não existem mais Singletons manuais (`getInstance()`), instâncias criadas com `new ...Repository()`/`new ...Service()`, conexões manuais (`Connection`, `PreparedStatement`, `ResultSet`), Mappers de `ResultSet` nem a classe `RepositorioJdbcBase`.

Mapeamento dos relacionamentos:

- `PedidoPecas` 1—N `ItemPedido` (`@OneToMany(mappedBy = "pedido", cascade = ALL, orphanRemoval = true)`).
- `ItemPedido` é a entidade associativa com chave composta (`@EmbeddedId ItemPedidoId` + `@MapsId`) para `pedido_codigo` e `peca_codigo`, e guarda a `quantidade`.
- `OrdemServico` N—N `Servico` (tabela `ordem_servico_servico`) e N—N `PedidoPecas` (tabela `ordem_servico_pedido_pecas`), via `@ManyToMany` + `@JoinTable`.
- `OrdemServico` continua sendo criada somente pelo Builder; o construtor sem argumentos é `protected` e existe apenas porque o JPA o exige.

A consulta manual da OAT 3 por código de barras virou o *derived query method* `PecaRepository.findByCodigoBarras`. Ao adicionar itens ou alterar o status de um pedido, o Service usa `@Lock(PESSIMISTIC_WRITE)` (`SELECT ... FOR UPDATE`), substituindo os blocos `synchronized` da OAT 3.

### Tratamento de erros

O `GlobalExceptionHandler` responde sempre com o mesmo JSON:

```json
{"timestamp":"2026-12-02T14:00:00.000","status":404,"erro":"Not Found","mensagem":"Peça não encontrada","caminho":"/api/pecas/99"}
```

| Exceção | Status |
|---|---|
| `RecursoNaoEncontradoException` | 404 |
| `RequisicaoInvalidaException`, JSON malformado, enum inválido, parâmetro de rota inválido | 400 |
| `DataIntegrityViolationException` (ex.: excluir peça já usada em um pedido) | 409 |
| `ErroAcessoDadosException`, falhas de acesso ao banco | 500 |

## Endpoints

| Recurso | Método e rota | Resultado |
|---|---|---|
| Peças | `POST /api/pecas` | Cadastro, 201 |
| Peças | `GET /api/pecas` | Lista, 200 |
| Peças | `GET /api/pecas/{codigo}` | Consulta, 200/404 |
| Peças | `PUT /api/pecas/{codigo}` | Atualização, 200/404 |
| Peças | `DELETE /api/pecas/{codigo}` | Exclusão, 204/404 |
| Serviços | `POST /api/servicos` | Cadastro, 201 |
| Serviços | `GET /api/servicos` | Lista, 200 |
| Serviços | `GET /api/servicos/{codigo}` | Consulta, 200/404 |
| Serviços | `PUT /api/servicos/{codigo}` | Atualização, 200/404 |
| Serviços | `DELETE /api/servicos/{codigo}` | Exclusão, 204/404 |
| US01 | `POST /api/ordens-servico` | Cria OS, 201 |
| US02 | `PATCH /api/ordens-servico/{codigo}/status` | Altera status da OS, 200 |
| US03 | `POST /api/pedidos-pecas` | Cria pedido, 201 |
| US04 | `POST /api/pedidos-pecas/{codigo}/itens` | Adiciona peça e quantidade, 200 |
| US05 | `PATCH /api/pedidos-pecas/{codigo}/status` | Altera status do pedido, 200 |

Entradas inválidas retornam 400; referências a peças, serviços, pedidos ou ordens inexistentes retornam 404. Quantidades devem ser inteiras positivas. A repetição de uma peça soma sua quantidade no mesmo item; soma acima do limite de `Integer` retorna 400 sem alterar o pedido. A criação com itens só é salva após validar todos eles.

## Exemplo completo

Substitua os códigos de exemplo pelos retornados nos cadastros. A coleção `postman/MecaniQA_API_OAT2.postman_collection.json` automatiza essa sequência e armazena os códigos recebidos em variáveis.

1. `POST /api/pecas`

```json
{"codigoBarras":"7891234567890","fornecedorMarca":"Bosch","quantidadeEstoque":10,"precoCusto":50,"precoVenda":80,"tamanho":"M","cor":"Preto","categoria":"MOTOR"}
```

Categorias disponíveis: `MOTOR`, `SUSPENSAO`, `FREIOS`, `ELETRICA`, `ACESSORIOS`.

2. `POST /api/servicos`

```json
{"nome":"Revisão","tempoEstimadoMinutos":60,"custoTabelado":150}
```

3. `POST /api/pedidos-pecas`

```json
{"itens":[{"codigoPeca":1,"quantidade":2}]}
```

Também é possível enviar `{}` para iniciar um pedido vazio. O status inicial é `ORCANDO`.

4. `POST /api/pedidos-pecas/1/itens`

```json
{"codigoPeca":1,"quantidade":3}
```

5. `PATCH /api/pedidos-pecas/1/status`

```json
{"status":"PAGO_FATURADO"}
```

6. `POST /api/ordens-servico`

```json
{"descricao":"Revisão do veículo","codigosServicos":[1],"codigosPedidosPecas":[1]}
```

Descrição e associações são opcionais, pois o enunciado não define campos obrigatórios de cliente/veículo. O Builder inicia a OS em `ABERTO`, registra datas e reúne os serviços e pedidos informados. Códigos repetidos nas listas de associações são tratados como uma associação única. Peças são vinculadas à OS por meio dos pedidos e seus itens.

7. `PATCH /api/ordens-servico/1/status`

```json
{"status":"EM_EXECUCAO"}
```

| OS | Pedido de peças |
|---|---|
| `ABERTO` (Aberto) | `ORCANDO` (Orçando) |
| `PENDENTE_DE_PAGAMENTO` (Pendente de Pagamento) | `PENDENTE_DE_PAGAMENTO` (Pendente de Pagamento) |
| `PAGO` (Pago) | `PAGO_FATURADO` (Pago/Faturado) |
| `EM_EXECUCAO` (Em Execução) | `ENTREGUE` (Entregue) |
| `EXECUTADO` (Executado) | |

Qualquer status do respectivo enum pode ser selecionado: o enunciado não determina uma sequência de transições. A adição de itens não movimenta estoque nem processa pagamentos, operações não solicitadas nesta OAT.

## DTOs, mappers e modelo

Os mappers são beans `@Component` injetados nos Services.

Todos os corpos de entrada e saída dos controllers são DTOs. `PecaMapper` e `ServicoMapper` convertem os cadastros existentes nos dois sentidos. Código e datas desses DTOs são somente de leitura no JSON e são gerados/controlados pelo servidor.

`CriarOrdemServicoDTO` e `CriarPedidoPecasDTO` recebem dados de criação; DTOs específicos recebem itens e alterações de status. `OrdemServicoDTO`, `PedidoPecasDTO` e `ItemPedidoDTO` representam as respostas. Os mappers fazem as conversões, inclusive as associações, sem expor entidades nos objetos aninhados; por isso as entidades JPA nunca são serializadas diretamente e não há risco de loop infinito no JSON.

`ItemPedido` é a entidade associativa: referencia um `PedidoPecas`, uma `Peca` e a quantidade. O DTO omite a referência de volta ao pedido, evitando recursão no JSON. `OrdemServico.Builder` é a única forma de construir uma OS; cria instâncias independentes e copia suas listas de associações.

## Documentação e entrega

- [Diagrama de classes atualizado](documentacao/diagrama-classes.md): entidades, enums, DTOs, mappers, controllers, Singletons e Builder.
- [Diagrama de atividade](documentacao/diagrama-atividade.md): lógica do controller de `PATCH /api/ordens-servico/{codigo}/status`.
- Apresentação: [`mecaniQA_api_oat2_Teresina.pdf`](../mecaniQA_api_oat2_Teresina.pdf), no modelo indicado no enunciado.
- Testes: `Oat2IntegrationTest.java` cobre US01-US05, status, associações, erros, proteção de metadados, Builder e regressão do CRUD. `QaCamposInternosTest.java` garante que o payload mínimo não quebra a API. `Oat3IntegracaoFinalTest.java` executa o fluxo completo pela API e confere direto nas tabelas do MySQL que os dados e os relacionamentos foram gravados, além do 409 ao excluir peça vinculada. `Oat4MigracaoJpaTest.java` verifica os requisitos da OAT 4: conexão pelo `DataSource` do Spring, entidades `@Entity` com construtor padrão, repositórios `JpaRepository`, beans anotados sem Singleton manual, Controllers dependendo só de Services e o payload padronizado de erro.
- Migração com IA: [documentacao/oat4-migracao-ia.md](documentacao/oat4-migracao-ia.md) registra os prompts usados, a revisão crítica e a sequência de testes cURL.

A entrega avaliada deve estar na branch `main` deste repositório. Na OAT 4 a entrega é apenas o código-fonte, sem apresentação.
