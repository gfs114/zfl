-- 拾光约拍 数据库初始化脚本（MySQL 8.0+ / utf8mb4）
-- 用法：mysql -uroot -p < sql/init_shiguang_photo.sql

CREATE DATABASE IF NOT EXISTS shiguang_photo_db
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE shiguang_photo_db;

CREATE TABLE sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL UNIQUE,
  password VARCHAR(100) NOT NULL,
  nickname VARCHAR(50) NOT NULL,
  phone VARCHAR(20) NULL,
  email VARCHAR(100) NULL,
  avatar_url VARCHAR(255) NULL,
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

CREATE TABLE sys_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  role_name VARCHAR(50) NOT NULL,
  role_code VARCHAR(50) NOT NULL UNIQUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统角色表';

CREATE TABLE sys_user_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

CREATE TABLE photographer_profiles (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL UNIQUE,
  city VARCHAR(50) NOT NULL,
  style_tags VARCHAR(200) NOT NULL,
  bio VARCHAR(500) NULL,
  equipment_desc VARCHAR(200) NULL,
  cover_url VARCHAR(255) NULL,
  portfolio_urls JSON NULL,
  audit_status TINYINT NOT NULL DEFAULT 0 COMMENT '0待审 1通过 2驳回',
  audit_remark VARCHAR(300) NULL,
  completed_orders INT NOT NULL DEFAULT 0,
  avg_rating DECIMAL(3,2) NOT NULL DEFAULT 5.00,
  credit_score INT NOT NULL DEFAULT 100,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  INDEX idx_photo_city_audit (city, audit_status, avg_rating)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='摄影师认证档案表';

CREATE TABLE photo_packages (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  photographer_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  style_tag VARCHAR(50) NOT NULL,
  price DECIMAL(10,2) NOT NULL,
  duration_hours DECIMAL(3,1) NOT NULL,
  raw_photo_count INT NOT NULL,
  retouch_count INT NOT NULL,
  extra_photo_price DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  max_revision_times TINYINT NOT NULL DEFAULT 2,
  description TEXT NULL,
  cover_url VARCHAR(255) NULL,
  audit_status TINYINT NOT NULL DEFAULT 0 COMMENT '0待审 1上架 2驳回 3下架',
  audit_remark VARCHAR(300) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  INDEX idx_pkg_photographer (photographer_id, audit_status),
  INDEX idx_pkg_style_price (style_tag, audit_status, price)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='约拍套餐表';

CREATE TABLE booking_slots (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  photographer_id BIGINT NOT NULL,
  shoot_date DATE NOT NULL,
  time_slot VARCHAR(16) NOT NULL COMMENT 'MORNING / AFTERNOON',
  slot_status VARCHAR(16) NOT NULL DEFAULT 'AVAILABLE' COMMENT 'AVAILABLE / LOCKED / BLOCKED',
  order_id BIGINT NULL,
  version INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_photographer_date_slot (photographer_id, shoot_date, time_slot),
  INDEX idx_slot_query (photographer_id, shoot_date, slot_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='摄影师固定时段档期表';

CREATE TABLE shoot_orders (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_no VARCHAR(32) NOT NULL UNIQUE,
  client_id BIGINT NOT NULL,
  photographer_id BIGINT NOT NULL,
  package_id BIGINT NOT NULL,
  slot_id BIGINT NOT NULL,
  shoot_date DATE NOT NULL,
  time_slot VARCHAR(16) NOT NULL,
  shoot_location VARCHAR(200) NOT NULL,
  client_note VARCHAR(500) NULL,
  base_amount DECIMAL(10,2) NOT NULL,
  included_retouch_count INT NOT NULL,
  extra_photo_price DECIMAL(10,2) NOT NULL,
  selected_retouch_count INT NOT NULL DEFAULT 0,
  extra_retouch_count INT NOT NULL DEFAULT 0,
  extra_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  total_amount DECIMAL(10,2) NOT NULL,
  pay_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID',
  order_status VARCHAR(24) NOT NULL DEFAULT 'PENDING_PAY',
  revision_used TINYINT NOT NULL DEFAULT 0,
  max_revision_times TINYINT NOT NULL DEFAULT 2,
  revision_note VARCHAR(500) NULL,
  completed_at DATETIME NULL,
  version INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  INDEX idx_order_client (client_id, order_status, created_at),
  INDEX idx_order_photographer (photographer_id, order_status, created_at),
  INDEX idx_order_status (order_status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='约拍订单主表';

CREATE TABLE file_info (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  original_name VARCHAR(255) NOT NULL,
  stored_name VARCHAR(255) NOT NULL,
  file_category VARCHAR(32) NOT NULL,
  relative_url VARCHAR(255) NULL,
  file_path VARCHAR(500) NOT NULL,
  file_size BIGINT NOT NULL,
  content_type VARCHAR(100) NOT NULL,
  uploader_id BIGINT NOT NULL,
  upload_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='本地文件元数据表';

CREATE TABLE order_photos (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  photo_type VARCHAR(16) NOT NULL COMMENT 'RAW / RETOUCHED',
  parent_raw_id BIGINT NULL,
  original_file_id BIGINT NOT NULL,
  preview_url VARCHAR(255) NOT NULL,
  is_selected TINYINT NOT NULL DEFAULT 0,
  revision_round TINYINT NOT NULL DEFAULT 1,
  client_comment VARCHAR(300) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  INDEX idx_photo_order_type (order_id, photo_type, is_selected),
  INDEX idx_photo_parent (parent_raw_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单底片与精修成片交付表';

CREATE TABLE order_status_logs (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  from_status VARCHAR(24) NULL,
  to_status VARCHAR(24) NOT NULL,
  operator_id BIGINT NOT NULL,
  operator_role VARCHAR(32) NOT NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_log_order (order_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单状态流转日志表';

CREATE TABLE order_reviews (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_id BIGINT NOT NULL UNIQUE,
  client_id BIGINT NOT NULL,
  photographer_id BIGINT NOT NULL,
  rating TINYINT NOT NULL,
  tags VARCHAR(200) NULL,
  content VARCHAR(500) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  INDEX idx_review_photographer (photographer_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单评价表';

CREATE TABLE order_disputes (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  applicant_id BIGINT NOT NULL,
  applicant_role VARCHAR(20) NOT NULL,
  reason_type VARCHAR(32) NOT NULL,
  description VARCHAR(1000) NOT NULL,
  evidence_urls JSON NULL,
  dispute_status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
  refund_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  credit_penalty INT NOT NULL DEFAULT 0,
  arbitration_result VARCHAR(1000) NULL,
  handler_admin_id BIGINT NULL,
  handled_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_dispute_order (order_id),
  INDEX idx_dispute_status (dispute_status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单纠纷申诉与仲裁表';

-- 初始化角色字典
INSERT INTO sys_role (role_name, role_code) VALUES
  ('约拍客户', 'ROLE_USER'),
  ('独立摄影师', 'ROLE_PHOTOGRAPHER'),
  ('平台管理员', 'ROLE_ADMIN');