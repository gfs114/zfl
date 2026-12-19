-- 拾光约拍 演示种子数据（需先执行 init_shiguang_photo.sql）
-- 所有演示账号密码统一为：123456（BCrypt 加密存储）
-- 用法：mysql -uroot -p shiguang_photo_db < sql/seed_demo_data.sql

USE shiguang_photo_db;

-- ============ 用户（id 1-6） ============
-- 密码均为 123456 的 BCrypt 哈希
INSERT INTO sys_user (id, username, password, nickname, phone, status) VALUES
(1, 'admin',    '$2a$10$NVmzWeRT4332DdQ227FyQurTf8lXdO6yTuRcD9TRXSAQZnTwSD65e', '平台管理员', '13800000000', 1),
(2, 'photo01',  '$2a$10$NVmzWeRT4332DdQ227FyQurTf8lXdO6yTuRcD9TRXSAQZnTwSD65e', '林深摄影',   '13800000001', 1),
(3, 'photo02',  '$2a$10$NVmzWeRT4332DdQ227FyQurTf8lXdO6yTuRcD9TRXSAQZnTwSD65e', '光影纪实',   '13800000002', 1),
(4, 'photo03',  '$2a$10$NVmzWeRT4332DdQ227FyQurTf8lXdO6yTuRcD9TRXSAQZnTwSD65e', '墨韵国风',   '13800000003', 1),
(5, 'client01', '$2a$10$NVmzWeRT4332DdQ227FyQurTf8lXdO6yTuRcD9TRXSAQZnTwSD65e', '陈小拍',     '13800000004', 1),
(6, 'client02', '$2a$10$NVmzWeRT4332DdQ227FyQurTf8lXdO6yTuRcD9TRXSAQZnTwSD65e', '林小光',     '13800000005', 1);

-- ============ 用户角色分配 ============
INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN sys_role r ON r.role_code = 'ROLE_ADMIN' WHERE u.username = 'admin';
INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN sys_role r ON r.role_code = 'ROLE_PHOTOGRAPHER' WHERE u.username IN ('photo01','photo02','photo03');
INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN sys_role r ON r.role_code = 'ROLE_USER' WHERE u.username IN ('client01','client02');

-- ============ 摄影师档案（均已通过审核，id 1-3 对应 user 2/3/4） ============
INSERT INTO photographer_profiles (id, user_id, city, style_tags, bio, equipment_desc, audit_status, completed_orders, avg_rating, credit_score) VALUES
(1, 2, '福州', '日系,胶片,毕业照', '八年独立摄影，擅长自然光日系胶片风格，毕业照/写真约拍。', 'Sony A7M4 + 35mm F1.4 GM', 1, 0, 5.00, 100),
(2, 3, '福州', '毕业照,纪实,校园', '专注毕业季校园纪实跟拍，记录最真实的青春瞬间。', 'Canon R6 + 24-70mm F2.8', 1, 0, 5.00, 100),
(3, 4, '厦门', '新中式,国风,汉服', '新中式国风美学摄影，园林庭院汉服写真，注重意境与构图。', 'Nikon Z7II + 85mm F1.8', 1, 0, 5.00, 100);

-- ============ 约拍套餐（均已上架，id 1-6） ============
INSERT INTO photo_packages (id, photographer_id, title, style_tag, price, duration_hours, raw_photo_count, retouch_count, extra_photo_price, max_revision_times, description, audit_status) VALUES
(1, 1, '法式海边胶片双人写真', '日系胶片', 599.00, 2.0, 60, 9, 25.00, 2, '含双人造型指导、海边外景拍摄，保底60张底片，含9张精修。', 1),
(2, 1, '城市日系情绪个人写真', '日系', 399.00, 1.5, 40, 6, 20.00, 2, '城市街景日系情绪风，保底40张底片，含6张精修。', 1),
(3, 2, '毕业季校园纪实跟拍', '毕业纪实', 499.00, 2.0, 80, 9, 15.00, 3, '校园多场景跟拍，保底80张底片，含9张精修。', 1),
(4, 2, '闺蜜毕业合影纪实', '毕业纪实', 699.00, 2.5, 100, 12, 15.00, 2, '闺蜜/宿舍合影纪实，保底100张底片，含12张精修。', 1),
(5, 3, '新中式国风园林写真', '新中式', 699.00, 2.0, 60, 9, 30.00, 2, '园林外景新中式写真，保底60张底片，含9张精修。', 1),
(6, 3, '汉服古风庭院写真', '古风', 899.00, 3.0, 80, 12, 30.00, 3, '庭院汉服古风写真，保底80张底片，含12张精修。', 1);

