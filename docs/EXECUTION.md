<div align="center">

# 🍼 Guia de execução

### Coloque o Maternidade para funcionar com leveza

[![Docker Compose](https://img.shields.io/badge/Docker%20Compose-Stack%20completa-2496ED?style=for-the-badge&logo=docker&logoColor=white)](#-3-opção-a--stack-completa-com-docker-compose)
[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](#-1-pré-requisitos)
[![Node.js](https://img.shields.io/badge/Node.js-24.x-339933?style=for-the-badge&logo=nodedotjs&logoColor=white)](#-1-pré-requisitos)

</div>

## 📚 Sumário

- [✅ Pré-requisitos](#-1-pré-requisitos)
- [⚙️ Configuração do ambiente](#-2-configuração-do-ambiente)
- [🐳 Opção A — Docker Compose](#-3-opção-a--stack-completa-com-docker-compose)
- [⚡ Opção B — execução híbrida](#-4-opção-b--banco-no-docker-e-aplicações-no-host)
- [🔎 Validação rápida](#-5-validação-rápida)
- [🧯 Solução de problemas](#-6-solução-de-problemas)
- [⏹️ Encerramento](#-7-encerramento)

Este guia apresenta as formas suportadas de executar o Maternidade localmente. Os comandos partem da raiz do repositório.

## ✅ 1. Pré-requisitos

| Uso | Ferramenta | Versão |
| --- | --- | --- |
| Stack completa ou banco | Docker Desktop / Docker Engine | versão atual com Compose |
| API local | JDK | 21 ou superior |
| API local | Maven | 3.9 ou superior |
| Front-end local | Node.js | 24.x |
| Front-end local | npm | 10 ou superior |

## ⚙️ 2. Configuração do ambiente

Crie o arquivo `.env` a partir do modelo versionado:

```bash
cp .env.example .env
```

No Windows PowerShell:

```powershell
Copy-Item .env.example .env
```

O `.env` é ignorado pelo Git. Troque os valores de exemplo, principalmente `MYSQL_ROOT_PASSWORD`, `MYSQL_PASSWORD` e `JWT_SECRET`, antes de usar o ambiente fora de uma máquina de desenvolvimento.

| Variável | Uso | Padrão |
| --- | --- | --- |
| `MYSQL_PORT` | Porta do MySQL no host | `3306` |
| `MYSQL_DATABASE` | Nome do banco | `maternidade` |
| `MYSQL_USER` / `MYSQL_PASSWORD` | Credenciais da aplicação | definidas no `.env.example` |
| `BACKEND_PORT` | Porta publicada da API | `8080` |
| `FRONTEND_PORT` | Porta publicada do Vite | `5173` |
| `VITE_API_URL` | URL base consumida pelo front-end | `http://localhost:8080/api` |
| `CORS_ALLOWED_ORIGINS` | Origens permitidas pela API | `http://localhost:5173,http://127.0.0.1:5173` |
| `JWT_SECRET` | Chave usada para assinar tokens | definida no `.env.example` |
| `JWT_EXPIRATION_MS` | Validade do token em milissegundos | `86400000` |
| `SMTP_HOST` | Endereço do relay SMTP da Brevo | `smtp-relay.brevo.com` |
| `SMTP_PORT` | Porta SMTP | `587` (STARTTLS) |
| `BREVO_SMTP_LOGIN` | Login SMTP exibido nas configurações SMTP da Brevo | obrigatório para enviar e-mails |
| `BREVO_SMTP_KEY` | Chave SMTP gerada na Brevo (não é a API key nem a senha da conta) | obrigatório para enviar e-mails |
| `SMTP_SENDER_EMAIL` | Endereço remetente autorizado no servidor SMTP | obrigatório para enviar e-mails |
| `SMTP_SENDER_NAME` | Nome exibido como remetente | `Maternidade` |
| `SMTP_STARTTLS_ENABLE` | Habilita STARTTLS, normalmente usado na porta 587 | `true` |
| `SMTP_STARTTLS_REQUIRED` | Exige STARTTLS na conexão | `true` |
| `SMTP_SSL_ENABLE` | Habilita TLS implícito, normalmente usado na porta 465 | `false` |
| `FRONTEND_URL` | URL usada no link de confirmação | `http://localhost:5173` |
| `EMAIL_VERIFICATION_HASH_SECRET` | Chave para armazenar códigos protegidos | definida no `.env.example` |

Para enviar e-mails pelo relay da Brevo, configure `BREVO_SMTP_LOGIN` e `BREVO_SMTP_KEY` em **Settings > SMTP & API > SMTP** na Brevo, além do remetente autorizado. A API key da Brevo não autentica conexões SMTP; a SMTP key é uma credencial separada e não é a senha da sua conta. O padrão é `smtp-relay.brevo.com:587` com STARTTLS. Para usar a porta 465, configure `SMTP_SSL_ENABLE=true`, `SMTP_STARTTLS_ENABLE=false` e `SMTP_STARTTLS_REQUIRED=false`. Consulte a documentação da [Brevo para envio por SMTP](https://help.brevo.com/hc/en-us/articles/7924908994450-Send-transactional-emails-using-Brevo-SMTP) e [criação de SMTP keys](https://help.brevo.com/hc/en-us/articles/7959631848850-Create-and-manage-your-SMTP-keys). O código expira em 15 minutos; a solicitação de reenvio tem intervalo mínimo de 60 segundos.

O script `database/maternidade.sql` inicializa somente volumes novos. Em um banco existente, aplique a alteração de coluna e crie a tabela de verificação antes de atualizar a API:

```sql
ALTER TABLE usuario
    ADD COLUMN email_verificado BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE email_verificacao (
    id_verificacao BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL UNIQUE,
    codigo_hash CHAR(64) NOT NULL,
    expira_em DATETIME NOT NULL,
    tentativas INT NOT NULL DEFAULT 0,
    criada_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_email_verificacao_usuario
        FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario) ON DELETE CASCADE
) ENGINE=InnoDB;
```

## 🐳 3. Opção A — stack completa com Docker Compose

```bash
docker compose up --build
```

Serviços disponíveis:

| Serviço | Endereço |
| --- | --- |
| Front-end | <http://localhost:5173> |
| API | <http://localhost:8080> |
| MySQL | `localhost:3306` |

Para iniciar em segundo plano:

```bash
docker compose up --build -d
```

Para acompanhar os logs:

```bash
docker compose logs -f
```

O banco usa o volume `mysqldata`. O script SQL é executado pelo MySQL apenas na criação inicial do volume. Para recriar o banco em desenvolvimento:

```bash
docker compose down -v
docker compose up --build
```

> `docker compose down -v` remove os dados persistidos do volume. Use somente quando isso for intencional.

O arquivo `database/maternidade.sql` cria o schema completo quando o volume MySQL é inicializado pela primeira vez. A API usa `spring.jpa.hibernate.ddl-auto=validate`: ela valida as tabelas, mas não cria nem atualiza a estrutura do banco. O Flyway está disponível, mas desativado neste ambiente. Durante o desenvolvimento, integre mudanças de schema no arquivo SQL e recrie o volume para aplicá-las.

## ⚡ 4. Opção B — banco no Docker e aplicações no host

Esta opção é indicada para desenvolvimento diário, pois preserva o HMR do Vite e o reinício automático do Spring Boot DevTools.

### 4.1 Banco

Na raiz:

```bash
docker compose up mysql-db
```

O banco ficará disponível em `localhost:3306`.

### 4.2 API

Em outro terminal:

```bash
cd backend
mvn spring-boot:run
```

O projeto não versiona o Maven Wrapper. Caso ele seja adicionado futuramente, os comandos equivalentes serão `./mvnw spring-boot:run` no Linux/macOS e `.\mvnw spring-boot:run` no PowerShell.

### 4.3 Front-end

Em outro terminal:

```bash
cd frontend
npm ci
npm run dev
```

Abra <http://localhost:5173>.

## 🔎 5. Validação rápida

1. Confirme que o container `mysql-maternidade` está saudável com `docker compose ps`.
2. Confirme que a API iniciou sem erro de conexão com o banco.
3. Abra o front-end e faça um cadastro de usuário.
4. Faça login e valide as áreas protegidas de gestação, bebê, jornada e perfil.

## 🧯 6. Solução de problemas

### Porta já utilizada

Altere a variável correspondente no `.env` e reinicie o Compose. Se a API for executada fora do Docker, ajuste também a configuração do servidor e `VITE_API_URL`.

### Erro de conexão com o MySQL

Verifique o estado dos serviços:

```bash
docker compose ps
docker compose logs mysql-db
```

Em execução híbrida, a API deve usar `DB_HOST=localhost` e `MYSQL_PORT=3306`.

### Alterações no SQL não aparecem

O script inicial não é reaplicado em um volume existente. Para aplicar alterações feitas em `database/maternidade.sql`, recrie o volume com `docker compose down -v` e suba a stack novamente.

### Dependências do front-end inconsistentes

Remova `frontend/node_modules` e reinstale usando o lockfile:

```bash
cd frontend
npm ci
```

## ⏹️ 7. Encerramento

Use `Ctrl+C` para interromper processos executados no host. Para parar os containers sem remover dados:

```bash
docker compose stop
```

Para remover containers e o volume do banco:

```bash
docker compose down -v
```
