-- =====================================================================
-- P1-5 演示数据：收货地址（user=3 / admin=1 / merchant=2 各 1 条默认地址）
-- 幂等：先删显式 id 1~3 再插入；仅用于开发/演示库
-- 依赖：seed_default_accounts.sql（账号 id 1/2/3）
-- 用法：在 sql 目录下执行  mysql -u root -p < p1_5_seed_address.sql
-- =====================================================================
USE digital_mall;

DELETE FROM ums_address WHERE id IN (1, 2, 3);

INSERT INTO ums_address (id, user_id, receiver, phone, province, city, detail_address, is_default) VALUES
  (1, 3, '测试用户', '13800138000', '广东省', '深圳市', '南山区科技园1号', 1),
  (2, 1, '管理员',   '13800138001', '北京市', '北京市', '海淀区中关村1号',   1),
  (3, 2, '商家',     '13800138002', '浙江省', '杭州市', '西湖区文三路1号',   1);
