-- P1-8 退款审核（多方协商）：oms_refund_record 增量 DDL
-- ⚠️ 仅用于开发/演示库；每个库执行一次（重复执行会报 Duplicate column/key）。
-- 执行顺序：digital_mall_schema.sql（新库）→ 本脚本 → 再启动含 P1-8 代码的后端包。
-- 注意：OmsRefundRecord 实体新增 4 列后，订单详情 buildDetail 会查询退款记录，
-- 未先执行本脚本就启动新包会导致订单详情 SQL 报 Unknown column（不只是退款接口）。
USE digital_mall;

ALTER TABLE oms_refund_record
  ADD COLUMN prev_sub_status TINYINT NULL COMMENT '申请前子单状态（拒绝/撤销时回退）',
  ADD COLUMN merchant_reply VARCHAR(255) NULL COMMENT '商家审核回复',
  ADD COLUMN appeal_reason VARCHAR(255) NULL COMMENT '买家申诉理由',
  ADD COLUMN admin_reply VARCHAR(255) NULL COMMENT '管理员裁决回复',
  MODIFY COLUMN status TINYINT DEFAULT 0 COMMENT '0待商家审核 1商家同意 2商家拒绝 3待平台介入 4平台同意 5平台拒绝 6已关闭',
  ADD KEY idx_sub_order_no (sub_order_no),
  ADD KEY idx_status (status);
