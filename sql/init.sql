CREATE DATABASE IF NOT EXISTS api_platform
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE api_platform;
CREATE TABLE `user`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`    VARCHAR(64)  NOT NULL COMMENT '用户名',
    `password`    VARCHAR(255) NOT NULL COMMENT '密码',
    `access_key`  VARCHAR(64)  NOT NULL COMMENT 'AccessKey',
    `secret_key`  VARCHAR(64)  NOT NULL COMMENT 'SecretKey',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '0禁用 1正常',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    `is_delete`   TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    UNIQUE KEY `uk_access_key` (`access_key`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

CREATE TABLE `interface_info`
(
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '接口ID',
    `name`         VARCHAR(128) NOT NULL COMMENT '接口名称',
    `description`  VARCHAR(512)          DEFAULT NULL COMMENT '接口描述',
    `request_path` VARCHAR(255) NOT NULL COMMENT '对外请求路径',
    `target_url`   VARCHAR(512) NOT NULL COMMENT '实际目标地址',
    `method`       VARCHAR(16)  NOT NULL COMMENT 'GET POST PUT DELETE',
    `status`       TINYINT      NOT NULL DEFAULT 0 COMMENT '0草稿 1发布',
    `user_id`      BIGINT       NOT NULL COMMENT '创建者',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    `is_delete`    TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_path_method` (`request_path`, `method`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;