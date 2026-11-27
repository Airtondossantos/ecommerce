package com.ecommerce.platform.shipping;

public enum ShippingStatus {
    PENDING,
    LABEL_CREATED,
    SHIPPED,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERED,
    FAILED,
    RETURNED,
    CANCELLED
}
