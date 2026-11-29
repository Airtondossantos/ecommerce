UPDATE addresses
SET is_default = id IN (
    SELECT address_id
    FROM (
        SELECT id AS address_id,
               ROW_NUMBER() OVER (
                   PARTITION BY customer_id
                   ORDER BY is_default DESC, created_at DESC, id
               ) AS address_rank
        FROM addresses
    ) ranked_addresses
    WHERE address_rank = 1
);
