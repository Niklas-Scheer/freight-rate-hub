CREATE TABLE freight_rate (
    id UUID PRIMARY KEY,
    carrier VARCHAR(100) NOT NULL,
    origin VARCHAR(5) NOT NULL,
    destination VARCHAR(5) NOT NULL CHECK (origin <> destination),
    equipment VARCHAR(20) NOT NULL CHECK (equipment IN ('DRY_20','DRY_40','HIGH_CUBE_40')),
    valid_from DATE NOT NULL,
    valid_to DATE NOT NULL CHECK (valid_to >= valid_from),
    transit_days INTEGER NOT NULL CHECK (transit_days BETWEEN 1 AND 365),
    base_amount NUMERIC(12,2) NOT NULL CHECK (base_amount > 0),
    currency VARCHAR(3) NOT NULL CHECK (currency IN ('EUR','USD','GBP')),
    external_reference VARCHAR(150) UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX rate_search_idx ON freight_rate(origin,destination,equipment,valid_from,valid_to) WHERE active;
CREATE TABLE rate_charge (
    rate_id UUID NOT NULL REFERENCES freight_rate(id),
    position INTEGER NOT NULL,
    code VARCHAR(40) NOT NULL,
    amount NUMERIC(12,2) NOT NULL CHECK (amount >= 0),
    currency VARCHAR(3) NOT NULL CHECK (currency IN ('EUR','USD','GBP')),
    basis VARCHAR(20) NOT NULL CHECK (basis IN ('PER_CONTAINER','PER_TEU','PER_SHIPMENT')),
    PRIMARY KEY (rate_id, position)
);
CREATE TABLE quotation (
    id UUID PRIMARY KEY,
    rate_id UUID NOT NULL REFERENCES freight_rate(id),
    snapshot JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
