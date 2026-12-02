# OAT 4 — Migração da persistência JDBC para Spring Data JPA com IA Generativa

Toda a migração desta OAT foi conduzida com IA Generativa (Claude), seguindo o roteiro incremental sugerido no enunciado: dar contexto do projeto da OAT 3, migrar uma camada por vez, revisar criticamente o resultado e testar no MySQL. Este documento registra os prompts usados em cada etapa, o que a IA produziu e o que foi conferido na revisão.

## Ponto de partida (OAT 3)

- Spring Boot 3.5.5, Java 21, Gradle (Kotlin DSL), MySQL.
- Persistência com JDBC puro: `DatabaseConnection` (`DriverManager`), `RepositorioJdbcBase` (Template Method com `Connection`/`PreparedStatement`/`ResultSet`), quatro repositórios Singleton (`getInstance()`) e quatro Mappers de `ResultSet` (`*RowMapper`).
- Controllers acessando os repositórios diretamente, com `try/catch` de `ErroAcessoDadosException` em todos os métodos e blocos `synchronized`.
- Exceções customizadas: `RecursoNaoEncontradoException` e `ErroAcessoDadosException`.

## Etapa 1 — Contexto inicial e plano de migração (Dica 1)

**Prompt:**

> Atue como um arquiteto Java Sênior especialista em Spring Boot e Spring Data JPA. Estou migrando a API REST da MecâniQA, construída na etapa anterior com Spring Boot, MySQL, JDBC puro, queries SQL manuais, Mappers de ResultSet, interface Repository<T, ID> própria (no nosso caso, a classe abstrata `RepositorioJdbcBase<T>`) e tratamento manual de exceções com try/catch. Abaixo estão a estrutura de pastas do projeto, o `build.gradle.kts` e as entidades principais: [estrutura do projeto, build.gradle.kts, Peca, Servico, PedidoPecas, ItemPedido, OrdemServico]. Crie um plano passo a passo de migração para usar exclusivamente Spring Data JPA e gerenciamento de beans/estado com annotations do Spring Boot (@Entity, @Repository, @Service, @Component, @Transactional, @RestControllerAdvice), preservando todos os endpoints REST existentes.

**Plano gerado e seguido:**

1. Dependências e `application.properties`.
2. Entidades JPA a partir do `script_mecaniqa.sql` (mesmas tabelas e colunas).
3. Repositórios `JpaRepository` e remoção dos arquivos JDBC.
4. Criação da camada de Service (que não existia na OAT 3: a lógica estava nos Controllers), Mappers como `@Component` e injeção via construtor.
5. `GlobalExceptionHandler` e Controllers sem `try/catch`.
6. Revisão crítica, ajuste dos testes e validação no MySQL.

## Etapa 2 — Dependências e configuração (Dica 2)

**Prompt:**

> Com base no `build.gradle.kts` e no `application.properties` atuais do meu projeto da OAT 3: [arquivos]. Atualize as dependências para incluir `spring-boot-starter-data-jpa` mantendo o driver do MySQL, removendo configurações desnecessárias de JDBC manual. Configure também o `application.properties` com as propriedades recomendadas do JPA/Hibernate (datasource MySQL, ddl-auto=update, show-sql e format_sql).

**Resultado:**

- `build.gradle.kts`: `spring-boot-starter-data-jpa` adicionado; `mysql-connector-j` passou a `runtimeOnly`, com versão gerenciada pelo Spring Boot.
- `application.properties`: as chaves manuais `mecaniqa.db.*` (lidas pela antiga `DatabaseConnection`) foram trocadas por `spring.datasource.*`; adicionados `ddl-auto=update`, `show-sql`, `format_sql` e `open-in-view=false`.

**Revisão:** `open-in-view=false` foi mantido de propósito. Como as entidades são convertidas em DTO dentro das transações dos Services, nenhuma associação *lazy* é acessada na camada web.

## Etapa 3 — Mapeamento das entidades (Dica 3)

**Prompt:**

