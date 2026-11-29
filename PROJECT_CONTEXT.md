# Contexto do projeto

## Visao geral

Ecommerce Platform e a base de uma plataforma de comercio eletronico reutilizavel, implementada como backend Java/Spring. O objetivo e atender diferentes lojas com uma base de codigo comum. A abordagem inicial permite implantacoes separadas por cliente e prepara o modelo para isolamento por loja, sem exigir desde ja uma infraestrutura compartilhada complexa.

O repositorio contem o backend e seu modelo de dominio inicial. A aplicacao web de storefront e o painel administrativo ainda nao fazem parte da implementacao atual.

## Arquitetura

O backend segue um **monolito modular**, organizado por dominios de negocio sob `com.ecommerce.platform`:

| Pacote | Responsabilidade |
|---|---|
| `store` | Lojas, configuracoes e DTOs da loja |
| `user`, `security` | Usuarios, papeis e configuracao inicial de seguranca |
| `customer`, `address` | Clientes e enderecos |
| `category`, `product` | Catalogo, variantes e imagens |
| `inventory` | Estoque e movimentacoes |
| `cart` | Carrinhos e itens |
| `order` | Pedidos e itens |
| `payment`, `shipping` | Pagamentos e entregas |
| `coupon` | Cupons de desconto |
| `theme` | Tema visual e banners |
| `common`, `config` | Componentes compartilhados e configuracao transversal |
| `dashboard` | Pacote reservado para evolucao do painel |

Cada modulo deve manter suas entidades, regras e futuras APIs proximas do dominio correspondente. `common` deve ser reservado para funcionalidades realmente compartilhadas.

## Stack e infraestrutura

- Java 21 como versao alvo e Maven como ferramenta de build.
- Spring Boot 3.3.5, Spring Web, Spring Data JPA/Hibernate, Spring Security e Bean Validation.
- PostgreSQL como banco de execucao local/real; H2 e usado nos testes.
- Flyway controla a evolucao do schema em `src/main/resources/db/migration`.
- springdoc/OpenAPI disponibiliza a documentacao da API.
- JUnit e Spring Boot Test cobrem o contexto, migrations e persistencia.
- Autenticacao JWT, refresh/revogacao, recuperacao de senha e autorizacao por perfil estao implementadas no modulo `security`.
- Cadastro e login de clientes associam a conta autenticada ao registro de cliente dentro da mesma loja.
- Clientes autenticados podem listar, criar, consultar, atualizar, definir como principal e remover seus enderecos.

## Modelo de dominio atual

O schema possui 22 tabelas de dominio, criadas por migrations Flyway V2 a V9 (V1 inicializa o historico). Os grupos principais sao:

- Loja, configuracoes, usuarios, papeis, clientes, enderecos e categorias.
- Produtos, variantes, imagens, estoque e movimentacoes de estoque.
- Carrinhos, itens, pedidos, itens de pedido, pagamentos e envios.
- Cupons, temas e banners.

Relacionamentos e cardinalidades relevantes:

- Uma loja tem no maximo uma configuracao (`StoreSettings`) e um tema (`Theme`); pode ter varios usuarios, clientes, produtos, categorias, carrinhos, pedidos, cupons e banners.
- Usuarios e papeis relacionam-se N:N.
- Categorias podem ter uma categoria pai opcional; uma categoria pode possuir varias subcategorias.
- Produto pertence a uma loja e categoria e pode ter varias variantes e imagens. Cada variante pertence a uma loja/produto e tem no maximo um registro de inventario; o inventario pode ter varias movimentacoes.
- Carrinho pertence a uma loja, pode ter um cliente e possui varios itens.
- Pedido pertence a uma loja e cliente, possui varios itens e pode ter varios pagamentos e envios.
- Pedido pode ter zero ou um cupom. A referencia do cupom e opcional e deve ser da mesma loja do pedido.

O isolamento entre lojas em categorias, produtos, clientes, carrinhos e pedidos e reforcado por chaves estrangeiras compostas nas migrations. As migrations V7 e V8 estendem essa verificacao aos itens de carrinho/pedido e variantes. V9 adiciona o cupom opcional ao pedido com validacao da mesma loja.

## Regras e convencoes

- Dados pertencentes a uma loja devem permanecer isolados dos dados de outras lojas.
- Backend e banco de dados sao a autoridade para precos, estoque, permissoes e calculos comerciais; dados enviados pelo cliente nao devem ser considerados confiaveis.
- Valores monetarios usam `BigDecimal` no Java e `NUMERIC(12,2)` no banco.
- Itens de pedido guardam snapshots de nome, SKU, variante, quantidade e preco para preservar o historico da compra.
- Operacoes de estoque e financeiras devem ser transacionais; integracoes e webhooks devem tratar idempotencia.
- Credenciais e segredos devem ser providos por variaveis de ambiente ou mecanismo seguro equivalente, nunca gravados no repositorio.
- Migrations aplicadas sao imutaveis. Alteracoes de schema recebem nova migration `V<numero>__<descricao>.sql`.
- JPA nao cria nem altera o schema (`ddl-auto: none`); Flyway e a fonte de verdade.
- Em producao, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` e `JWT_SECRET` devem ser configurados explicitamente.

## Configuracao local e comandos

Variaveis suportadas incluem `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `SERVER_PORT`, `SPRING_PROFILES_ACTIVE`, `JWT_SECRET`, `JWT_ISSUER`, `JWT_ACCESS_TOKEN_MINUTES`, `JWT_REFRESH_TOKEN_DAYS` e `CORS_ALLOWED_ORIGINS`. Os valores default de desenvolvimento estao em `src/main/resources/application.yml`; nao devem ser usados como configuracao de producao.

```shell
mvn test
mvn spring-boot:run
```

Endpoints iniciais documentados:

- `GET /api/v1/system/ping`
- `GET /v3/api-docs`
- `GET /swagger-ui.html`

## Estado funcional

Ja existem configuracao do datasource, Flyway, OpenAPI, validacao e tratamento global de excecoes, autenticacao JWT e autorizacao por perfil, cadastro/login de clientes, entidades de dominio e repositorio inicial de loja. As migrations versionadas criam o schema e incluem constraints de isolamento, autenticacao, tokens, perfis e associacao de contas de clientes. APIs completas de catalogo, checkout, pagamentos, frete, dashboard e storefront ainda precisam ser implementadas.
