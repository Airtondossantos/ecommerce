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
- JWT (access + refresh + revogacao)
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
- Configuracao de seguranca inicial em `src/main/java/com/ecommerce/platform/security/SecurityConfig.java`.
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
set JWT_SECRET=troque-por-um-segredo-forte
```

Comandos:

```cmd
mvn clean test
mvn spring-boot:run
```

## Endpoints iniciais

- Health tecnico: `GET /api/v1/system/ping`
- OpenAPI JSON: `GET /v3/api-docs`
- Swagger UI: `GET /swagger-ui.html`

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
