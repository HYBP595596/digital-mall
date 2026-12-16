-- =====================================================================
-- 初始化默认账户：管理员 / 商家 / 普通用户 各一个，id 固定 1 / 2 / 3
-- 密码统一 123456（BCrypt 加密存储）
-- 说明：执行会清空 sys_user、sys_user_role 后重建（sys_role 角色表不动）
-- 用法：mysql -u root -p digital_mall < sql/seed_default_accounts.sql
-- =====================================================================
USE digital_mall;

-- 1. 清理旧账号及其角色绑定
DELETE FROM sys_user_role;
DELETE FROM sys_user;

-- 2. 重建三个默认账号（id 固定为 1 / 2 / 3，便于演示时直接按 id 说明）
--    password 为 123456 的 BCrypt 密文
INSERT INTO sys_user (id, username, password, nickname, status) VALUES
(1, 'admin',    '$2a$10$vvnF.JFALNZb923FyB8gdOvOx3aE.kCn1PVsGRzzKcuD4RZuibUAm', '管理员',   1),
(2, 'merchant', '$2a$10$vvnF.JFALNZb923FyB8gdOvOx3aE.kCn1PVsGRzzKcuD4RZuibUAm', '商家',     1),
(3, 'user',     '$2a$10$vvnF.JFALNZb923FyB8gdOvOx3aE.kCn1PVsGRzzKcuD4RZuibUAm', '普通用户', 1);

-- 3. 绑定角色（按 role_code 查 role_id，不硬编码角色 id）
INSERT INTO sys_user_role (user_id, role_id)
SELECT 1, id FROM sys_role WHERE role_code = 'ADMIN'
UNION ALL
SELECT 2, id FROM sys_role WHERE role_code = 'MERCHANT'
UNION ALL
SELECT 3, id FROM sys_role WHERE role_code = 'USER';
