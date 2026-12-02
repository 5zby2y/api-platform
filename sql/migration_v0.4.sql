-- v0.3 -> v0.4 增量升级脚本（已有 api_platform 数据库时执行）
USE api_platform;

ALTER TABLE `user`
    ADD COLUMN `role` VARCHAR(32) NOT NULL DEFAULT 'USER' COMMENT '角色 USER/ADMIN' AFTER `password`;

ALTER TABLE `interface_info`
    ADD COLUMN `request_header`  TEXT DEFAULT NULL COMMENT '请求头定义(JSON)' AFTER `method`,
    ADD COLUMN `request_params`  TEXT DEFAULT NULL COMMENT '请求参数定义(JSON)' AFTER `request_header`,
    ADD COLUMN `response_header` TEXT DEFAULT NULL COMMENT '响应头定义(JSON)' AFTER `request_params`,
    ADD COLUMN `response_params` TEXT DEFAULT NULL COMMENT '响应参数与示例(JSON)' AFTER `response_header`;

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
