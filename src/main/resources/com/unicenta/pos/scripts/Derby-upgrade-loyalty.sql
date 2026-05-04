-- Migration: loyalty_points + promotions table (Apache Derby)
-- Run once on existing installations upgrading to this version.
-- Derby does not support IF NOT EXISTS for ALTER TABLE; run manually if column already exists.

ALTER TABLE customers ADD COLUMN loyalty_points int default 0;

CREATE TABLE promotions (
     id varchar(255) NOT NULL,
     name varchar(255) NOT NULL,
     type varchar(50) NOT NULL,
     value double NOT NULL default 0,
     minamount double NOT NULL default 0,
     product_id varchar(255) default NULL,
     category_id varchar(255) default NULL,
     active smallint NOT NULL default 1,
     start_date timestamp default NULL,
     end_date timestamp default NULL,
    PRIMARY KEY (id)
);
