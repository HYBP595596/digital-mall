-- =====================================================================
-- 回填：给所有「已注册但没有任何角色绑定」的用户补 USER 角色
-- 幂等：可重复执行（LEFT JOIN ... ur.id IS NULL，已绑定的用户不会重复插入）
-- 用法：mysql -u root -p digital_mall < sql/backfill_user_role.sql
-- =====================================================================
USE digital_mall;

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id
FROM sys_user u
CROSS JOIN sys_role r
LEFT JOIN sys_user_role ur ON ur.user_id = u.id
WHERE u.deleted = 0
  AND r.role_code = 'USER'
  AND r.deleted = 0
  AND ur.id IS NULL;
