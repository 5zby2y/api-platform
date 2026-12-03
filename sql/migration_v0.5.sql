-- v0.4 -> v0.5 增量升级脚本：新增开放 API 调用日志表
USE api_platform;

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
