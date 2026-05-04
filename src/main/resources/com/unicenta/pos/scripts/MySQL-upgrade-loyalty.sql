-- Migration: loyalty_points + promotions table (MySQL / MariaDB)
-- Run once on existing installations upgrading to this version.

ALTER TABLE `customers`
    ADD COLUMN IF NOT EXISTS `loyalty_points` int default '0';

CREATE TABLE IF NOT EXISTS `promotions` (
    `id` varchar(255) NOT NULL,
    `name` varchar(255) NOT NULL,
    `type` varchar(50) NOT NULL,
    `value` double NOT NULL default '0',
    `minamount` double NOT NULL default '0',
    `product_id` varchar(255) default NULL,
    `category_id` varchar(255) default NULL,
    `active` tinyint(1) NOT NULL default '1',
    `start_date` datetime default NULL,
    `end_date` datetime default NULL,
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=DYNAMIC;
