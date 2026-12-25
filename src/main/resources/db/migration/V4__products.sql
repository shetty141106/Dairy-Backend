CREATE TABLE categories (
                            id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                            name        VARCHAR(120) NOT NULL,
                            parent_id   BIGINT REFERENCES categories(id),
                            sort_order  INT NOT NULL DEFAULT 0,
                            status      VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
                            image_url   TEXT,
                            created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                            updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                            created_by  BIGINT,
                            updated_by  BIGINT
);

CREATE TABLE products (
                          id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                          category_id      BIGINT NOT NULL REFERENCES categories(id),
                          name             VARCHAR(150) NOT NULL,
                          description      TEXT,
                          product_type     VARCHAR(30) NOT NULL CHECK (product_type IN ('MILK', 'CURD', 'GHEE', 'PANEER', 'OTHER')),
                          is_subscribable  BOOLEAN NOT NULL DEFAULT TRUE,
                          tracks_expiry    BOOLEAN NOT NULL DEFAULT TRUE,
                          status           VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
                          created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          created_by       BIGINT,
                          updated_by       BIGINT
);
CREATE INDEX idx_products_category_id ON products(category_id);

CREATE TABLE product_variants (
                                  id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                  product_id          BIGINT NOT NULL REFERENCES products(id),
                                  sku                 VARCHAR(60) NOT NULL UNIQUE,
                                  pack_size           VARCHAR(40) NOT NULL,
                                  unit                VARCHAR(30) NOT NULL CHECK (unit IN ('ML', 'L', 'G', 'KG', 'PIECE')),
                                  mrp                 NUMERIC(12, 2) NOT NULL,
                                  selling_price       NUMERIC(12, 2) NOT NULL,
                                  tax_percent         NUMERIC(5, 2) NOT NULL DEFAULT 0,
                                  hsn_code            VARCHAR(20),
                                  low_stock_threshold NUMERIC(12, 3) NOT NULL DEFAULT 10,
                                  is_available        BOOLEAN NOT NULL DEFAULT TRUE,
                                  status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
                                  created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                  updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                  created_by          BIGINT,
                                  updated_by          BIGINT
);
CREATE INDEX idx_product_variants_product_id ON product_variants(product_id);

CREATE TABLE price_history (
                               id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                               variant_id      BIGINT NOT NULL REFERENCES product_variants(id),
                               price           NUMERIC(12, 2) NOT NULL,
                               effective_from  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                               created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                               created_by      BIGINT
);
CREATE INDEX idx_price_history_variant_id ON price_history(variant_id, effective_from DESC);

CREATE TABLE product_images (
                                id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                product_id  BIGINT NOT NULL REFERENCES products(id),
                                url         TEXT NOT NULL,
                                sort_order  INT NOT NULL DEFAULT 0,
                                created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_product_images_product_id ON product_images(product_id);