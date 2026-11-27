# Plano de desenvolvimento

Este plano separa o que ja esta preparado no repositorio do trabalho funcional ainda necessario. A ordem pode ser ajustada conforme prioridades de produto; etapas que dependem de regras comerciais devem ser confirmadas antes de implementar.

## 1. Fundacao do backend — base criada

- [x] Configurar Spring Boot, Maven, PostgreSQL, JPA e perfis de aplicacao.
- [x] Configurar Flyway e migrations versionadas para o schema inicial.
- [x] Configurar OpenAPI, Bean Validation e tratamento global de excecoes.
- [x] Criar a estrutura modular por dominios e o endpoint tecnico de ping.
- [ ] Rever defaults locais e documentar uma configuracao de desenvolvimento segura e repetivel.

## 2. Modelo de dominio e persistencia — base criada

- [x] Criar entidades de loja, usuarios/papeis, clientes/enderecos, catalogo, estoque, carrinho, pedido, pagamento, envio, cupons e tema.
- [x] Definir constraints de unicidade e chaves estrangeiras, incluindo isolamento entre lojas.
- [x] Restringir pedidos a no maximo um cupom opcional da mesma loja.
- [x] Criar testes de migrations, persistencia e integridade referencial.
- [ ] Revisar o modelo com as regras finais de negocio e adicionar testes para limites e exclusoes relevantes.

## 3. Identidade e autorizacao

- [ ] Definir ciclo de vida de conta, recuperacao de senha e politicas de senha.
- [ ] Implementar cadastro/autenticacao, emissao e validacao de JWT e renovacao/revogacao de tokens.
- [ ] Definir papeis e autorizacao por operacao, incluindo administracao da loja.
- [ ] Garantir que o contexto da requisicao nao permita acesso a outra loja.
- [ ] Adicionar testes para autenticacao, autorizacao, expiracao e isolamento por tenant.

## 4. Loja e administracao de usuarios

- [ ] Implementar APIs de criacao, consulta e atualizacao de lojas e configuracoes.
- [ ] Implementar gestao de usuarios e atribuicao de papeis.
- [ ] Aplicar validacao, paginacao, contratos de erro e documentacao OpenAPI.

## 5. Catalogo e categorias

- [ ] Implementar APIs de categorias, hierarquia e produtos.
- [ ] Implementar gestao de variantes, SKU, imagens e status de publicacao.
- [ ] Definir regras para slug, unicidade de SKU e remocao/arquivamento.
- [ ] Cobrir conflitos, validacao e isolamento entre lojas com testes de integracao.

## 6. Estoque

- [ ] Implementar consulta de disponibilidade e operacoes de entrada/ajuste/baixa.
- [ ] Definir reserva e liberacao de estoque durante checkout/cancelamento.
- [ ] Garantir concorrencia segura usando versao otimista ou estrategia transacional equivalente.
- [ ] Testar limites, concorrencia e consistencia do historico de movimentacoes.

## 7. Cupons, tema e conteudo da loja

- [ ] Implementar validacao de cupom: periodo, ativo, minimo, limite e valor maximo de desconto.
- [ ] Aplicar no pedido no maximo um cupom pertencente a mesma loja.
- [ ] Definir atualizacao atomica do contador de uso e comportamento em cancelamentos.
- [ ] Implementar gestao de tema e banners, incluindo periodos de exibicao.

## 8. Carrinho e checkout

- [ ] Implementar carrinho anonimo e associado a cliente, conforme estrategia de sessao.
- [ ] Revalidar preco, status do produto e estoque no servidor antes de confirmar compra.
- [ ] Definir idempotencia para criacao/conversao do carrinho e checkout.
- [ ] Calcular subtotal, frete, desconto e total no backend.
- [ ] Persistir endereco e dados de item como snapshots no momento do pedido.

## 9. Pedidos, pagamentos e webhooks

- [ ] Implementar fluxo e transicoes permitidas de status do pedido.
- [ ] Definir estados e transicoes para pagamentos, incluindo falha, estorno e reembolso.
- [ ] Integrar um provedor de pagamento escolhido pelo produto.
- [ ] Verificar autenticidade de notificacoes e aplicar idempotencia em webhooks.
- [ ] Garantir consistencia entre pagamento, pedido e estoque sob repeticao e falhas.

## 10. Frete e entrega

- [ ] Definir se um pedido pode ser expedido em multiplos envios e como registrar eventos de rastreio.
- [ ] Integrar cotacao/contratacao de frete ou estabelecer entrada manual pelo painel.
- [ ] Validar transicoes de status e datas de envio/entrega.

## 11. APIs publicas e painel

- [ ] Criar APIs de storefront para catalogo, disponibilidade, carrinho e checkout.
- [ ] Implementar APIs administrativas por loja.
- [ ] Implementar dashboard e relatorios com escopo de loja e consultas paginadas.
- [ ] Definir e desenvolver o frontend React/TypeScript previsto para storefront e painel.

## 12. Qualidade, seguranca e operacao

- [ ] Aumentar cobertura para regras de negocio e testes de integracao no PostgreSQL.
- [ ] Adicionar testes de contrato/API e fluxos end-to-end.
- [ ] Revisar CORS, headers, rate limiting, logs e tratamento de dados pessoais.
- [ ] Preparar observabilidade, health checks, backup/restore e procedimento de deploy.
- [ ] Configurar pipeline CI para build, testes e validacao de migrations.
- [ ] Executar revisao de seguranca antes de qualquer implantacao publica.

## Criterios para concluir uma etapa

Uma etapa esta pronta quando suas regras estao documentadas, validacoes ocorrem no servidor, erros seguem o contrato comum da API, dados permanecem isolados por loja e testes cobrem os caminhos normais e as falhas relevantes.
