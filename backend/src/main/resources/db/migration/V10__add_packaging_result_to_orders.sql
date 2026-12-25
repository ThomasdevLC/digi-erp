-- Result of the validated packaging, copied so that later changes of the reference data leave the order untouched
ALTER TABLE orders
    ADD COLUMN packaging_id           integer,
    ADD COLUMN packaging_name         varchar(150),
    ADD COLUMN packaging_length_mm    integer,
    ADD COLUMN packaging_width_mm     integer,
    ADD COLUMN packaging_height_mm    integer,
    ADD COLUMN packaging_weight_grams integer,
    ADD COLUMN items_volume_mm3       bigint,
    ADD COLUMN fill_rate_percent      integer,
    ADD COLUMN total_weight_grams     integer,
    ADD COLUMN shipping_fee_label     varchar(100),
    ADD COLUMN shipping_cents         integer,
    ADD CONSTRAINT orders_packaging_fkey FOREIGN KEY (packaging_id) REFERENCES packagings (id),
    ADD CONSTRAINT orders_packaging_complete CHECK (
        num_nonnulls(packaging_id, packaging_name, packaging_length_mm, packaging_width_mm, packaging_height_mm,
                     packaging_weight_grams, items_volume_mm3, fill_rate_percent, total_weight_grams,
                     shipping_fee_label, shipping_cents) IN (0, 11)),
    ADD CONSTRAINT orders_no_packaging_when_pending CHECK (status <> 'PENDING' OR packaging_id IS NULL);

CREATE INDEX orders_packaging_idx ON orders (packaging_id);
