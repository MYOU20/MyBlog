-- 文章图片表
CREATE TABLE IF NOT EXISTS `blog_article_image` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `article_id` BIGINT NOT NULL COMMENT '文章ID',
  `image_url` VARCHAR(500) NOT NULL COMMENT '图片URL路径',
  `image_path` VARCHAR(500) NOT NULL COMMENT '图片本地存储路径',
  `original_filename` VARCHAR(255) DEFAULT NULL COMMENT '原始文件名',
  `file_size` BIGINT DEFAULT NULL COMMENT '文件大小（字节）',
  `width` INT DEFAULT NULL COMMENT '图片宽度（像素）',
  `height` INT DEFAULT NULL COMMENT '图片高度（像素）',
  `upload_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_article_id` (`article_id`),
  KEY `idx_image_url` (`image_url`(255))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章图片表';



































