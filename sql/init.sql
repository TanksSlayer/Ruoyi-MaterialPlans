CREATE DATABASE IF NOT EXISTS purchase_plan DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE purchase_plan;

CREATE TABLE IF NOT EXISTS purchase_plan (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  plan_no VARCHAR(32) NOT NULL UNIQUE,
  title VARCHAR(200) NOT NULL,
  department VARCHAR(100) NOT NULL,
  applicant VARCHAR(100) NOT NULL,
  budget DECIMAL(18,2) NOT NULL DEFAULT 0,
  detail TEXT NOT NULL,
  attachment_url VARCHAR(1000),
  status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
  review_comment VARCHAR(500),
  created_by VARCHAR(100) NOT NULL,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  INDEX idx_purchase_plan_status (status),
  INDEX idx_purchase_plan_created_at (created_at)
);

INSERT INTO purchase_plan (plan_no,title,department,applicant,budget,detail,attachment_url,status,created_by,created_at,updated_at)
VALUES ('PP202601010001','办公耗材采购示例','综合部','admin',5000.00,'打印纸、硒鼓等办公耗材','', 'DRAFT','admin',NOW(),NOW())
ON DUPLICATE KEY UPDATE plan_no=plan_no;
