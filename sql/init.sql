CREATE DATABASE IF NOT EXISTS api_platform
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE api_platform;

CREATE TABLE IF NOT EXISTS `user`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`    VARCHAR(64)  NOT NULL COMMENT '用户名',
    `password`    VARCHAR(255) NOT NULL COMMENT '密码',
    `role`        VARCHAR(32)  NOT NULL DEFAULT 'USER' COMMENT '角色 USER/ADMIN',
    `access_key`  VARCHAR(64)  NOT NULL COMMENT 'AccessKey',
    `secret_key`  VARCHAR(64)  NOT NULL COMMENT 'SecretKey',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '0禁用 1正常',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_delete`   TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    UNIQUE KEY `uk_access_key` (`access_key`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS `interface_info`
(
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '接口ID',
    `name`            VARCHAR(128) NOT NULL COMMENT '接口名称',
    `description`     VARCHAR(512)          DEFAULT NULL COMMENT '接口描述',
    `request_path`    VARCHAR(255) NOT NULL COMMENT '对外请求路径',
    `target_url`      VARCHAR(512) NOT NULL COMMENT '实际目标地址',
    `method`          VARCHAR(16)  NOT NULL COMMENT 'GET POST PUT DELETE',
    `request_header`  TEXT                  DEFAULT NULL COMMENT '请求头定义(JSON)',
    `request_params`  TEXT                  DEFAULT NULL COMMENT '请求参数定义(JSON)',
    `response_header` TEXT                  DEFAULT NULL COMMENT '响应头定义(JSON)',
    `response_params` TEXT                  DEFAULT NULL COMMENT '响应参数与示例(JSON)',
    `status`          TINYINT      NOT NULL DEFAULT 0 COMMENT '0草稿 1发布',
    `user_id`         BIGINT       NOT NULL COMMENT '创建者',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_delete`       TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_path_method` (`request_path`, `method`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS `user_interface_info`
(
    `id`           BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`      BIGINT   NOT NULL COMMENT '调用用户ID',
    `interface_id` BIGINT   NOT NULL COMMENT '接口ID',
    `total_num`    INT      NOT NULL DEFAULT 0 COMMENT '累计调用次数',
    `left_num`     INT      NOT NULL DEFAULT 0 COMMENT '剩余调用次数',
    `status`       TINYINT  NOT NULL DEFAULT 1 COMMENT '0禁用 1正常',
    `create_time`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_delete`    TINYINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_interface` (`user_id`, `interface_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS `api_invoke_log`
(
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `request_id`   VARCHAR(64)  NOT NULL COMMENT '全局请求追踪ID',
    `user_id`      BIGINT                DEFAULT NULL COMMENT '调用用户ID',
    `access_key`   VARCHAR(64)           DEFAULT NULL COMMENT '调用AccessKey',
    `interface_id` BIGINT                DEFAULT NULL COMMENT '命中的接口ID',
    `request_path` VARCHAR(255) NOT NULL COMMENT '对外请求路径',
    `method`       VARCHAR(16)  NOT NULL COMMENT 'HTTP方法',
    `status_code`  INT          NOT NULL COMMENT 'HTTP响应状态码',
    `cost_ms`      BIGINT       NOT NULL DEFAULT 0 COMMENT '总耗时(毫秒)',
    `client_ip`    VARCHAR(64)           DEFAULT NULL COMMENT '客户端IP',
    `error_msg`    VARCHAR(512)          DEFAULT NULL COMMENT '异常或拦截说明',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_request_id` (`request_id`),
    KEY `idx_user_time` (`user_id`, `create_time`),
    KEY `idx_interface_time` (`interface_id`, `create_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;