> Converta as classes de modelo abaixo (da OAT 3) em entidades JPA completas: [Peca, Servico, PedidoPecas, ItemPedido, OrdemServico e o DDL do `script_mecaniqa.sql`]. Requisitos: use @Entity, @Table, @Id, @GeneratedValue(strategy = GenerationType.IDENTITY) e @Column; mapeie corretamente todos os relacionamentos (@ManyToOne, @OneToMany, @ManyToMany, @JoinColumn) respeitando as chaves estrangeiras do nosso script SQL; garanta a existência de um construtor padrão protegido/público exigido pelo JPA; evite loops infinitos na serialização JSON. Atenção: `item_pedido` tem chave primária composta (pedido_codigo, peca_codigo) e `OrdemServico` só pode ser criada pelo Builder (padrão da OAT 2).

**Resultado:**

| Tabela | Entidade | Mapeamento |
|---|---|---|
| `peca` | `Peca` | `@Id IDENTITY`, `@Column` com os nomes snake_case, `@Enumerated(STRING)` para `categoria` |
| `servico` | `Servico` | idem |
| `pedido_pecas` | `PedidoPecas` | `@OneToMany(mappedBy = "pedido", cascade = ALL, orphanRemoval = true)` para os itens |
| `item_pedido` | `ItemPedido` + `ItemPedidoId` | `@EmbeddedId` com `@MapsId` nos dois `@ManyToOne` |
| `ordem_servico` + tabelas de junção | `OrdemServico` | `@ManyToMany` + `@JoinTable` para `ordem_servico_servico` e `ordem_servico_pedido_pecas` |

**Revisão crítica (ajustes feitos sobre a primeira resposta):**

- Os preços são `Double` no modelo e `DECIMAL(10,2)` no script: mantido `Double` para não mudar o contrato JSON, com `columnDefinition = "DECIMAL(10,2)"` para o schema gerado ser igual ao do script.
- O Hibernate 6 cria colunas `@Enumerated(STRING)` como `ENUM(...)` no MySQL. Foi forçado `VARCHAR(20)`/`VARCHAR(30)`, como no script, para não exigir `ALTER TABLE` ao acrescentar um status novo.
- `OrdemServico`: os campos deixaram de ser `final` (exigência do JPA), o construtor sem argumentos é `protected` e o do Builder continua `private`; os getters das listas devolvem visões somente leitura, preservando o comportamento testado na OAT 2.
- `data_cadastro`/`data_criacao` com `updatable = false`.
- Loop no JSON: as entidades nunca são serializadas, só os DTOs (o `ItemPedidoDTO` já não tinha referência ao pedido), então `@JsonIgnore` não foi necessário.

## Etapa 4 — Repositórios Spring Data JPA (Dica 4)

**Prompt:**

> Substitua a classe `RepositorioJdbcBase`, as implementações com JDBC manual e os Mappers de ResultSet abaixo por interfaces do Spring Data JPA: [PecaRepository, ServicoRepository, PedidoPecasRepository, OrdemServicoRepository, RepositorioJdbcBase, *RowMapper]. Requisitos: cada repositório deve ser uma interface anotada com @Repository estendendo JpaRepository<Entidade, Long>; converta qualquer consulta SQL customizada que existia no JDBC em derived query methods do Spring Data JPA (ou @Query com JPQL quando necessário); liste exatamente quais arquivos antigos de JDBC e ResultSet Mapper podem ser removidos com segurança.

**Resultado:**

- `PecaRepository`, `ServicoRepository`, `PedidoPecasRepository` e `OrdemServicoRepository` viraram interfaces `@Repository` que estendem `JpaRepository<Entidade, Long>`.
- `SELECT * FROM peca WHERE codigo_barras = ?` → `Optional<Peca> findByCodigoBarras(String)`.
- `ORDER BY codigo` das listagens → `findAll(Sort.by("codigo"))` no Service.
- Os `JOIN`s manuais para carregar itens, serviços e pedidos foram substituídos pelos relacionamentos JPA. Para uso fora de transação foi criado `findComItensByCodigo` com `@EntityGraph`.
- `buscarParaAtualizacao` (`@Query` JPQL + `@Lock(PESSIMISTIC_WRITE)`) substitui os blocos `synchronized` dos Controllers.

**Arquivos removidos:** `db/DatabaseConnection.java`, `repository/RepositorioJdbcBase.java`, `mapper/PecaRowMapper.java`, `mapper/ServicoRowMapper.java`, `mapper/PedidoPecasRowMapper.java`, `mapper/OrdemServicoRowMapper.java`, além da pasta `build/` que estava versionada por engano (já constava no `.gitignore`).

