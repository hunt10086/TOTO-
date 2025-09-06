-- user ddl
CREATE TABLE `user` (
                        `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
                        `user_account` varchar(256) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '账号',
                        `user_password` varchar(256) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '密码',
                        `user_name` varchar(256) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用户昵称',
                        `user_avatar` varchar(1024) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用户头像',
                        `user_profile` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用户简介',
                        `user_role` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'user' COMMENT '用户角色：user/admin',
                        `edit_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '编辑时间',
                        `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                        `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                        `is_delete` tinyint NOT NULL DEFAULT '0' COMMENT '是否删除',
                        `is_vip` tinyint NOT NULL DEFAULT '0' COMMENT '是否是VIP：0-否，1-是',
                        `email` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '邮箱',
                        PRIMARY KEY (`id`),
                        UNIQUE KEY `uk_userAccount` (`user_account`),
                        UNIQUE KEY `email_unique` (`email`),
                        KEY `idx_userName` (`user_name`)
) ENGINE=InnoDB AUTO_INCREMENT=1963860135838793730 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户';

-- space_user ddl
CREATE TABLE `space_user` (
                              `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
                              `space_id` bigint NOT NULL COMMENT '空间 id',
                              `user_id` bigint NOT NULL COMMENT '用户 id',
                              `space_role` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT 'viewer' COMMENT '空间角色：viewer/editor/admin',
                              `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                              `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                              PRIMARY KEY (`id`),
                              UNIQUE KEY `uk_spaceId_userId` (`space_id`,`user_id`),
                              KEY `idx_spaceId` (`space_id`),
                              KEY `idx_userId` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='空间用户关联';

-- space ddl
CREATE TABLE `space` (
                         `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
                         `space_name` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '空间名称',
                         `space_level` int DEFAULT '0' COMMENT '空间级别：0-普通版 1-专业版 2-旗舰版',
                         `max_size` bigint DEFAULT '0' COMMENT '空间图片的最大总大小',
                         `max_count` bigint DEFAULT '0' COMMENT '空间图片的最大数量',
                         `total_size` bigint DEFAULT '0' COMMENT '当前空间下图片的总大小',
                         `total_count` bigint DEFAULT '0' COMMENT '当前空间下的图片数量',
                         `user_id` bigint NOT NULL COMMENT '创建用户 id',
                         `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                         `edit_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '编辑时间',
                         `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                         `is_delete` tinyint NOT NULL DEFAULT '0' COMMENT '是否删除',
                         `space_type` int NOT NULL DEFAULT '0' COMMENT '空间类型：0-私有 1-团队',
                         PRIMARY KEY (`id`),
                         KEY `idx_userId` (`user_id`),
                         KEY `idx_spaceName` (`space_name`),
                         KEY `idx_spaceLevel` (`space_level`),
                         KEY `idx_spaceType` (`space_type`)
) ENGINE=InnoDB AUTO_INCREMENT=1963814999809396738 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='空间';

-- picture ddl
CREATE TABLE `picture` (
                           `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
                           `url` varchar(512) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '图片 url',
                           `origin_url` varchar(512) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '原图url',
                           `name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '图片名称',
                           `introduction` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '简介',
                           `category` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '分类',
                           `tags` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '标签（JSON 数组）',
                           `pic_size` bigint DEFAULT NULL COMMENT '图片体积',
                           `pic_width` int DEFAULT NULL COMMENT '图片宽度',
                           `pic_height` int DEFAULT NULL COMMENT '图片高度',
                           `pic_scale` double DEFAULT NULL COMMENT '图片宽高比例',
                           `pic_format` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '图片格式',
                           `user_id` bigint NOT NULL COMMENT '创建用户 id',
                           `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                           `edit_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '编辑时间',
                           `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                           `is_delete` tinyint NOT NULL DEFAULT '0' COMMENT '是否删除',
                           `review_status` int NOT NULL DEFAULT '0' COMMENT '审核状态：0-待审核; 1-通过; 2-拒绝',
                           `review_message` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '审核信息',
                           `reviewer_id` bigint DEFAULT NULL COMMENT '审核人 ID',
                           `review_time` datetime DEFAULT NULL COMMENT '审核时间',
                           `space_id` bigint DEFAULT NULL COMMENT '空间 id（为空表示公共空间）',
                           `thumbnail_url` varchar(512) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '缩略图 url',
                           PRIMARY KEY (`id`),
                           KEY `idx_name` (`name`),
                           KEY `idx_introduction` (`introduction`),
                           KEY `idx_category` (`category`),
                           KEY `idx_tags` (`tags`),
                           KEY `idx_userId` (`user_id`),
                           KEY `idx_reviewStatus` (`review_status`),
                           KEY `idx_spaceId` (`space_id`),
                           KEY `idx_id` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=1963841451103678466 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图片';


-- user_vip_info ddl
CREATE TABLE `user_vip_info` (
                                 `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
                                 `user_id` bigint NOT NULL COMMENT '用户ID',
                                 `is_vip` tinyint NOT NULL DEFAULT '0' COMMENT '是否是VIP：0-否，1-是',
                                 `vip_level` int NOT NULL DEFAULT '0' COMMENT 'VIP等级',
                                 `start_time` datetime DEFAULT NULL COMMENT 'VIP开始时间',
                                 `expire_time` datetime DEFAULT NULL COMMENT 'VIP过期时间',
                                 `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                 `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                 `is_delete` tinyint NOT NULL DEFAULT '0' COMMENT '是否删除',
                                 PRIMARY KEY (`id`),
                                 UNIQUE KEY `uk_userId` (`user_id`),
                                 KEY `idx_vipStatus` (`is_vip`),
                                 KEY `idx_vipExpire` (`expire_time`),
                                 CONSTRAINT `fk_userVipInfo_userId` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户VIP信息';

-- vip_redemption_codes ddl
CREATE TABLE `vip_redemption_codes` (
                                        `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT 'id',
                                        `vip_code` varchar(32) NOT NULL COMMENT '兑换码',
                                        `is_used` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否使用',
                                        `user_id` bigint unsigned DEFAULT NULL COMMENT '使用的用户',
                                        PRIMARY KEY (`id`),
                                        UNIQUE KEY `vip_code` (`vip_code`)
) ENGINE=InnoDB AUTO_INCREMENT=1963858402995650563 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;