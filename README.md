# EduLib API

Web Service RESTful da biblioteca universitária **EduLib**: consulta do acervo de livros,
controle de empréstimos e registro de devoluções com cálculo de multa.

Projeto extraclasse da disciplina **Computação em Nuvem e Arquitetura Orientada a Serviços (SOA)**,
Bacharelado em Ciência da Computação, IFPA Campus Ananindeua.
Domínio de negócio: **Domínio 4 — Educação & Biblioteca**.

## Equipe

| Nome | GitHub |
|---|---|
| Bradsson Santos | [@brad38](https://github.com/brad38) |
| Cauan Friaes | [@CFriaes](https://github.com/CFriaes) |
| Eliel Monteiro | [@ElielDev01](https://github.com/ElielDev01) |
| Gabriel Aian | [@Gabriel-Aian](https://github.com/Gabriel-Aian) |
| João Guilherme | [@Joaogui2004](https://github.com/Joaogui2004) |

## Tecnologias

| Ferramenta | Versão |
|---|---|
| Java (JDK) | 17 |
| Spring Boot | 4.1.2 |
| Maven (via Maven Wrapper) | 3.10.0 |
| Spring Data JPA (Hibernate) | gerenciada pelo Spring Boot |
| Banco de dados H2 | gerenciada pelo Spring Boot |
| Flyway (migrations) | gerenciada pelo Spring Boot |
| springdoc-openapi (Swagger UI) | 3.2.0 |

## Requisitos

- **JDK 17 ou superior** instalado (confira com `java -version`)
- **Git**

Não é preciso instalar o Maven: o projeto usa o Maven Wrapper (`mvnw` / `mvnw.cmd`),
que baixa a versão correta automaticamente.

## Como executar

```bash
git clone https://github.com/CFriaes/EquipeFLOW-EduLib.git
cd EquipeFLOW-EduLib
```

Antes de executar, siga a seção **Configuração local da autenticação** abaixo para criar seu `.env`.

Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

Linux / macOS:

```bash
./mvnw spring-boot:run
```

A primeira execução demora mais, porque o Maven baixa as dependências.

## Como executar com Docker

Na raiz do repositório, com o Docker em modo de containers Linux, crie e preencha o
arquivo `.env` conforme a seção **Variáveis de ambiente**. O Docker recebe as variáveis
de autenticação no momento da execução, por meio de `--env-file .env`.

```powershell
docker build -t edulib:marco2-final .
docker volume create edulib-marco2-final-data
docker run -d --name edulib-marco2-final --memory=512m -p 127.0.0.1:8080:8081 --env-file .env -e PORT=8081 -v edulib-marco2-final-data:/app/data edulib:marco2-final
docker ps --filter name=edulib-marco2-final
docker logs edulib-marco2-final
```

A publicação fica restrita ao endereço local `127.0.0.1:8080`. A variável `PORT`
define a porta interna como `8081` neste exemplo. Sem essa variável, a API usa `8080`.
O volume guarda o banco H2 em arquivo e o Flyway aplica as migrations. O console H2
fica desativado na imagem.

### Validação local do Marco 2

No PowerShell, consulte o healthcheck e tente acessar o acervo sem enviar um token:

```powershell
curl.exe -i http://127.0.0.1:8080/api/v1/health
curl.exe -i http://127.0.0.1:8080/api/v1/livros
```

No Swagger UI em `http://127.0.0.1:8080/docs`, execute
`POST /api/v1/auth/login` com uma das credenciais do `.env`. Em **Authorize**, cole
apenas o valor de `access_token`. Execute `GET /api/v1/livros` com o parâmetro
`busca` preenchido.

| Verificação | Resultado observado | Evidência |
|---|---|---|
| `GET /api/v1/health` | HTTP 200, com `status: ONLINE` | [Healthcheck](docs/evidencias/marco2-docker/01-health-200.png) |
| `GET /api/v1/livros` sem JWT | HTTP 401, com `NAO_AUTORIZADO` | [Consulta sem token](docs/evidencias/marco2-docker/02-livros-sem-token-401.png) |
| `POST /api/v1/auth/login` | HTTP 200, com emissão de JWT | [Login](docs/evidencias/marco2-docker/03-login-200.png) |
| `GET /api/v1/livros?busca=Sistemas%20Distribu%C3%ADdos` com JWT | HTTP 200, com `[]` para o filtro aplicado | [Consulta autenticada](docs/evidencias/marco2-docker/04-livros-autenticado-200.png) |
| Build e execução | Imagem `edulib:marco2-final` criada e container em estado `Up` | [Build e container](docs/evidencias/marco2-docker/05-docker-build-container.png) |

O print do build mostra a criação da imagem e o container em execução. A
[evidência de inicialização](docs/evidencias/marco2-docker/06-inicializacao-spring-boot.png)
mostra o Tomcat na porta interna `8081` e a mensagem de que a EduLib iniciou em
`8.685` segundos.

Remova o container de teste com `docker rm -f edulib-marco2-final`. O volume fica
disponível para a próxima execução.

## Endereços

| O quê | URL |
|---|---|
| API | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/docs |
| Especificação OpenAPI (JSON) | http://localhost:8080/v3/api-docs |
| Console do H2 | Bloqueado pela configuração de segurança |

O console H2 não está liberado por padrão na cadeia de segurança; não o exponha em produção.

## Endpoints

| Verbo | Rota | Descrição | Sucesso |
|---|---|---|---|
| POST | /api/v1/auth/login | Autentica e emite JWT | 200 |
| GET | `/api/v1/livros?busca=` | Busca livros no acervo (`busca` é opcional) | 200 |
| POST | `/api/v1/emprestimos` | Realiza um empréstimo | 201 |
| GET | `/api/v1/emprestimos/aluno/{matricula}` | Lista os empréstimos de um aluno | 200 |
| PUT | `/api/v1/emprestimos/{id_emprestimo}/devolucao` | Registra a devolução | 200 |

## Regras de negócio

- Cada empréstimo concede **14 dias** de prazo para devolução.
- Devolução após o prazo gera multa de **R$ 2,50 por dia de atraso**.
- Não é permitido emprestar livro sem exemplares disponíveis.

## Formato de erro

Toda resposta de erro (4xx/5xx) segue o mesmo formato:

```json
{
  "codigo_erro": "RECURSO_NAO_ENCONTRADO",
  "mensagem": "Livro não encontrado.",
  "timestamp": "2026-11-18T14:30:00Z"
}
```

## Variáveis de ambiente

As cinco variáveis de autenticação são obrigatórias tanto na execução local quanto
no Docker. As opções de banco de dados e porta têm valores padrão. Para sobrescrevê-las
no Docker, inclua as variáveis no `.env` passado com `--env-file` ou use `-e` em
`docker run`. Os arquivos `.env*` ficam fora do contexto do build.

### Configuração local da autenticação

1. Copie o modelo: `Copy-Item .env.example .env` (PowerShell) ou `cp .env.example .env` (Linux/macOS).
2. Gere uma chave aleatória de 32 bytes em Base64. No PowerShell:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
```

No Linux/macOS: `openssl rand -base64 32`.

3. Preencha o arquivo `.env` com a chave e senhas fortes, distintas. Não use aspas.
4. Execute a aplicação a partir da raiz do projeto. Com o Maven Wrapper, o Spring
   importa o arquivo local. Com o Docker, passe `--env-file .env` em `docker run`.
5. No Render, configure as mesmas variáveis no painel Environment, com segredos próprios de produção.

| Variável obrigatória | Finalidade |
|---|---|
| JWT_SECRET | Chave HS256 em Base64 (mínimo de 32 bytes antes da codificação) |
| EDULIB_ALUNO_MATRICULA | Usuário de demonstração do aluno; use uma matrícula cadastrada para empréstimos |
| EDULIB_ALUNO_SENHA | Senha do aluno |
| EDULIB_BIBLIOTECARIO_USUARIO | Usuário de demonstração do bibliotecário |
| EDULIB_BIBLIOTECARIO_SENHA | Senha do bibliotecário |

O arquivo `.env` é privado e ignorado pelo Git. Envie apenas `.env.example`.
Cada desenvolvedor pode usar uma chave diferente. Tokens de uma instância não funcionam em outra com chave diferente.
As credenciais de demonstração são carregadas em memória e as senhas são protegidas com BCrypt.
A autenticação não substitui as verificações de autorização por objeto (BOLA).

### Login e token

POST `/api/v1/auth/login`, com Content-Type application/json:

```json
{"usuario":"2026001","senha":"SUA_SENHA_LOCAL"}
```

A resposta 200 contém `access_token`, `token_type` e `expires_in` (900 segundos).
Envie `Authorization: Bearer <token>` nas rotas de negócio.
Sem token, com token inválido ou expirado, a API retorna 401 em JSON.
No Swagger (/docs), execute o login e cole apenas o token no botão Authorize.

### Banco de dados

| Variável | Para que serve | Valor padrão |
|---|---|---|
| `PORT` | Porta HTTP da aplicação | `8080` |
| `DB_URL` | Endereço (JDBC) do banco de dados | `jdbc:h2:file:./data/edulib` |
| `DB_USER` | Usuário do banco | `sa` |
| `DB_PASSWORD` | Senha do banco | (vazia) |
| `DDL_AUTO` | Como o Hibernate trata as tabelas | `validate` |

## Banco de dados

- Localmente, o H2 grava os dados na pasta `data/`, na raiz do projeto. Essa pasta está no
  `.gitignore`. Para começar com o banco vazio, pare a API e apague a pasta `data/`.
- As alterações de estrutura do banco são versionadas com **Flyway**, em
  `src/main/resources/db/migration`. Cada arquivo segue o padrão `V<número>__<descricao>.sql`
  (por exemplo `V2__adiciona_coluna_isbn.sql`).
- **Nunca edite uma migration que já foi aplicada.** Para mudar algo, crie uma nova, com o
  número seguinte.

## Testes

- **Postman:** importe `EduLib-API-Collection.postman_collection.json`. Crie e selecione um ambiente local com `edulibUsuario` e `edulibSenha` (use as credenciais do bibliotecário para a coleção completa). Marque a senha como sensível e não compartilhe valores. O login grava `edulibToken` nesse ambiente. Execute a coleção
  com o Collection Runner, na ordem.
- Os testes de autenticação não exigem o .env: usam credenciais fictícias e banco H2 em memória. A coleção de negócio exige dados de teste cadastrados e não deve ser executada em produção.
- **Testes automatizados:** `.\mvnw.cmd test` (Windows) ou `./mvnw test` (Linux/macOS).

## Documentação complementar

- [Guia de erros padronizados e Swagger](docs/GUIA-ERROS-E-SWAGGER.md)