## Etapa 5 — Services, Mappers e injeção de dependências (Dica 5)

**Prompt:**

> Refatore as classes de Controller e Mappers de DTO abaixo para que todo o gerenciamento de estado e dependências seja feito exclusivamente pelo Spring Boot: [Controllers e Mappers]. Na OAT 3 não havia camada de Service: a regra de negócio está nos Controllers, então extraia-a para Services. Requisitos: remova qualquer uso de Singleton manual (getInstance()) ou instanciação direta com new para repositórios, services ou mappers; anote os Mappers de DTO com @Component, os serviços com @Service e os controladores com @RestController; utilize injeção de dependências via construtor em todas as camadas; adicione @Transactional nos métodos de Service que alteram o estado no banco de dados; Controllers devem se comunicar apenas com Services usando DTOs.

**Resultado:**

- `PecaService`, `ServicoService`, `PedidoPecasService` e `OrdemServicoService` com `@Service` e injeção via construtor; escrita em `@Transactional`, leitura em `@Transactional(readOnly = true)`.
- Os Mappers deixaram de ter métodos `static` e viraram beans `@Component`; o `OrdemServicoMapper` recebe `ServicoMapper` e `PedidoPecasMapper` por construtor.
- Os Controllers têm um único campo: o Service correspondente.

**Revisão crítica:**

- A criação de pedido com itens continua validando todos os itens antes de gravar; se um item falhar, a transação é desfeita.
- Somar uma quantidade acima de `Integer.MAX_VALUE` continua retornando 400 sem alterar o pedido, porque a validação acontece antes da mutação e a transação é revertida.
- Exclusão de peça ou serviço chama `flush()` para que uma violação de chave estrangeira apareça dentro do Service e seja convertida em 409 (antes virava 500).

## Etapa 6 — Tratamento global de exceções (Dica 6)

**Prompt:**

> Na OAT 3 tratávamos nossas exceções customizadas manualmente com try/catch nos Controllers. Com base nas classes de exceção e nos Controllers abaixo: [RecursoNaoEncontradoException, ErroAcessoDadosException, ErroRespostaDTO, PecaController, PedidoPecasController]. Crie uma classe GlobalExceptionHandler anotada com @RestControllerAdvice usando @ExceptionHandler para mapear cada exceção customizada para o Status HTTP correto (ex.: 404, 400, 409, 500) com um payload JSON padronizado, e limpe os blocos try/catch redundantes dos Controllers. Os `ResponseStatusException` usados para 400/404 também devem virar exceções customizadas.

**Resultado:**

- Nova exceção `RequisicaoInvalidaException` (400); `ResponseStatusException` deixou de ser usada.
- `GlobalExceptionHandler` (`@RestControllerAdvice`) estende `ResponseEntityExceptionHandler`. Assim os erros do próprio Spring MVC (JSON malformado, enum inválido, corpo ausente, rota inexistente) mantêm o status correto e também usam o payload padronizado.
- `ErroRespostaDTO` passou a ter `timestamp`, `status`, `erro`, `mensagem` e `caminho`.
- Nenhum Controller tem mais `try/catch`.

## Etapa 7 — Revisão crítica e testes pós-migração (Dica 7)

**Prompt:**

> Revise o projeto migrado para identificar possíveis erros comuns em migrações de JDBC para Spring Data JPA (como LazyInitializationException, problemas de cascade, incompatibilidade entre tipos do MySQL e entidades, ou endpoints que mudaram de contrato). Gere também uma sequência de requisições cURL para eu testar todo o CRUD e validar que todos os endpoints continuam funcionando corretamente.

**Pontos verificados:**

| Risco | Situação |
|---|---|
| `LazyInitializationException` | DTOs montados dentro de transações; `open-in-view=false`; `@EntityGraph` para leitura fora de transação nos testes |
| Cascade | Só `PedidoPecas → ItemPedido` tem cascade (`ALL` + `orphanRemoval`). `@ManyToMany` da OS não propaga remoção para serviços e pedidos |
| Tipos MySQL × entidades | `DECIMAL(10,2)`, `VARCHAR` para enums e `DATETIME(6)` (datas truncadas em microssegundos) conferem com o script |
| Contrato dos endpoints | Mesmas rotas, verbos, status de sucesso e formato dos DTOs. Mudanças: respostas de erro agora sempre têm corpo JSON, e excluir um registro vinculado retorna 409 em vez de 500 |
| Concorrência | `SELECT ... FOR UPDATE` no pedido ao alterar itens ou status |

