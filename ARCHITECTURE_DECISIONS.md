# Decisoes de arquitetura

Este registro resume decisoes que orientam o desenho atual. Uma mudanca de direcao deve atualizar este documento e, quando aplicavel, incluir uma migration ou plano de transicao.

## ADR-001 — Monolito modular por dominio

**Decisao:** manter um unico backend Spring Boot organizado em pacotes por dominio.

**Motivo:** reduz o custo operacional no estagio inicial e permite evoluir limites entre dominios antes de considerar servicos separados. Modulos devem evitar dependencias cruzadas desnecessarias.

## ADR-002 — Implantacoes separadas inicialmente, modelo com escopo de loja

**Decisao:** a arquitetura suporta varias lojas no modelo relacional, mas a estrategia inicial permite instalacoes separadas por cliente.

**Motivo:** atende o objetivo de reutilizar codigo sem introduzir desde o inicio a complexidade de uma plataforma multi-tenant compartilhada. O escopo por loja mantem caminho para essa evolucao.

**Consequencia:** toda consulta e operacao futura deve receber e validar o contexto da loja. O identificador de loja nao deve ser confiado cegamente quando vier do cliente.

## ADR-003 — PostgreSQL como banco e Flyway como autoridade do schema

**Decisao:** usar PostgreSQL em execucao e Flyway para alteracoes versionadas; manter `spring.jpa.hibernate.ddl-auto: none`.

**Motivo:** migrations revisaveis e reproduziveis evitam que o schema dependa de comportamento automatico do ORM.

**Consequencia:** migrations ja aplicadas nao sao editadas. Cada alteracao recebe um novo arquivo `Vn__descricao.sql`. H2 e util para testes rapidos, mas validacoes importantes de dialeto devem tambem ser executadas contra PostgreSQL.

## ADR-004 — Integridade de relacionamentos e isolamento no banco

**Decisao:** combinar relacoes JPA com constraints SQL, incluindo chaves estrangeiras compostas para relacoes que devem permanecer na mesma loja.

**Motivo:** uma verificacao apenas na camada Java pode ser contornada por caminhos alternativos de escrita ou sofrer de condicoes de corrida.

**Consequencia:** categorias, produtos, clientes, carrinhos, variantes e itens de carrinho/pedido carregam chaves e constraints suficientes para impedir varias associacoes cross-store. A migration e o modelo JPA devem evoluir juntos, mantendo nomes de colunas e regras alinhados.

## ADR-005 — Uma configuracao e um tema por loja

**Decisao:** `StoreSettings` e `Theme` sao 1:1 com `Store`, com unicidade de `store_id`.

**Motivo:** representam a configuracao ativa e a identidade visual principal da loja no modelo inicial.

## ADR-006 — Usuarios e papeis em relacao N:N

**Decisao:** usuarios podem possuir varios papeis e cada papel pode ser atribuido a varios usuarios.

**Motivo:** permite compor autorizacao sem duplicar papeis por usuario. As permissoes concretas e o escopo dos papeis ainda precisam ser definidos na implementacao de seguranca.

## ADR-007 — Snapshot de itens no pedido

**Decisao:** itens do pedido guardam nome, SKU, descricao da variante, quantidade e preco no momento da compra, em vez de depender somente dos dados atuais do catalogo.

**Motivo:** preserva o historico comercial mesmo quando um produto ou SKU muda depois.

## ADR-008 — Dinheiro em BigDecimal/Numeric

**Decisao:** representar valores monetarios com `BigDecimal` no Java e `NUMERIC(12,2)` no schema atual.

**Motivo:** evita erros de arredondamento binario de ponto flutuante em valores monetarios.

## ADR-009 — No maximo um cupom opcional por pedido

**Decisao:** `orders.coupon_id` e opcional e singular; o banco valida que o cupom pertence a mesma loja do pedido.

**Motivo:** esta e a regra de negocio definida para o checkout. Uma coluna singular, em vez de uma tabela de associacao, torna a cardinalidade explicita e impede multiplos cupons por pedido.

**Consequencia:** validacao de elegibilidade, calculo do desconto, limites de uso e politica de reembolso/cancelamento ainda precisam ser implementados na camada de negocio.

## ADR-010 — Pagamentos e envios como colecoes do pedido

**Decisao:** pagamentos e envios referenciam o pedido em N:1; um pedido pode registrar varios pagamentos e varios envios.

**Motivo:** o modelo pode representar tentativas ou eventos financeiros distintos e expedicoes separadas. A politica operacional (por exemplo, tentativa que substitui outra ou parcelamento) ainda deve ser definida.

## ADR-011 — Validacao de entrada e contrato de erro comum

**Decisao:** usar Bean Validation nos modelos de entrada e centralizar respostas de erro HTTP em tratamento global.

**Motivo:** evita validacoes divergentes entre endpoints e fornece respostas consistentes para clientes da API. Regras dependentes de banco ou de negocio continuam necessarias na camada de servico.

## ADR-012 — Segredos fora do repositorio

**Decisao:** datasource e segredo JWT sao configurados por variaveis de ambiente; o perfil `prod` exige valores explicitos para credenciais e `JWT_SECRET`.

**Motivo:** impede que credenciais especificas de ambiente sejam incorporadas ao codigo-fonte.

**Consequencia:** valores de fallback locais servem apenas para bootstrap/desenvolvimento e nao sao adequados para producao.
