# Ecommerce Platform (Base Reutilizavel)

Base inicial de uma plataforma de e-commerce reutilizavel para atender diferentes clientes com uma unica base de codigo.

## Objetivo

Construir um produto de e-commerce profissional, escalavel e de facil manutencao, com:

- Base unica de codigo.
- Instalacoes individuais por cliente na fase inicial.
- Evolucao futura para multi-tenant compartilhado, sem overengineering agora.

## Stack planejada

### Backend
- Java 21
- Spring Boot
- Spring Web
- Spring Data JPA
- Spring Security
- PostgreSQL
- Maven
- Hibernate
- Flyway
- Bean Validation
- JWT para tokens de acesso, refresh e revogacao
- JUnit + Mockito
- Swagger/OpenAPI

### Frontend
- React
- TypeScript
- Tailwind CSS
- React Router

## Arquitetura

Monolito modular, organizado por dominios de negocio.

Modulos previstos:

- `store`
- `user`
- `security`
- `customer`
- `address`
- `product`
- `category`
- `inventory`
- `cart`
- `order`
- `payment`
- `shipping`
- `coupon`
- `theme`
- `dashboard`
- `common`
- `config`

## Principios tecnicos

- Isolamento de dados por loja.
- Regras de negocio no backend.
- Frontend nao confiavel para preco, estoque e permissao.
- Valores monetarios com `BigDecimal`.
- Snapshot de itens no pedido no momento da compra.
- Operacoes de estoque e financeiras com transacoes.
- Webhooks com idempotencia.
- Segredos e credenciais fora do codigo.

## Estado atual

Bootstrap inicial do backend Spring Boot concluido com:

- `pom.xml` com dependencias base (web, jpa, security, flyway, postgresql, validation, openapi, jwt, testes).
- App principal em `src/main/java/com/ecommerce/platform/EcommerceApplication.java`.
- Configuracao do Flyway em `src/main/resources/application.yml`, com migrations versionadas em `src/main/resources/db/migration`.
- Documentacao OpenAPI com metadados em `src/main/java/com/ecommerce/platform/config/OpenApiConfig.java`.
- Migrations versionadas de loja e dos modulos iniciais em `src/main/resources/db/migration`, incluindo chaves estrangeiras compostas que impedem associacoes entre lojas diferentes em categorias, produtos, carrinhos e pedidos.
- Entidades JPA de loja, configuracoes, usuarios, papeis, clientes, enderecos e categorias.
- DTOs de criacao, atualizacao e resposta da loja em `src/main/java/com/ecommerce/platform/store/dto`.
- Endpoint tecnico de ping em `src/main/java/com/ecommerce/platform/common/api/SystemController.java`.
- Cadastro e login com senha BCrypt e tokens JWT em `src/main/java/com/ecommerce/platform/security`.
- Testes base em `src/test/java/com/ecommerce/platform`.

## Como executar

Requisitos minimos:

- JDK 21
- Maven 3.9+
- PostgreSQL (para execucao fora de teste)

## Configuracao Java e Maven (Windows CMD)

Validar instalacao:

```cmd
java -version
mvn -v
```

Se necessario, configurar variaveis no Windows (exemplo):

```cmd
setx JAVA_HOME "C:\Program Files\Java\jdk-21"
setx MAVEN_HOME "C:\apache-maven-3.9.9"
setx PATH "%PATH%;%JAVA_HOME%\bin;%MAVEN_HOME%\bin"
```

Notas:

- O projeto usa `maven-enforcer-plugin` para exigir Java 21 e Maven 3.9+.
- Configuracoes default de JVM/Maven do projeto estao em `.mvn/jvm.config` e `.mvn/maven.config`.

Variaveis opcionais para rodar local:

- `DB_URL` (default: `jdbc:postgresql://localhost:5432/ecommerce`)
- `DB_USERNAME` (default: `postgres`)
- `DB_PASSWORD` (default: `postgres`)
- `SERVER_PORT` (default: `8080`)

Variaveis adicionais:

- `SPRING_PROFILES_ACTIVE` (default: `local`)
- `JWT_SECRET` (obrigatoria em `prod`; em `local` ha fallback para bootstrap)
- `JWT_ISSUER` (default: `ecommerce-platform`)
- `JWT_ACCESS_TOKEN_MINUTES` (default: `15`)
- `JWT_REFRESH_TOKEN_DAYS` (default: `7`)
- `CORS_ALLOWED_ORIGINS` (default: `http://localhost:3000`)

Arquivo de exemplo:

- `.env.example`

Exemplo de configuracao rapida no CMD (sessao atual):

```cmd
set SPRING_PROFILES_ACTIVE=local
set DB_URL=jdbc:postgresql://localhost:5432/ecommerce
set DB_USERNAME=postgres
set DB_PASSWORD=postgres
set JWT_SECRET=substitua-por-segredo-aleatorio-de-pelo-menos-32-bytes
```

Comandos:

```cmd
mvn clean test
mvn spring-boot:run
```

## Endpoints iniciais

- Health tecnico: `GET /api/v1/system/ping`
- Cadastro: `POST /api/v1/auth/register`
- Login: `POST /api/v1/auth/login`
- Cadastro de cliente: `POST /api/v1/customer-auth/register`
- Login de cliente: `POST /api/v1/customer-auth/login`
- Renovacao de tokens: `POST /api/v1/auth/refresh`
- Logout: `POST /api/v1/auth/logout`
- Solicitar redefinicao de senha: `POST /api/v1/auth/password/forgot`
- Redefinir senha: `POST /api/v1/auth/password/reset`
- Enderecos do cliente: `/api/v1/customer/addresses`
- OpenAPI JSON: `GET /v3/api-docs`
- Swagger UI: `GET /swagger-ui.html`

