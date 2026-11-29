package com.ecommerce.platform;

import com.ecommerce.platform.address.Address;
import com.ecommerce.platform.cart.Cart;
import com.ecommerce.platform.cart.CartItem;
import com.ecommerce.platform.cart.CartStatus;
import com.ecommerce.platform.category.Category;
import com.ecommerce.platform.coupon.Coupon;
import com.ecommerce.platform.coupon.CouponDiscountType;
import com.ecommerce.platform.customer.Customer;
import com.ecommerce.platform.inventory.Inventory;
import com.ecommerce.platform.inventory.StockMovement;
import com.ecommerce.platform.inventory.StockMovementType;
import com.ecommerce.platform.order.Order;
import com.ecommerce.platform.order.OrderItem;
import com.ecommerce.platform.order.OrderStatus;
import com.ecommerce.platform.payment.Payment;
import com.ecommerce.platform.payment.PaymentMethod;
import com.ecommerce.platform.payment.PaymentStatus;
import com.ecommerce.platform.product.Product;
import com.ecommerce.platform.product.ProductImage;
import com.ecommerce.platform.product.ProductVariant;
import com.ecommerce.platform.shipping.Shipping;
import com.ecommerce.platform.shipping.ShippingStatus;
import com.ecommerce.platform.store.Store;
import com.ecommerce.platform.store.StoreRepository;
import com.ecommerce.platform.store.StoreSettings;
import com.ecommerce.platform.theme.Banner;
import com.ecommerce.platform.theme.Theme;
import com.ecommerce.platform.user.Role;
import com.ecommerce.platform.user.User;
import jakarta.persistence.EntityManager;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class EcommerceApplicationTests {

    @Autowired
    private Flyway flyway;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoads() {
    }

    @Test
    void flywayShouldApplyInitialMigration() {
        assertEquals("14", flyway.info().current().getVersion().getVersion());
    }

    @Test
    void flywayShouldCreateEveryDomainTable() {
        Set<String> expectedTables = Set.of(
                "stores", "store_settings", "roles", "users", "user_roles", "customers", "addresses",
                "categories", "products", "product_variants", "product_images", "inventory", "stock_movements",
                "carts", "cart_items", "orders", "order_items", "payments", "shipping", "coupons", "themes", "banners",
                "refresh_tokens", "password_reset_tokens"
        );

        Set<String> actualTables = jdbcTemplate.queryForList(
                        """
                                SELECT table_name
                                FROM information_schema.tables
                                WHERE LOWER(table_schema) = 'public'
                                  AND table_type = 'BASE TABLE'
                                """,
                        String.class
                ).stream()
                .map(String::toLowerCase)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());

        assertTrue(actualTables.containsAll(expectedTables), () -> "Missing tables: " + difference(expectedTables, actualTables));
    }

    @Test
    @Transactional
    void databaseShouldRejectCrossStoreProductCategoryRelationships() {
        Store productStore = storeRepository.saveAndFlush(new Store("Loja do produto", "loja-produto-integridade"));
        Store categoryStore = storeRepository.saveAndFlush(new Store("Loja da categoria", "loja-categoria-integridade"));
        Category category = new Category(categoryStore, "Categoria", "categoria-integridade");
        entityManager.persist(category);
        entityManager.flush();

        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
                jdbcTemplate.update(
                        """
                                INSERT INTO products
                                    (id, store_id, category_id, name, slug, active, created_at, updated_at)
                                VALUES (?, ?, ?, ?, ?, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                                """,
                        java.util.UUID.randomUUID(),
                        productStore.getId(),
                        category.getId(),
                        "Produto inválido",
                        "produto-invalido"
                )
        );
    }

    @Test
    @Transactional
    void databaseShouldRejectCartAndOrderItemsFromAnotherStore() {
        Store cartStore = storeRepository.saveAndFlush(new Store("Loja do carrinho", "loja-carrinho-integridade"));
        Store variantStore = storeRepository.saveAndFlush(new Store("Loja da variante", "loja-variante-integridade"));

        Category category = new Category(variantStore, "Categoria", "categoria-variante-integridade");
        entityManager.persist(category);
        entityManager.flush();
        Product product = new Product(variantStore, category, "Produto", "produto-variante-integridade");
        entityManager.persist(product);
        entityManager.flush();
        ProductVariant variant = new ProductVariant(product, "SKU-VARIANTE-INTEGRIDADE", new BigDecimal("10.00"));
        entityManager.persist(variant);
        entityManager.flush();

        Cart cart = new Cart(cartStore, null);
        entityManager.persist(cart);
        Customer customer = new Customer(cartStore, "Cliente", "cliente.integridade@example.com", null);
        entityManager.persist(customer);
        Order order = new Order(cartStore, customer, "PED-INTEGRIDADE", new BigDecimal("10.00"), new BigDecimal("10.00"));
        entityManager.persist(order);
        entityManager.flush();

        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
                jdbcTemplate.update(
                        """
                                INSERT INTO cart_items (id, cart_id, product_variant_id, store_id, quantity, unit_price)
                                VALUES (?, ?, ?, ?, 1, 10.00)
                                """,
                        java.util.UUID.randomUUID(),
                        cart.getId(),
                        variant.getId(),
                        cartStore.getId()
                )
        );

        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
                jdbcTemplate.update(
                        """
                                INSERT INTO order_items
                                    (id, order_id, product_variant_id, store_id, product_name_snapshot, sku_snapshot,
                                     quantity, unit_price, line_total)
                                VALUES (?, ?, ?, ?, ?, ?, 1, 10.00, 10.00)
                                """,
                        java.util.UUID.randomUUID(),
                        order.getId(),
                        variant.getId(),
                        cartStore.getId(),
                        "Produto",
                        "SKU-VARIANTE-INTEGRIDADE"
                )
        );
    }

    @Test
    void storeRepositoryShouldPersistAndFindStoreBySlug() {
        Store savedStore = storeRepository.saveAndFlush(new Store("Loja de teste", "loja-de-teste"));

        Store foundStore = storeRepository.findBySlug("loja-de-teste").orElseThrow();

        assertEquals(savedStore.getId(), foundStore.getId());
        assertEquals("Loja de teste", foundStore.getName());
        assertTrue(foundStore.isActive());
        assertTrue(storeRepository.existsBySlug("loja-de-teste"));
        assertNotNull(foundStore.getCreatedAt());
    }

    @Test
    @Transactional
    void storeRelatedEntitiesShouldPersistWithTheirRelationships() {
        Store store = storeRepository.saveAndFlush(new Store("Outra loja", "outra-loja"));
        StoreSettings settings = new StoreSettings(store);
        Role role = new Role("ADMIN", "Administrador da loja");
        Customer customer = new Customer(store, "Cliente de teste", "cliente@example.com", "+5511999999999");
        Category category = new Category(store, "Roupas", "roupas");

        entityManager.persist(settings);
        entityManager.persist(role);
        entityManager.persist(customer);
        entityManager.persist(category);
        entityManager.flush();

        User user = new User(store, "admin@example.com", "$2a$10$" + "a".repeat(53), "Admin");
        user.replaceRoles(Set.of(role));
        entityManager.persist(user);

        Address address = new Address(
                customer,
                "Cliente de teste",
                "Rua das Flores",
                "123",
                "Centro",
                "Sao Paulo",
                "SP",
                "01000-000"
        );
        entityManager.persist(address);
        entityManager.flush();
        entityManager.clear();

        assertNotNull(entityManager.find(StoreSettings.class, settings.getId()));
        assertEquals(1, entityManager.find(User.class, user.getId()).getRoles().size());
        assertEquals(customer.getId(), entityManager.find(Address.class, address.getId()).getCustomer().getId());
        assertEquals(store.getId(), entityManager.find(Category.class, category.getId()).getStore().getId());
    }

    @Test
    @Transactional
    void productAndInventoryEntitiesShouldPersistWithTheirRelationships() {
        Store store = storeRepository.saveAndFlush(new Store("Loja de produtos", "loja-produtos"));
        Category category = new Category(store, "Acessorios", "acessorios");
        entityManager.persist(category);
        entityManager.flush();

        Product product = new Product(store, category, "Mochila", "mochila");
        entityManager.persist(product);
        entityManager.flush();

        ProductVariant variant = new ProductVariant(product, "MOCHILA-PRETA", new BigDecimal("199.90"));
        variant.setOptionLabel("Preta");
        entityManager.persist(variant);

        ProductImage image = new ProductImage(product, "https://example.com/mochila.jpg");
        image.setAltText("Mochila preta");
        image.setPrimaryImage(true);
        entityManager.persist(image);

        Inventory inventory = new Inventory(variant);
        inventory.setQuantityOnHand(10);
        entityManager.persist(inventory);
        entityManager.flush();

        StockMovement movement = new StockMovement(inventory, StockMovementType.RECEIPT, 10);
        movement.setReason("Estoque inicial");
        entityManager.persist(movement);
        entityManager.flush();
        entityManager.clear();

        ProductVariant persistedVariant = entityManager.find(ProductVariant.class, variant.getId());
        assertEquals(new BigDecimal("199.90"), persistedVariant.getPrice());
        assertEquals(product.getId(), persistedVariant.getProduct().getId());
        assertEquals(product.getId(), entityManager.find(ProductImage.class, image.getId()).getProduct().getId());
        assertEquals(10, entityManager.find(Inventory.class, inventory.getId()).getAvailableQuantity());
        assertEquals(StockMovementType.RECEIPT, entityManager.find(StockMovement.class, movement.getId()).getType());
    }

    @Test
    @Transactional
    void cartOrderAndPaymentEntitiesShouldPersistWithTheirRelationships() {
        Store store = storeRepository.saveAndFlush(new Store("Loja de pedidos", "loja-pedidos"));
        Customer customer = new Customer(store, "Cliente pedido", "pedido@example.com", "+5511888888888");
        entityManager.persist(customer);

        Category category = new Category(store, "Livros", "livros");
        entityManager.persist(category);
        entityManager.flush();

        Product product = new Product(store, category, "Livro", "livro");
        entityManager.persist(product);
        entityManager.flush();

        ProductVariant variant = new ProductVariant(product, "LIVRO-001", new BigDecimal("49.90"));
        entityManager.persist(variant);
        entityManager.flush();

        Cart cart = new Cart(store, customer);
        cart.setStatus(CartStatus.CONVERTED);
        entityManager.persist(cart);
        CartItem cartItem = new CartItem(cart, variant, 2, new BigDecimal("49.90"));
        entityManager.persist(cartItem);

        Order order = new Order(store, customer, "PED-2026-0001", new BigDecimal("99.80"), new BigDecimal("99.80"));
        order.setStatus(OrderStatus.CONFIRMED);
        order.setShippingAddressSnapshot("Rua de teste, 100, Sao Paulo - SP, 01000-000");
        entityManager.persist(order);
        OrderItem orderItem = new OrderItem(order, variant, "Livro", "LIVRO-001", null, 2, new BigDecimal("49.90"));
        entityManager.persist(orderItem);

        Payment payment = new Payment(order, PaymentMethod.PIX, "gateway-test", new BigDecimal("99.80"));
        payment.setStatus(PaymentStatus.CAPTURED);
        payment.setProviderReference("pix-reference-001");
        entityManager.persist(payment);
        entityManager.flush();
        entityManager.clear();

        assertEquals(2, entityManager.find(CartItem.class, cartItem.getId()).getQuantity());
        assertEquals(new BigDecimal("99.80"), entityManager.find(CartItem.class, cartItem.getId()).getLineTotal());
        assertEquals(order.getId(), entityManager.find(OrderItem.class, orderItem.getId()).getOrder().getId());
        assertEquals(OrderStatus.CONFIRMED, entityManager.find(Order.class, order.getId()).getStatus());
        assertEquals(PaymentStatus.CAPTURED, entityManager.find(Payment.class, payment.getId()).getStatus());
    }

    @Test
    @Transactional
    void shippingCouponThemeAndBannerShouldPersistWithTheirRelationships() {
        Store store = storeRepository.saveAndFlush(new Store("Loja de configuracao", "loja-configuracao"));
        Customer customer = new Customer(store, "Cliente", "cliente.shipping@example.com", null);
        entityManager.persist(customer);

        Coupon coupon = new Coupon(store, "BEMVINDO10", CouponDiscountType.PERCENTAGE, new BigDecimal("10.00"));
        coupon.setMaximumDiscountAmount(new BigDecimal("50.00"));
        coupon.setUsageLimit(100);
        entityManager.persist(coupon);

        Order order = new Order(store, customer, "PED-2026-0002", new BigDecimal("100.00"), new BigDecimal("100.00"));
        order.setCoupon(coupon);
        entityManager.persist(order);
        entityManager.flush();

        Shipping shipping = new Shipping(order, "Transportadora", new BigDecimal("12.50"));
        shipping.setStatus(ShippingStatus.IN_TRANSIT);
        shipping.setTrackingCode("TRACK-123");
        entityManager.persist(shipping);

        Theme theme = new Theme(store, "Tema principal");
        theme.setPrimaryColor("#112233");
        theme.setLogoUrl("https://example.com/logo.png");
        entityManager.persist(theme);

        Banner banner = new Banner(store, "Oferta", "https://example.com/banner.jpg");
        banner.setTargetUrl("https://example.com/oferta");
        banner.setSortOrder(1);
        entityManager.persist(banner);
        entityManager.flush();
        entityManager.clear();

        assertEquals(order.getId(), entityManager.find(Shipping.class, shipping.getId()).getOrder().getId());
        assertEquals(ShippingStatus.IN_TRANSIT, entityManager.find(Shipping.class, shipping.getId()).getStatus());
        assertEquals(CouponDiscountType.PERCENTAGE, entityManager.find(Coupon.class, coupon.getId()).getDiscountType());
        assertEquals(coupon.getId(), entityManager.find(Order.class, order.getId()).getCoupon().getId());
        assertEquals(store.getId(), entityManager.find(Theme.class, theme.getId()).getStore().getId());
        assertEquals("Oferta", entityManager.find(Banner.class, banner.getId()).getTitle());
    }

    private Set<String> difference(Set<String> expected, Set<String> actual) {
        return expected.stream()
                .filter(table -> !actual.contains(table))
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }
}