-- ============ 摄影师档期（未来 14 天，上午/下午均可约） ============
INSERT INTO booking_slots (photographer_id, shoot_date, time_slot, slot_status)
SELECT p.id, CURDATE() + INTERVAL d.n DAY, ts.slot, 'AVAILABLE'
FROM photographer_profiles p
CROSS JOIN (
  SELECT 0 n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
  UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9
  UNION ALL SELECT 10 UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13
) d
CROSS JOIN (SELECT 'MORNING' slot UNION ALL SELECT 'AFTERNOON') ts;

-- ============ 示范订单（覆盖待接单 / 已完成 / 申诉中 / 待支付） ============

-- 订单1：PENDING_ACCEPT（client01 已托管，photo01 待接单，可演示接单/拒单释档）
SET @slot1 = (SELECT id FROM booking_slots WHERE photographer_id=1 AND shoot_date=CURDATE()+INTERVAL 2 DAY AND time_slot='MORNING' LIMIT 1);
INSERT INTO shoot_orders (order_no, client_id, photographer_id, package_id, slot_id, shoot_date, time_slot, shoot_location, client_note, base_amount, included_retouch_count, extra_photo_price, total_amount, pay_status, order_status, max_revision_times)
VALUES ('SGDEMO0001', 5, 1, 1, @slot1, CURDATE()+INTERVAL 2 DAY, 'MORNING', '福州烟台山历史风貌区', '想要日系胶片感，下午逆光。', 599.00, 9, 25.00, 599.00, 'ESCROWED', 'PENDING_ACCEPT', 2);
SET @order1 = LAST_INSERT_ID();
UPDATE booking_slots SET slot_status='LOCKED', order_id=@order1 WHERE id=@slot1;
INSERT INTO order_status_logs (order_id, from_status, to_status, operator_id, operator_role, remark) VALUES
(@order1, NULL, 'PENDING_PAY', 5, 'USER', '客户下单并锁定档期'),
(@order1, 'PENDING_PAY', 'PENDING_ACCEPT', 5, 'USER', '客户完成模拟托管支付');

-- 订单2：COMPLETED（client01 已验收，可演示发表评价）
SET @slot2 = (SELECT id FROM booking_slots WHERE photographer_id=1 AND shoot_date=CURDATE()+INTERVAL 3 DAY AND time_slot='AFTERNOON' LIMIT 1);
INSERT INTO shoot_orders (order_no, client_id, photographer_id, package_id, slot_id, shoot_date, time_slot, shoot_location, client_note, base_amount, included_retouch_count, extra_photo_price, selected_retouch_count, total_amount, pay_status, order_status, max_revision_times, completed_at)
VALUES ('SGDEMO0002', 5, 1, 2, @slot2, CURDATE()+INTERVAL 3 DAY, 'AFTERNOON', '福州三坊七巷', '城市日系情绪风。', 399.00, 6, 20.00, 6, 399.00, 'SETTLED', 'COMPLETED', 2, NOW());
SET @order2 = LAST_INSERT_ID();
UPDATE booking_slots SET slot_status='LOCKED', order_id=@order2 WHERE id=@slot2;
INSERT INTO order_status_logs (order_id, from_status, to_status, operator_id, operator_role, remark) VALUES
(@order2, NULL, 'PENDING_PAY', 5, 'USER', '客户下单并锁定档期'),
(@order2, 'PENDING_PAY', 'PENDING_ACCEPT', 5, 'USER', '客户完成模拟托管支付'),
(@order2, 'PENDING_ACCEPT', 'ACCEPTED', 2, 'PHOTOGRAPHER', '摄影师接单'),
(@order2, 'ACCEPTED', 'SHOT_DONE', 2, 'PHOTOGRAPHER', '摄影师标记线下拍摄完成'),
(@order2, 'SHOT_DONE', 'SELECTING', 2, 'PHOTOGRAPHER', '摄影师提交底片，待客户选片'),
(@order2, 'SELECTING', 'RETOUCHING', 5, 'USER', '客户选定精修 6 张，未超套餐含精修数'),
(@order2, 'RETOUCHING', 'PENDING_ACCEPTANCE', 2, 'PHOTOGRAPHER', '摄影师提交精修成片，待客户验收'),
(@order2, 'PENDING_ACCEPTANCE', 'COMPLETED', 5, 'USER', '客户确认验收，订单结算完成');
UPDATE photographer_profiles SET completed_orders = 1 WHERE id = 1;

