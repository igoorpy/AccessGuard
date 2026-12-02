# AccessGuard

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.3.2-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-6-6DB33F?style=flat-square&logo=springsecurity&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square&logo=postgresql&logoColor=white)
![Swagger](https://img.shields.io/badge/OpenAPI-Swagger_UI-85EA2D?style=flat-square&logo=swagger&logoColor=black)

Sistema corporativo de **IAM (Identity and Access Management)** desenvolvido em Java 21 e Spring Boot, com controle de acesso baseado em papéis (**RBAC**), proteção automática contra ataques de força bruta e trilha de auditoria imutável.

---

## Funcionalidades e Demonstração

### 1. Autenticação e Controle de Acesso (RBAC)
O sistema segrega permissões em três perfis (`ADMIN`, `AUDITOR` e `COLABORADOR`) tanto na interface Web (sessão stateful com proteção CSRF) quanto na API REST (stateless com tokens JWT).

![Demonstração de Login e RBAC](assets/01-login-rbac.gif)

---

### 2. Proteção contra Força Bruta e Gestão de Contas
Após **3 tentativas consecutivas** de senha incorreta, a conta é automaticamente bloqueada (`BLOQUEADO`), impedindo novas tentativas até que um administrador realize o desbloqueio no painel administrativo.

![Demonstração de Bloqueio e Desbloqueio](assets/02-forca-bruta-bloqueio.gif)

---

### 3. Trilha de Auditoria Imutável
Todos os eventos críticos de segurança (`LOGIN_SUCESSO`, `LOGIN_FALHA`, `CONTA_BLOQUEADA`, `CONTA_DESBLOQUEADA`, `USUARIO_INEXISTENTE` e ações administrativas) são gravados de forma assíncrona com endereço IP, User-Agent e data/hora.

![Demonstração da Auditoria de Acessos](assets/03-auditoria-logs.gif)

---

## Stack Tecnológica

| Camada | Tecnologia |
|--------|------------|
| Linguagem & Runtime | Java 21 |
| Framework | Spring Boot 3.3.2 |
| Segurança & Auth | Spring Security 6, JJWT 0.12.5, BCrypt, CSRF Protection |
| Persistência & Migração | Spring Data JPA, Hibernate 6, PostgreSQL (produção) / H2 (testes), Flyway |
| Interface Web | Thymeleaf, Bootstrap 5 (Enterprise Dark Theme) |
| Documentação API | Springdoc OpenAPI 2.6 (Swagger UI) |
| Testes Automatizados | JUnit 5, Spring Security Test, MockMvc |
| Infraestrutura & Build | Docker Compose, Maven Wrapper (`./mvnw`) |

---

## Fluxo de Bloqueio por Força Bruta

```mermaid
flowchart TD
    A[Tentativa de Login Web ou POST /api/auth/login] --> B{Usuário existe?}
    B -- Não --> C[Auditar USUARIO_INEXISTENTE]
    C --> D[Retornar 401 / Credenciais inválidas]
    B -- Sim --> E{Status == BLOQUEADO?}
    E -- Sim --> F[Lançar LockedException]
    F --> D
    E -- Não --> G{Senha válida?}
    G -- Não --> H[Incrementar tentativas_falha]
    H --> I{tentativas_falha >= 3?}
    I -- Sim --> J[Alterar Status para BLOQUEADO]
    J --> K[Auditar CONTA_BLOQUEADA]
    K --> D
    I -- Não --> L[Auditar LOGIN_FALHA]
    L --> D
    G -- Sim --> M[Zerar tentativas_falha = 0]
    M --> N[Atualizar ultimo_login_em]
    N --> O[Auditar LOGIN_SUCESSO via EventListener]
    O --> P[Criar Sessão Web / Gerar Token JWT]
    P --> Q[Acesso Liberado]
```

---

## Credenciais de Demonstração

Na primeira execução com banco vazio, o `DataInitializer` cria automaticamente os usuários padrão:

| Papel | E-mail | Senha | Permissões |
|-------|--------|-------|------------|
| **ADMIN** | `admin@accessguard.com` | `Admin@123` | Acesso total, gestão/desbloqueio de usuários e auditoria |
| **AUDITOR** | `auditor@accessguard.com` | `Auditor@123` | Dashboard, perfil próprio e consulta aos logs de auditoria |
| **COLABORADOR** | `colab@accessguard.com` | `Colab@123` | Dashboard e gerenciamento do próprio perfil e senha |

---

## Matriz de Endpoints e Rotas (RBAC)

### API REST (`/api/**`) — Autenticação via Bearer Token JWT

| Método | Endpoint | Papéis Permitidos | Descrição |
|--------|----------|-------------------|-----------|
| `POST` | `/api/auth/login` | Público | Autentica credenciais e retorna JWT |
| `POST` | `/api/auth/logout` | Autenticado | Encerra contexto de autenticação |
| `POST` | `/api/auth/validate` | Autenticado | Valida token ativo e retorna dados do usuário |
| `GET` | `/api/admin/usuarios` | `ADMIN` | Lista usuários paginada |
| `POST` | `/api/admin/usuarios` | `ADMIN` | Cria novo usuário |
| `GET` | `/api/admin/usuarios/{id}` | `ADMIN` | Busca usuário por ID |
| `PUT` | `/api/admin/usuarios/{id}` | `ADMIN` | Atualiza dados, papel ou status do usuário |
| `DELETE` | `/api/admin/usuarios/{id}` | `ADMIN` | Remove usuário |
| `POST` | `/api/admin/usuarios/{id}/desbloquear` | `ADMIN` | Desbloqueia conta e zera tentativas falhas |
| `GET` | `/api/auditoria` | `ADMIN`, `AUDITOR` | Consulta logs de auditoria paginados |
| `GET` | `/api/perfil` | Autenticado | Retorna dados do usuário autenticado |
| `PUT` | `/api/perfil` | Autenticado | Atualiza nome ou e-mail próprio |
| `PUT` | `/api/perfil/senha` | Autenticado | Altera a própria senha |

### Interface Web (Thymeleaf) — Sessão com Cookie HttpOnly

| Rota | Papéis Permitidos | Descrição |
|------|-------------------|-----------|
| `/login` | Público | Página de autenticação |
| `/logout` | Autenticado | Encerramento de sessão (POST com token CSRF) |
| `/dashboard` | Todos autenticados | Painel de resumo da conta |
| `/perfil` | Todos autenticados | Edição de perfil e alteração de senha |
| `/admin/usuarios` | `ADMIN` | Gestão e desbloqueio de usuários |
| `/auditoria` | `ADMIN`, `AUDITOR` | Consulta e filtragem da trilha de auditoria |

---

## Como Executar Localmente

### Pré-requisitos
- Java 21+
- Docker e Docker Compose

### 1. Subir o banco de dados PostgreSQL
```bash
docker compose up -d
```

### 2. Iniciar a aplicação
```bash
./mvnw spring-boot:run
```
- **Interface Web:** `http://localhost:8080`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`

### 3. Executar a suíte de testes automatizados
```bash
./mvnw clean test
```

---

## Estrutura do Projeto

```text
src/main/java/com/accessguard
├── api
│   ├── controller     # Controllers REST (/api/auth, /api/admin, /api/auditoria, /api/perfil)
│   └── dto            # Records de entrada e saída
├── auditoria
│   ├── AuditService / AuditServiceImpl
│   └── AuthenticationAuditListener  # Listener assíncrono (@Async)
├── config
│   ├── AsyncConfig              # Configuração de execução assíncrona
│   └── DataInitializer          # Carga inicial dos usuários padrão
├── domain
│   ├── auditoria    # EventoAuditoria, LogAcesso, LogAcessoRepository
│   ├── sessao       # Sessao, SessaoRepository
│   └── usuario      # Usuario, Role, StatusUsuario, UsuarioRepository
├── security
│   ├── AccessGuardUserDetails / UserDetailsService
│   ├── BruteForceAuthenticationProvider  # Provider customizado de bloqueio
│   ├── JwtUtil / JwtAuthenticationFilter
│   ├── SecurityConfig           # Cadeias de filtros independentes (API vs Web)
│   └── LoginSuccessHandler / LoginFailureHandler
└── web
    └── controllers    # Controllers Thymeleaf (Admin, Auditoria, Dashboard, Login, Perfil)
```

---

## Qualidade de Software (QA)

A documentação completa de Engenharia de Qualidade aplicada a este projeto — incluindo modelagem de testes **ISTQB CTFL v4.0** (Tabela de Decisão RBAC, Transição de Estados e Análise de Valor Limite), coleção **Postman + Newman CLI**, automação **Web E2E** e relatórios de defeitos — encontra-se no repositório complementar **`AccessGuard-QA-Portfolio`**.