**Testes automatizados** (`./gradlew test`, com MySQL no ar):

- `Oat2IntegrationTest` e `QaCamposInternosTest`: regressão das OATs 1 e 2. Foram adaptados apenas os trechos que usavam `getInstance()`; agora os repositórios são injetados.
- `Oat3IntegracaoFinalTest`: fluxo completo pela API, conferindo as tabelas do MySQL com consultas nativas via `EntityManager`, e o novo 409.
- `Oat4MigracaoJpaTest`: requisitos da OAT 4 (DataSource do Spring, `@Entity` com construtor padrão, `JpaRepository`, annotations, ausência de `getInstance()`, Controllers dependendo só de Services e payload de erro padronizado).
- Removidos `Oat3PersistindoTest` e `Oat3TemplateMethodTest`, que testavam `DatabaseConnection` e `RepositorioJdbcBase`. O pool de conexões passou a ser do Spring (HikariCP).

**Sequência cURL** (bash; no PowerShell use `curl.exe` e escape as aspas):

```bash
BASE=http://localhost:8080

# Peças
curl -s -X POST $BASE/api/pecas -H "Content-Type: application/json" \
  -d '{"codigoBarras":"7891234567890","fornecedorMarca":"Bosch","quantidadeEstoque":10,"precoCusto":50,"precoVenda":80,"tamanho":"M","cor":"Preto","categoria":"MOTOR"}'
curl -s $BASE/api/pecas
curl -s $BASE/api/pecas/1
curl -s -X PUT $BASE/api/pecas/1 -H "Content-Type: application/json" \
  -d '{"codigoBarras":"7891234567890","fornecedorMarca":"Bosch","quantidadeEstoque":8,"precoCusto":50,"precoVenda":85,"tamanho":"M","cor":"Preto","categoria":"MOTOR"}'

# Serviços
curl -s -X POST $BASE/api/servicos -H "Content-Type: application/json" \
  -d '{"nome":"Revisão","tempoEstimadoMinutos":60,"custoTabelado":150}'
curl -s $BASE/api/servicos
curl -s -X PUT $BASE/api/servicos/1 -H "Content-Type: application/json" \
  -d '{"nome":"Revisão completa","tempoEstimadoMinutos":90,"custoTabelado":200}'

# Pedido de peças (US03, US04, US05)
curl -s -X POST $BASE/api/pedidos-pecas -H "Content-Type: application/json" -d '{"itens":[{"codigoPeca":1,"quantidade":2}]}'
curl -s -X POST $BASE/api/pedidos-pecas/1/itens -H "Content-Type: application/json" -d '{"codigoPeca":1,"quantidade":3}'
curl -s -X PATCH $BASE/api/pedidos-pecas/1/status -H "Content-Type: application/json" -d '{"status":"PAGO_FATURADO"}'

# Ordem de serviço (US01, US02)
curl -s -X POST $BASE/api/ordens-servico -H "Content-Type: application/json" \
  -d '{"descricao":"Revisão do veículo","codigosServicos":[1],"codigosPedidosPecas":[1]}'
curl -s -X PATCH $BASE/api/ordens-servico/1/status -H "Content-Type: application/json" -d '{"status":"EM_EXECUCAO"}'

# Erros padronizados
curl -s -i $BASE/api/pecas/99999                                  # 404
curl -s -i -X POST $BASE/api/pecas -H "Content-Type: application/json" -d '{}'   # 400 (categoria obrigatória)
curl -s -i -X PATCH $BASE/api/pedidos-pecas/1/status -H "Content-Type: application/json" -d '{"status":"INVALIDO"}'  # 400
curl -s -i -X DELETE $BASE/api/pecas/1                            # 409 (peça usada no pedido 1)

# Exclusão sem vínculo
curl -s -X POST $BASE/api/servicos -H "Content-Type: application/json" -d '{"nome":"Temporário"}'
curl -s -i -X DELETE $BASE/api/servicos/2                         # 204
curl -s -i $BASE/api/servicos/2                                   # 404
```

As coleções do Postman em `postman/` continuam válidas, porque as rotas e os corpos não mudaram.
