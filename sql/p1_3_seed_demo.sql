-- =====================================================================
-- P1-3 演示数据（仅用于本地开发/演示库，会清空相关表后重建）
-- 包含：品牌、参数模板、参数项（含官方选项 options_json）、3 个已上架商品、
--       商品参数值、标签、商品-标签关联
-- 用法：在 sql 目录下执行  mysql -u root -p < p1_3_seed_demo.sql
-- =====================================================================
USE digital_mall;

DELETE FROM pms_spu_param_value;
DELETE FROM pms_spu_tag;
DELETE FROM pms_tag;
DELETE FROM pms_spu;
DELETE FROM pms_param_item;
DELETE FROM pms_param_template;
DELETE FROM pms_brand;

-- 品牌
INSERT INTO pms_brand (id, name) VALUES
(1, '华为'), (2, '小米'), (3, '联想');

-- 参数模板（手机数码=1、智能手机=2 各一套）
INSERT INTO pms_param_template (id, category_id, name) VALUES
(1, 1, '手机参数模板'),
(2, 2, '智能手机参数模板');

-- 参数项：options_json 是平台预定义的官方选项
INSERT INTO pms_param_item (id, template_id, name, is_generic, options_json) VALUES
(1, 1, '芯片',     1, '["骁龙8 Gen2","天玑9200","A17 Pro"]'),
(2, 1, '电池容量', 1, '["5000mAh","6000mAh"]'),
(3, 1, '屏幕尺寸', 1, '["6.1英寸","6.7英寸"]'),
(4, 1, '网络制式', 1, '["5G","4G"]'),
(5, 2, '芯片',     1, '["骁龙8 Gen2","天玑9200","A17 Pro"]'),
(6, 2, '电池容量', 1, '["5000mAh","6000mAh"]'),
(7, 2, '屏幕尺寸', 1, '["6.1英寸","6.7英寸"]'),
(8, 2, '网络制式', 1, '["5G","4G"]');

-- 商品（audit_status=1 已通过，status=1 已上架）
INSERT INTO pms_spu (id, shop_id, category_id, brand_id, name, subtitle, min_price, max_price, sales, audit_status, status) VALUES
(1, 1, 2, 1, '华为 Mate 60 Pro',   '旗舰 5G 手机',        6499.00,  7999.00, 120, 1, 1),
(2, 1, 2, 2, '小米 14 Pro',        '骁龙8 Gen2 旗舰',     4999.00,  5999.00,  90, 1, 1),
(3, 1, 3, 3, '联想拯救者 Y9000P',  '游戏本 高性能',       8999.00, 12999.00,  30, 1, 1);

-- 商品参数值（spu1 的芯片是自定义值，spu2 的芯片是官方选项值）
INSERT INTO pms_spu_param_value (spu_id, param_item_id, param_value) VALUES
(1, 5, '麒麟9000s'),
(1, 6, '5000mAh'),
(1, 7, '6.7英寸'),
(1, 8, '5G'),
(2, 5, '骁龙8 Gen2'),
(2, 6, '4880mAh'),
(2, 7, '6.7英寸'),
(2, 8, '5G'),
(3, 5, '酷睿i9-14900HX'),
(3, 7, '16英寸');

-- 标签（source_type: 1=官方参数值 2=自定义参数值 3=特点标签）
INSERT INTO pms_tag (id, name, source_type) VALUES
(1, '骁龙8 Gen2', 1),
(2, '麒麟9000s',  2),
(3, '5G',         1),
(4, '大电池',     3),
(5, '旗舰',       3),
(6, '游戏本',     3),
(7, '高性能',     3);

-- 商品-标签关联
INSERT INTO pms_spu_tag (spu_id, tag_id) VALUES
(1, 2), (1, 3), (1, 5),
(2, 1), (2, 3), (2, 4), (2, 5),
(3, 6), (3, 7);