-- 订单3：DISPUTED + OPEN 纠纷（client02 申诉 photo02，可演示管理员仲裁）
SET @slot3 = (SELECT id FROM booking_slots WHERE photographer_id=2 AND shoot_date=CURDATE()+INTERVAL 4 DAY AND time_slot='MORNING' LIMIT 1);
INSERT INTO shoot_orders (order_no, client_id, photographer_id, package_id, slot_id, shoot_date, time_slot, shoot_location, client_note, base_amount, included_retouch_count, extra_photo_price, total_amount, pay_status, order_status, max_revision_times)
VALUES ('SGDEMO0003', 6, 2, 3, @slot3, CURDATE()+INTERVAL 4 DAY, 'MORNING', '福建师范大学旗山校区', '毕业照跟拍。', 499.00, 9, 15.00, 499.00, 'ESCROWED', 'DISPUTED', 3);
SET @order3 = LAST_INSERT_ID();
UPDATE booking_slots SET slot_status='LOCKED', order_id=@order3 WHERE id=@slot3;
INSERT INTO order_status_logs (order_id, from_status, to_status, operator_id, operator_role, remark) VALUES
(@order3, NULL, 'PENDING_PAY', 6, 'USER', '客户下单并锁定档期'),
(@order3, 'PENDING_PAY', 'PENDING_ACCEPT', 6, 'USER', '客户完成模拟托管支付'),
(@order3, 'PENDING_ACCEPT', 'ACCEPTED', 3, 'PHOTOGRAPHER', '摄影师接单'),
(@order3, 'ACCEPTED', 'DISPUTED', 6, 'USER', '发起纠纷申诉（DELIVERY_DELAY）：摄影师拍摄当天爽约未到场');
INSERT INTO order_disputes (order_id, applicant_id, applicant_role, reason_type, description, dispute_status)
VALUES (@order3, 6, 'USER', 'DELIVERY_DELAY', '约定拍摄日摄影师未提前沟通即爽约，导致毕业合影无法按期完成，申请退款。', 'OPEN');

-- 订单4：PENDING_PAY（client02 待支付，可演示支付/取消释档）
SET @slot4 = (SELECT id FROM booking_slots WHERE photographer_id=3 AND shoot_date=CURDATE()+INTERVAL 5 DAY AND time_slot='AFTERNOON' LIMIT 1);
INSERT INTO shoot_orders (order_no, client_id, photographer_id, package_id, slot_id, shoot_date, time_slot, shoot_location, client_note, base_amount, included_retouch_count, extra_photo_price, total_amount, pay_status, order_status, max_revision_times)
VALUES ('SGDEMO0004', 6, 3, 5, @slot4, CURDATE()+INTERVAL 5 DAY, 'AFTERNOON', '厦门园博苑', '新中式园林写真。', 699.00, 9, 30.00, 699.00, 'UNPAID', 'PENDING_PAY', 2);
SET @order4 = LAST_INSERT_ID();
UPDATE booking_slots SET slot_status='LOCKED', order_id=@order4 WHERE id=@slot4;
INSERT INTO order_status_logs (order_id, from_status, to_status, operator_id, operator_role, remark) VALUES
(@order4, NULL, 'PENDING_PAY', 6, 'USER', '客户下单并锁定档期');