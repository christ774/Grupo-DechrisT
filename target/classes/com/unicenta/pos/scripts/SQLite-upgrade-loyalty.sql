-- Migration: loyalty_points + promotions table (SQLite)
-- Run once on existing installations upgrading to this version.
-- SQLite ALTER TABLE ADD COLUMN does not support IF NOT EXISTS; it will fail silently if the column already exists in most tools.

ALTER TABLE customers ADD COLUMN loyalty_points integer default 0;

CREATE TABLE IF NOT EXISTS promotions (
     id text NOT NULL,
     name text NOT NULL,
     type text NOT NULL,
     value real NOT NULL default 0,
     minamount real NOT NULL default 0,
     product_id text default NULL,
     category_id text default NULL,
     active integer NOT NULL default 1,
     start_date datetime default NULL,
     end_date datetime default NULL,
    PRIMARY KEY (id)
);
