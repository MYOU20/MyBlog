-- 为 blog_article 表添加 image_paths 字段
-- 用于存储文章中使用的所有图片URL（JSON格式）

ALTER TABLE `blog_article` 
ADD COLUMN `image_paths` TEXT DEFAULT NULL COMMENT '文章图片路径列表（JSON格式，存储文章中使用的所有图片URL）' 
AFTER `cover_image`;


































