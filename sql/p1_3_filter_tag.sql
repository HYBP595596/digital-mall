-- =====================================================================
-- P1-3 筛选与标签：DDL
-- 说明：ALTER TABLE 不是幂等的，重复执行会报 "Duplicate column"，请只执行一次
-- 用法：在 sql 目录下执行  mysql -u root -p < p1_3_filter_tag.sql
-- =====================================================================
USE digital_mall;

-- ---------- 1. 参数项增加「官方选项枚举」 ----------
ALTER TABLE pms_param_item
  ADD COLUMN options_json JSON NULL COMMENT '平台预定义选项值，如 ["骁龙8","天玑9200"]';

-- ---------- 2. 全局标签表（name 全局唯一） ----------
CREATE TABLE IF NOT EXISTS pms_tag (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(50) NOT NULL COMMENT '标签名，全局唯一',
  source_type TINYINT NOT NULL DEFAULT 3 COMMENT '1=官方参数值 2=商家自定义参数值 3=商家特点标签',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全局标签';

-- ---------- 3. 商品-标签关联表 ----------
CREATE TABLE IF NOT EXISTS pms_spu_tag (
  id BIGINT NOT NULL AUTO_INCREMENT,
  spu_id BIGINT NOT NULL,
  tag_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_spu_tag (spu_id, tag_id),
  KEY idx_tag (tag_id),
  KEY idx_spu (spu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品标签关联';