O cadastro recebe `storeId`, porque o e-mail identifica usuarios dentro de cada loja:

```json
{
  "storeId": "UUID_DA_LOJA",
  "email": "cliente@example.com",
  "password": "senha-com-no-minimo-8-caracteres",
  "fullName": "Nome do Cliente"
}
```

Clientes podem criar conta usando `storeId`, `email`, `password`, `fullName` e `phone` opcional em
`/api/v1/customer-auth/register`. A conta e o registro de cliente ficam vinculados a mesma loja; se ja
houver um cadastro de cliente com o mesmo e-mail, ele e associado a nova conta para preservar seu
historico. O login de cliente recebe `storeId`, `email` e `password` em
`/api/v1/customer-auth/login` e retorna access e refresh tokens com perfil `CUSTOMER`. Para encerrar ou
renovar essa sessao, use os endpoints compartilhados `/api/v1/auth/logout` e `/api/v1/auth/refresh`.
Clientes autenticados podem listar e cadastrar enderecos em `GET` e `POST /api/v1/customer/addresses`,
consultar ou atualizar um endereco em `GET` e `PUT /api/v1/customer/addresses/{addressId}`, defini-lo
como principal em `PUT /api/v1/customer/addresses/{addressId}/default` e removê-lo com
`DELETE /api/v1/customer/addresses/{addressId}`. O primeiro endereco e definido como principal
automaticamente; ao remover o principal, o endereco mais recente restante e promovido. As rotas
retornam `404` para enderecos que nao pertencem ao cliente autenticado.

No login, envie somente `storeId`, `email` e `password`:

```json
{
  "storeId": "UUID_DA_LOJA",
  "email": "cliente@example.com",
  "password": "senha-do-cadastro"
}
```

Cadastro e login retornam um token de acesso Bearer e um refresh token opaco. Envie o access token
nas requisicoes protegidas como `Authorization: Bearer <accessToken>`. Para renovar o par de tokens,
envie `{"refreshToken":"..."}` para `/api/v1/auth/refresh`; cada refresh token so pode ser usado uma
vez e e rotacionado. Reutilizar um refresh token ja rotacionado revoga a sessao inteira. Envie o
refresh token para `/api/v1/auth/logout` para revogar a sessao. Access tokens expiram conforme
`JWT_ACCESS_TOKEN_MINUTES` (15 minutos por padrao); refresh tokens expiram conforme
`JWT_REFRESH_TOKEN_DAYS` (7 dias por padrao). Os refresh tokens sao armazenados no banco somente como
hash SHA-256. Senhas sao armazenadas como hashes BCrypt e nunca retornadas pela API. O cadastro exige
uma loja existente e ativa e nao permite atribuir papeis pelo corpo da requisicao.
O logout revoga todas as sessoes da conta, incluindo access tokens ja emitidos. A redefinicao de
senha tambem revoga todas as sessoes e exige novo login. Para solicitar a redefinicao, envie
`storeId` e `email` para `/api/v1/auth/password/forgot`; a resposta e sempre generica para nao revelar
se a conta existe. Um link de uso unico, valido por 30 minutos, e enviado por e-mail. A pagina indicada
por `PASSWORD_RESET_URL` deve enviar o token recebido e `newPassword` para `/api/v1/auth/password/reset`.
Configure `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD` e `MAIL_FROM` para entrega de
e-mails. Apenas o hash do token de redefinicao e armazenado no banco.

Os perfis disponiveis sao `CUSTOMER`, `STORE_STAFF`, `STORE_MANAGER` e `STORE_ADMIN`. Novos cadastros
recebem apenas `CUSTOMER`; nao e possivel selecionar perfis no cadastro. `/api/v1/admin/**` exige
`STORE_ADMIN` e `/api/v1/store/**` exige `STORE_ADMIN`, `STORE_MANAGER` ou `STORE_STAFF`. Um
`/api/v1/customer/**` exige `CUSTOMER`. Um administrador pode atualizar os perfis de usuarios da propria loja com
`PUT /api/v1/admin/users/{userId}/roles`, enviando `{"roles":["STORE_STAFF"]}`. Usuarios de outras
lojas nao podem ser alterados, e a mudanca invalida os access tokens anteriores do usuario alvo.
Como o cadastro publico nao pode conceder privilegios administrativos, o primeiro usuario
`STORE_ADMIN` de cada loja deve ser provisionado por um operador confiavel antes de usar a API de
gerenciamento de usuarios.

As migrations devem seguir o formato `V<versao>__<descricao>.sql` (por exemplo,
`V2__create_store_table.sql`). Depois de aplicada, uma migration nao deve ser alterada;
crie uma nova versao para cada mudanca no schema.

Cada pedido pode ter no maximo um cupom opcional, pertencente a mesma loja.

## Roadmap de desenvolvimento

1. Preparacao e estrutura inicial.
2. Banco de dados e entidades.
3. Autenticacao e usuarios.
4. Produtos e categorias.
5. Controle de estoque.
6. Loja virtual e frontend.
7. Carrinho e checkout.
8. Pedidos e pagamentos.
9. Frete e entregas.
10. Painel administrativo.
11. Personalizacao visual e reutilizacao.
12. Testes, seguranca e implantacao.

## Licenca

Definir.
