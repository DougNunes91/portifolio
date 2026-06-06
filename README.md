# Portfolio Management — Gestão de Portfólio de Projetos

API REST para gerenciar o **portfólio de projetos** de uma empresa, cobrindo todo o
ciclo de vida do projeto (da análise de viabilidade à finalização), incluindo
**equipe, orçamento, risco e status**.

---

## Sumário

- [Stack](#stack)
- [Arquitetura](#arquitetura)
- [Como executar](#como-executar)
- [Autenticação](#autenticação)
- [Documentação (Swagger/OpenAPI)](#documentação-swaggeropenapi)
- [Testes e cobertura](#testes-e-cobertura)
- [Regras de negócio e onde estão implementadas](#regras-de-negócio-e-onde-estão-implementadas)
- [Principais endpoints](#principais-endpoints)
- [Decisões de projeto](#decisões-de-projeto)

---

## Stack

| Item | Tecnologia |
|------|------------|
| Linguagem | Java 17 |
| Framework | Spring Boot 3.3.5 (Spring MVC) |
| Persistência | Spring Data JPA + Hibernate |
| Banco de dados | PostgreSQL (produção) / H2 (testes) |
| Segurança | Spring Security (HTTP Basic, usuários em memória) |
| Documentação | springdoc-openapi (Swagger UI) |
| Testes | JUnit 5, Mockito, AssertJ, Spring Boot Test |
| Cobertura | JaCoCo |
| Build | Maven (wrapper incluído — `mvnw`) |

> Não é necessário ter o Maven instalado: use o wrapper `./mvnw` (Linux/Mac) ou `mvnw.cmd` (Windows).

---

## Arquitetura

Projeto em camadas (MVC), com responsabilidades bem separadas:

```
com.portfolio
├── controller        # Camada Web (REST) — recebe requisições e devolve DTOs
├── service           # Regras de negócio (interfaces) ...
│   ├── impl          #   ... e suas implementações
│   ├── risk          #   RiskCalculator — cálculo dinâmico de risco
│   └── status        #   StatusTransitionValidator — máquina de transição de status
├── repository        # Camada de persistência (Spring Data JPA) + Specifications (filtros)
├── domain
│   ├── entity        # Entidades JPA (Project, Member)
│   └── enums         # ProjectStatus, RiskLevel
├── dto               # Objetos de transferência (request / response / filter)
├── mapper            # Conversão entidade <-> DTO
├── client            # Porta + adaptador (RestClient) para a API externa de membros
├── mock              # Mock da API REST externa de membros (serviço "de terceiros")
├── config            # SecurityConfig, OpenApiConfig
└── exception         # Tratamento global de exceções + exceções de domínio
```

Fluxo típico: `Controller → Service → Repository`, com DTOs na borda e entidades no
núcleo. Nenhuma entidade JPA é exposta diretamente pela API.

---

## Como executar

### 1. Subir o PostgreSQL

Com Docker:

```bash
docker compose up -d
```

Isso cria o banco `portfolio` (usuário/senha `portfolio`/`portfolio`) na porta `5432`.
Se preferir um PostgreSQL próprio, ajuste as variáveis de ambiente abaixo.

### 2. Rodar a aplicação

```bash
# Linux / Mac
./mvnw spring-boot:run

# Windows
mvnw.cmd spring-boot:run
```

A aplicação sobe em `http://localhost:8080`. O schema é criado automaticamente
(`spring.jpa.hibernate.ddl-auto=update`).

### Configuração (variáveis de ambiente)

Todas têm valores padrão; sobrescreva conforme necessário:

| Variável | Padrão | Descrição |
|----------|--------|-----------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/portfolio` | URL do banco |
| `DB_USERNAME` | `portfolio` | Usuário do banco |
| `DB_PASSWORD` | `portfolio` | Senha do banco |
| `SERVER_PORT` | `8080` | Porta HTTP |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | `admin` / `admin123` | Usuário com perfil ADMIN |
| `USER_USERNAME` / `USER_PASSWORD` | `user` / `user123` | Usuário com perfil USER (leitura) |
| `MEMBER_API_BASE_URL` | `http://localhost:8080/mock-api` | Endereço da API externa de membros |

---

## Autenticação

Segurança básica via **HTTP Basic** com usuários em memória:

| Usuário | Senha | Perfil | Permissões |
|---------|-------|--------|------------|
| `admin` | `admin123` | ADMIN | Leitura e escrita em `/api/**` |
| `user`  | `user123`  | USER  | Apenas leitura (`GET`) em `/api/**` |

Rotas públicas: Swagger UI, `/v3/api-docs/**` e a API externa mockada (`/mock-api/**`).

---

## Documentação (Swagger/OpenAPI)

Com a aplicação no ar:

- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **OpenAPI JSON:** http://localhost:8080/v3/api-docs

Clique em **Authorize** no Swagger e informe as credenciais (ex.: `admin` / `admin123`).

---

## Testes e cobertura

```bash
# Roda os testes
./mvnw test

# Roda os testes + verifica a meta de cobertura das regras de negócio (>= 70%)
./mvnw verify
```

O relatório JaCoCo é gerado em `target/site/jacoco/index.html`.

A verificação de cobertura (`jacoco:check`) incide sobre as **regras de negócio**
(camadas de serviço e domínio), excluindo infraestrutura (config, DTOs, mappers,
controllers, mock e client). Cobertura atual das regras de negócio: **~87% de linhas /
~90% de branches** (classes de serviço entre 94% e 100%).

Tipos de teste:
- **Unitários (Mockito):** `RiskCalculator`, `StatusTransitionValidator`,
  `ProjectServiceImpl`, `MemberServiceImpl`, `ReportServiceImpl`.
- **Persistência (`@DataJpaTest` + H2):** consultas JPQL customizadas e Specifications de filtro.
- **Integração (`@SpringBootTest`):** round-trip real (HTTP) com a API externa mockada
  e verificação do contexto Spring.

---

## Regras de negócio e onde estão implementadas

### Projeto (CRUD completo)
Campos: nome, data de início, previsão de término, data real de término,
orçamento total (`BigDecimal`), descrição, gerente responsável (relacionamento com
`Member`) e status atual. — `domain/entity/Project.java`

### Classificação de risco (dinâmica, não persistida) — `service/risk/RiskCalculator.java`
- **Baixo:** orçamento ≤ R$ 100.000 **e** prazo ≤ 3 meses.
- **Médio:** orçamento entre R$ 100.001 e R$ 500.000 **ou** prazo entre 3 e 6 meses.
- **Alto:** orçamento > R$ 500.000 **ou** prazo > 6 meses.

A avaliação ocorre do maior para o menor risco. O prazo é comparado de forma exata
(`dataInício + 3/6 meses`), de modo que "3 meses e 1 dia" já conta como superior a 3 meses.

### Status fixos e sequência lógica — `service/status/StatusTransitionValidator.java`
`em análise → análise realizada → análise aprovada → iniciado → planejado → em andamento → encerrado`,
com `cancelado` aplicável a partir de qualquer status não terminal. **Não é permitido
pular etapas nem retroceder**; de um estado terminal (encerrado/cancelado) não há transição.

### Exclusão restrita — `service/impl/ProjectServiceImpl#delete`
Projetos em **iniciado**, **em andamento** ou **encerrado** não podem ser excluídos.

### Membros via API externa (mockada) — `client/`, `mock/`, `service/impl/MemberServiceImpl.java`
O cadastro de membros **não** é feito diretamente nesta aplicação: há uma API REST
externa (mockada) para criar/consultar membros (nome + atribuição). A aplicação a consome
via `RestMemberApiClient` (Spring `RestClient`). Ao referenciar um membro (gerente ou equipe),
ele é importado para uma cópia local que viabiliza os relacionamentos JPA.

### Alocação de membros — `service/impl/ProjectServiceImpl#allocateMembers`
- Apenas membros com atribuição **"funcionário"** podem ser alocados.
- **Máximo de 10** membros por projeto; o **mínimo de 1** é exigido para que o projeto
  possa ser *iniciado* (transição para o status `iniciado`).
- Um membro não pode estar alocado em **mais de 3 projetos** com status diferente de
  encerrado/cancelado simultaneamente.

### Relatório do portfólio — `service/impl/ReportServiceImpl.java`
- Quantidade de projetos por status;
- Total orçado por status;
- Média de duração dos projetos encerrados;
- Total de membros únicos alocados.

### Paginação e filtros — `controller/ProjectController#list`, `repository/spec/ProjectSpecifications.java`
Listagem paginada (`Pageable`) com filtros por nome, status, gerente, faixa de orçamento e período de início.

### Tratamento global de exceções — `exception/GlobalExceptionHandler.java`
Respostas de erro padronizadas (`ApiError`): 404 (não encontrado), 422 (regra de negócio),
400 (validação/entrada inválida), 502 (falha na API externa), 500 (inesperado).

---

## Principais endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| `POST` | `/api/projects` | Cria projeto (status inicial: *em análise*) |
| `GET` | `/api/projects/{id}` | Consulta projeto |
| `GET` | `/api/projects` | Lista projetos (filtros + paginação) |
| `PUT` | `/api/projects/{id}` | Atualiza projeto |
| `DELETE` | `/api/projects/{id}` | Exclui projeto (com restrições de status) |
| `PATCH` | `/api/projects/{id}/status` | Altera status (sequência validada) |
| `POST` | `/api/projects/{id}/members` | Aloca membros (funcionários) |
| `DELETE` | `/api/projects/{id}/members/{memberId}` | Remove membro alocado |
| `POST` | `/api/members` | Cria membro (encaminha p/ API externa) |
| `GET` | `/api/members` · `/api/members/{id}` | Lista/consulta membros |
| `GET` | `/api/reports/portfolio` | Relatório resumido do portfólio |
| `*` | `/mock-api/members/**` | **API externa mockada** de membros |

---

## Decisões de projeto

- **Risco não é persistido:** é derivado dinamicamente do orçamento e do prazo, conforme o requisito.
- **Cópia local de membros:** como o cadastro é externo, mas o requisito pede relacionamento
  JPA com a entidade membro, a aplicação importa/atualiza uma cópia local (`Member`) ao referenciar
  um membro. Assim, atende-se tanto "cadastro não direto" quanto os relacionamentos (gerente/equipe).
- **API externa embarcada (mock):** o `MockMemberController` simula um serviço de terceiros e é
  consumido por HTTP real (`RestClient`). Em produção, basta apontar `MEMBER_API_BASE_URL` para o
  serviço real e remover o pacote `mock`.
- **DTOs imutáveis:** `record`s do Java 17 para requests/responses; mapeamento explícito por
  componentes `@Component` (`mapper/`), mantendo as camadas desacopladas e os mappers sem regra de negócio.
- **`cancelado` a partir de qualquer estado não terminal:** considerou-se que um projeto já
  encerrado não é "cancelável" (estado terminal).
- **Mínimo de 1 membro:** o endpoint de alocação exige lista não vazia, a remoção não permite
  esvaziar a equipe e um projeto só pode ser **iniciado** com ao menos 1 membro alocado
  (validado na transição para o status `iniciado`).
- **Resolução de membros externos dentro da transação:** ao criar/atualizar/alocar, a consulta
  à API externa ocorre dentro da transação de persistência (simplicidade e consistência). Em
  produção, com a API externa real (latência de rede), o ideal é resolver os membros **antes**
  de abrir a transação, para não reter a conexão do pool durante as chamadas HTTP.
