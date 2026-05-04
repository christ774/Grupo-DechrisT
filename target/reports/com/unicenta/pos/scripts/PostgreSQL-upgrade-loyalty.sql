-- Migration: loyalty_points + promotions table (PostgreSQL)
-- Run once on existing installations upgrading to this version.

ALTER TABLE customers
    ADD COLUMN IF NOT EXISTS loyalty_points integer DEFAULT 0;

CREATE TABLE IF NOT EXISTS promotions (
    id varchar(255) NOT NULL,
    name varchar(255) NOT NULL,
    type varchar(50) NOT NULL,
    value double precision NOT NULL DEFAULT 0,
    minamount double precision NOT NULL DEFAULT 0,
    product_id varchar(255) default NULL,
    category_id varchar(255) default NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    start_date timestamp default NULL,
    end_date timestamp default NULL,
    PRIMARY KEY (id)
);
