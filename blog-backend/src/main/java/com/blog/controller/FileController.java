package com.blog.controller;

import com.blog.common.Result;
import com.blog.common.ResultCode;
import com.blog.context.UserContext;
import com.blog.exception.BusinessException;
import com.blog.mapper.ArticleImageMapper;
import com.blog.pojo.entity.ArticleImage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.Set;
import java.util.HashSet;

/**
 * 文件上传控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/files")
@CrossOrigin
public class FileController {
    
    @Value("${file.upload.path:uploads}")
    private String uploadPath;
    
    @Value("${file.upload.url-prefix:/uploads}")
    private String urlPrefix;
    
    @Autowired
    private ArticleImageMapper articleImageMapper;
    
    /**
     * 上传文件（支持图片等，但不解析markdown内容）
     * @param isTemporary 是否为临时文件（编辑文章时上传的，如果取消需要清理）
     * @param articleId 文章ID，如果指定则按文章组织文件夹
     */
    @PostMapping("/upload")
    public Result<FileUploadResponse> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "isTemporary", defaultValue = "false") boolean isTemporary,
            @RequestParam(value = "articleId", required = false) Long articleId,
            @RequestParam(value = "articleName", required = false) String articleName) {
        return handleFileUpload(file, false, isTemporary, articleId, articleName);
    }
    
    /**
     * 清理临时文件
     * 只允许删除临时路径（/uploads/temp/...）的文件，防止误删正式文件
     * @param urls 要清理的文件URL列表，必须是临时路径
     */
    @PostMapping("/cleanup-temp")
    public Result<String> cleanupTempFiles(@RequestBody List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return Result.success("无需清理");
        }
        
        int deletedCount = 0;
        Set<String> processedPaths = new HashSet<>(); // 避免重复处理
        
        for (String url : urls) {
            try {
                // 安全检查：只允许删除临时路径的文件
                if (!url.startsWith(urlPrefix + "/temp/")) {
                    log.warn("拒绝删除非临时文件: {}", url);
                    continue;
                }
                
                // 从URL中提取相对路径
                if (url.startsWith(urlPrefix + "/")) {
                    String relativePath = url.substring(urlPrefix.length() + 1);
                    
                    // URL解码（处理中文路径）
                    try {
                        relativePath = java.net.URLDecoder.decode(relativePath, "UTF-8");
                    } catch (Exception e) {
                        log.warn("URL解码失败: " + relativePath, e);
                    }
                    
                    // 再次验证：确保是临时路径
                    if (!relativePath.startsWith("temp/")) {
                        log.warn("拒绝删除非临时路径: {}", relativePath);
                        continue;
                    }
                    
                    // 避免重复处理
                    if (processedPaths.contains(relativePath)) {
                        continue;
                    }
                    processedPaths.add(relativePath);
                    
                    // 处理Windows路径分隔符
                    relativePath = relativePath.replace("/", File.separator);
                    
                    File file = new File(uploadPath, relativePath);
                    
                    log.info("清理临时文件: URL={}, 相对路径={}, 绝对路径={}, 存在={}", 
                        url, relativePath, file.getAbsolutePath(), file.exists());
                    
                    if (file.exists()) {
                        if (file.isDirectory()) {
                            // 如果是目录，删除整个目录及其内容
                            int count = deleteDirectoryCount(file);
                            deletedCount += count;
                            log.info("清理临时文件夹: {} (删除了 {} 个文件)", url, count);
                        } else if (file.isFile()) {
                            // 如果是文件，删除文件
                            if (file.delete()) {
                                deletedCount++;
                                log.info("清理临时文件成功: {}", url);
                                
                                // 如果文件在images目录下，尝试清理父目录（如果为空）
                                File parentDir = file.getParentFile();
                                if (parentDir != null && parentDir.getName().equals("images")) {
                                    File tempDir = parentDir.getParentFile();
                                    if (tempDir != null && tempDir.exists() && tempDir.isDirectory() && tempDir.getName().startsWith("temp_")) {
                                        File[] files = tempDir.listFiles();
                                        if (files == null || files.length == 0) {
                                            // 临时目录为空，删除整个临时目录
                                            deleteDirectoryCount(tempDir);
                                        } else {
                                            // 检查images目录是否为空
                                            File[] imageFiles = parentDir.listFiles();
                                            if (imageFiles == null || imageFiles.length == 0) {
                                                parentDir.delete();
                                            }
                                        }
                                    }
                                }
                            } else {
                                log.warn("删除临时文件失败: {}", file.getAbsolutePath());
                            }
                        }
                    } else {
                        log.warn("临时文件不存在，跳过: {}", file.getAbsolutePath());
                    }
                }
            } catch (Exception e) {
                log.error("清理临时文件失败: " + url, e);
            }
        }
        
        log.info("临时文件清理完成，共清理 {} 个文件/文件夹", deletedCount);
        return Result.success("已清理 " + deletedCount + " 个临时文件/文件夹");
    }
    
    /**
     * 删除目录并返回删除的文件数
     */
    private int deleteDirectoryCount(File directory) {
        int count = 0;
        if (directory.exists()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        count += deleteDirectoryCount(file);
                    } else {
                        if (file.delete()) {
                            count++;
                        }
                    }
                }
            }
            if (directory.delete()) {
                count++;
            }
        }
        return count;
    }
    
    /**
     * 上传Markdown文件（会解析markdown内容并提取标题和摘要）
     */
    @PostMapping("/upload-markdown")
    public Result<MarkdownArticleResponse> uploadMarkdown(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "articleId", required = false) Long articleId,
            @RequestParam(value = "articleName", required = false) String articleName) {
        String filename = file.getOriginalFilename().toLowerCase();
        
        // 支持上传markdown文件或zip压缩包
        if (filename.endsWith(".md")) {
            return handleMarkdownFile(file);
        } else if (filename.endsWith(".zip")) {
            // 如果没有提供文章名称，从文件名提取（去掉.zip后缀）
            if (articleName == null || articleName.isEmpty()) {
                String originalFilename = file.getOriginalFilename();
                if (originalFilename != null && originalFilename.endsWith(".zip")) {
                    articleName = originalFilename.substring(0, originalFilename.length() - 4);
                } else {
                    articleName = "article_" + System.currentTimeMillis();
                }
            }
            return handleMarkdownZip(file, articleId, articleName);
        } else {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能上传Markdown文件(.md)或压缩包(.zip)");
        }
    }
    
    /**
     * 处理单个Markdown文件
     */
    private Result<MarkdownArticleResponse> handleMarkdownFile(MultipartFile file) {
        // 先上传文件
        Result<FileUploadResponse> uploadResult = handleFileUpload(file, true, false, null, null);
        FileUploadResponse fileResponse = uploadResult.getData();
        
        // 读取Markdown内容
        String markdownContent;
        try {
            markdownContent = new String(file.getBytes(), "UTF-8");
        } catch (IOException e) {
            throw new BusinessException(ResultCode.INTERNAL_SERVER_ERROR, "读取Markdown文件失败: " + e.getMessage());
        }
        
        // 解析Markdown内容，提取标题和摘要
        MarkdownArticleResponse response = parseMarkdown(markdownContent);
        response.setFileUrl(fileResponse.getUrl());
        response.setFilename(fileResponse.getFilename());
        
        return Result.success("Markdown文件上传成功", response);
    }
    
    /**
     * 处理Markdown压缩包（包含markdown文件和图片）
     * @param articleId 文章ID，如果为null则使用临时ID
     * @param articleName 文章名称，用于组织文件夹
     */
    private Result<MarkdownArticleResponse> handleMarkdownZip(MultipartFile zipFile, Long articleId, String articleName) {
        try {
            // 创建临时目录用于解压
            String tempDir = System.getProperty("java.io.tmpdir");
            String extractDir = tempDir + File.separator + "markdown_" + UUID.randomUUID().toString();
            File extractDirFile = new File(extractDir);
            extractDirFile.mkdirs();
            
            try {
                // 解压zip文件
                Map<String, byte[]> files = new HashMap<>();
                String markdownContent = null;
                String markdownFilename = null;
                
                try (ZipInputStream zis = new ZipInputStream(zipFile.getInputStream())) {
                    ZipEntry entry;
                    while ((entry = zis.getNextEntry()) != null) {
                        String entryName = entry.getName();
                        
                        // 跳过目录
                        if (entry.isDirectory()) {
                            continue;
                        }
                        
                        // 读取文件内容
                        byte[] buffer = new byte[1024];
                        List<Byte> bytes = new ArrayList<>();
                        int len;
                        while ((len = zis.read(buffer)) > 0) {
                            for (int i = 0; i < len; i++) {
                                bytes.add(buffer[i]);
                            }
                        }
                        
                        byte[] fileBytes = new byte[bytes.size()];
                        for (int i = 0; i < bytes.size(); i++) {
                            fileBytes[i] = bytes.get(i);
                        }
                        
                        // 如果是markdown文件，读取内容
                        if (entryName.toLowerCase().endsWith(".md")) {
                            markdownContent = new String(fileBytes, "UTF-8");
                            markdownFilename = entryName;
                        } else {
                            // 保存图片文件
                            files.put(entryName, fileBytes);
                        }
                        
                        zis.closeEntry();
                    }
                }
                
                if (markdownContent == null) {
                    throw new BusinessException(ResultCode.BAD_REQUEST, "压缩包中未找到Markdown文件");
                }
                
                // 如果没有提供文章名称，从markdown文件名提取
                if (articleName == null || articleName.isEmpty()) {
                    if (markdownFilename != null) {
                        // 去掉.md后缀
                        articleName = markdownFilename.endsWith(".md") 
                            ? markdownFilename.substring(0, markdownFilename.length() - 3)
                            : markdownFilename;
                    } else {
                        articleName = "article_" + System.currentTimeMillis();
                    }
                }
                
                // 上传图片文件并更新markdown中的图片路径
                String processedContent = processMarkdownImages(markdownContent, files, markdownFilename, articleId, articleName);
                
                // 解析Markdown内容
                MarkdownArticleResponse response = parseMarkdown(processedContent);
                response.setFilename(markdownFilename != null ? markdownFilename : "article.md");
                response.setContent(processedContent); // 确保返回处理后的内容（图片路径已更新）
                
                return Result.success("Markdown压缩包上传成功", response);
                
            } finally {
                // 清理临时目录
                deleteDirectory(extractDirFile);
            }
            
        } catch (IOException e) {
            log.error("处理Markdown压缩包失败", e);
            throw new BusinessException(ResultCode.INTERNAL_SERVER_ERROR, "处理压缩包失败: " + e.getMessage());
        }
    }
    
    /**
     * 处理Markdown中的图片路径，上传图片并更新路径
     * @param articleId 文章ID，如果为null则使用临时ID
     * @param articleName 文章名称，用于组织文件夹
     */
    private String processMarkdownImages(String markdownContent, Map<String, byte[]> imageFiles, String markdownPath, Long articleId, String articleName) {
        if (imageFiles.isEmpty()) {
            return markdownContent;
        }
        
        // 获取markdown文件的目录路径（用于解析相对路径）
        // 例如：article.md -> ""，folder/article.md -> "folder/"
        String markdownDir = "";
        if (markdownPath != null) {
            markdownPath = markdownPath.replace("\\", "/");
            int lastSlash = markdownPath.lastIndexOf("/");
            if (lastSlash >= 0) {
                markdownDir = markdownPath.substring(0, lastSlash + 1);
            }
        }
        
        // 匹配markdown中的图片语法: ![alt](path)
        Pattern imagePattern = Pattern.compile("!\\[([^\\]]*)\\]\\(([^)]+)\\)");
        Matcher matcher = imagePattern.matcher(markdownContent);
        
        Map<String, String> pathMapping = new HashMap<>();
        Set<String> processedPaths = new HashSet<>();
        
        // 收集所有需要处理的图片路径
        while (matcher.find()) {
            String imagePath = matcher.group(2);
            
            // 如果是绝对URL，跳过
            if (imagePath.startsWith("http://") || imagePath.startsWith("https://") || imagePath.startsWith("/")) {
                continue;
            }
            
            if (processedPaths.contains(imagePath)) {
                continue; // 已经处理过
            }
            processedPaths.add(imagePath);
            
            // 规范化图片路径（去除./前缀）
            String normalizedImagePath = imagePath.replace("\\", "/");
            if (normalizedImagePath.startsWith("./")) {
                normalizedImagePath = normalizedImagePath.substring(2);
            }
            
            // 构建完整的相对路径（相对于压缩包根目录）
            String fullPath = markdownDir + normalizedImagePath;
            fullPath = normalizePath(fullPath);
            
            // 查找对应的图片文件
            String matchedFile = findImageFile(imageFiles, fullPath, normalizedImagePath);
            
            if (matchedFile != null) {
                // 上传图片（按用户ID/年/月/日/文章名组织文件夹）
                byte[] imageBytes = imageFiles.get(matchedFile);
                String uploadedUrl = uploadImageFromBytes(imageBytes, matchedFile, articleId, articleName);
                pathMapping.put(imagePath, uploadedUrl);
                log.info("匹配图片: md中的路径={}, 压缩包中的文件={}, 上传后的URL={}", 
                    imagePath, matchedFile, uploadedUrl);
            } else {
                log.warn("未找到匹配的图片文件: md中的路径={}, 尝试的完整路径={}", imagePath, fullPath);
            }
        }
        
        // 替换所有图片路径
        String processedContent = markdownContent;
        for (Map.Entry<String, String> entry : pathMapping.entrySet()) {
            // 使用正则替换，确保只替换图片语法中的路径
            processedContent = processedContent.replaceAll(
                "!\\[([^\\]]*)\\]\\(" + Pattern.quote(entry.getKey()) + "\\)",
                "![$1](" + entry.getValue() + ")"
            );
        }
        
        return processedContent;
    }
    
    /**
     * 查找匹配的图片文件
     */
    private String findImageFile(Map<String, byte[]> imageFiles, String fullPath, String normalizedImagePath) {
        // 尝试多种匹配方式，按优先级排序
        for (String fileName : imageFiles.keySet()) {
            String normalizedFileName = normalizePath(fileName);
            
            // 1. 完全匹配（最精确）
            if (normalizedFileName.equals(fullPath)) {
                return fileName;
            }
            
            // 2. 直接路径匹配（md中写images/xxx.png，压缩包中也是images/xxx.png）
            if (normalizedFileName.equals(normalizedImagePath)) {
                return fileName;
            }
            
            // 3. 路径后缀匹配（压缩包中可能是任意路径，只要以images/xxx.png结尾）
            if (normalizedFileName.endsWith("/" + normalizedImagePath) || 
                normalizedFileName.endsWith("\\" + normalizedImagePath)) {
                return fileName;
            }
            
            // 4. 文件名匹配（忽略路径，只匹配文件名）
            String imageName = normalizedImagePath;
            int lastSlash = imageName.lastIndexOf("/");
            if (lastSlash >= 0) {
                imageName = imageName.substring(lastSlash + 1);
            }
            
            String fileNameOnly = normalizedFileName;
            int lastSlash2 = fileNameOnly.lastIndexOf("/");
            if (lastSlash2 >= 0) {
                fileNameOnly = fileNameOnly.substring(lastSlash2 + 1);
            }
            
            if (fileNameOnly.equals(imageName) && !imageName.isEmpty()) {
                return fileName;
            }
        }
        
        return null;
    }
    
    /**
     * 规范化路径（处理../和./）
     */
    private String normalizePath(String path) {
        if (path == null) return "";
        // 统一使用/作为分隔符
        path = path.replace("\\", "/");
        // 处理./开头
        if (path.startsWith("./")) {
            path = path.substring(2);
        }
        // 简单处理../（实际应该用Path.normalize，但这里简化处理）
        while (path.contains("../")) {
            int index = path.indexOf("../");
            if (index > 0) {
                int prevSlash = path.lastIndexOf("/", index - 2);
                if (prevSlash >= 0) {
                    path = path.substring(0, prevSlash + 1) + path.substring(index + 3);
                } else {
                    path = path.substring(index + 3);
                }
            } else {
                path = path.substring(3);
            }
        }
        return path;
    }
    
    /**
     * 从字节数组上传图片
     * 存储路径：uploads/{userId}/{yyyyMMdd}/{articleName}/images/{filename}
     * @param articleId 文章ID（可选）
     * @param articleName 文章名称，用于组织文件夹
     */
    private String uploadImageFromBytes(byte[] imageBytes, String originalFilename, Long articleId, String articleName) {
        try {
            // 获取当前用户ID
            Long userId = UserContext.getUserId();
            if (userId == null) {
                throw new BusinessException(ResultCode.UNAUTHORIZED, "用户未登录");
            }
            
            // 获取文件扩展名
            String extension = "";
            int lastDotIndex = originalFilename.lastIndexOf('.');
            if (lastDotIndex > 0) {
                extension = originalFilename.substring(lastDotIndex);
            } else {
                // 尝试从文件内容判断类型
                if (imageBytes.length >= 2) {
                    if (imageBytes[0] == (byte)0xFF && imageBytes[1] == (byte)0xD8) {
                        extension = ".jpg";
                    } else if (imageBytes[0] == (byte)0x89 && imageBytes[1] == (byte)0x50) {
                        extension = ".png";
                    } else if (imageBytes[0] == (byte)0x47 && imageBytes[1] == (byte)0x49) {
                        extension = ".gif";
                    }
                }
            }
            
            // 生成唯一文件名
            String uuid = UUID.randomUUID().toString().replace("-", "");
            String filename = uuid + extension;
            
            // 获取当前日期（三级目录：年/月/日）
            LocalDateTime now = LocalDateTime.now();
            String year = String.valueOf(now.getYear());
            String month = String.format("%02d", now.getMonthValue());
            String day = String.format("%02d", now.getDayOfMonth());
            
            // 清理文章名称（去除特殊字符，避免路径问题）
            String safeArticleName = articleName != null ? articleName.replaceAll("[^a-zA-Z0-9\\u4e00-\\u9fa5_-]", "_") : "article";
            
            // 构建保存路径：{userId}/{yyyy}/{MM}/{dd}/{articleName}/images/{filename}
            String relativePath = userId + "/" + year + "/" + month + "/" + day + "/" + safeArticleName + "/images/" + filename;
            File uploadDir = new File(uploadPath, userId + "/" + year + "/" + month + "/" + day + "/" + safeArticleName + "/images");
            if (!uploadDir.exists()) {
                uploadDir.mkdirs();
            }
            
            // 保存文件
            Path filePath = Paths.get(uploadDir.getAbsolutePath(), filename);
            Files.write(filePath, imageBytes);
            
            // 构建访问URL
            String url = urlPrefix + "/" + relativePath;
            
            // 构建本地存储路径（完整路径）
            String localPath = uploadDir.getAbsolutePath() + File.separator + filename;
            
            log.info("图片上传成功: {} -> {} (用户ID: {}, 文章名: {}, 本地路径: {})", 
                originalFilename, url, userId, safeArticleName, localPath);
            
            // 如果提供了articleId，保存图片信息到数据库
            if (articleId != null) {
                saveArticleImage(articleId, url, localPath, originalFilename, imageBytes.length);
            }
            
            return url;
            
        } catch (IOException e) {
            log.error("上传图片失败: " + originalFilename, e);
            throw new BusinessException(ResultCode.INTERNAL_SERVER_ERROR, "上传图片失败: " + e.getMessage());
        }
    }
    
    /**
     * 保存图片信息到数据库
     */
    private void saveArticleImage(Long articleId, String imageUrl, String imagePath, String originalFilename, long fileSize) {
        try {
            ArticleImage articleImage = new ArticleImage();
            articleImage.setArticleId(articleId);
            articleImage.setImageUrl(imageUrl);
            articleImage.setImagePath(imagePath);
            articleImage.setOriginalFilename(originalFilename);
            articleImage.setFileSize(fileSize);
            articleImage.setUploadTime(LocalDateTime.now());
            
            articleImageMapper.insert(articleImage);
            log.info("图片信息已保存到数据库: articleId={}, imageUrl={}", articleId, imageUrl);
        } catch (Exception e) {
            log.error("保存图片信息到数据库失败", e);
            // 不抛出异常，避免影响主流程
        }
    }
    
    /**
     * 递归删除目录
     */
    private void deleteDirectory(File directory) {
        if (directory.exists()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteDirectory(file);
                    } else {
                        file.delete();
                    }
                }
            }
            directory.delete();
        }
    }
    
    /**
     * 处理文件上传
     * @param isTemporary 是否为临时文件
     * @param articleId 文章ID（可选）
     * @param articleName 文章名称，用于组织文件夹
     */
    private Result<FileUploadResponse> handleFileUpload(MultipartFile file, boolean isMarkdown, boolean isTemporary, Long articleId, String articleName) {
        if (file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件不能为空");
        }
        
        // 检查文件大小，最大10MB
        long maxSize = 10 * 1024 * 1024; // 10MB
        if (file.getSize() > maxSize) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件大小不能超过10MB");
        }
        
        // 获取原始文件名
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件名不能为空");
        }
        
        // 获取文件扩展名
        String extension = "";
        int lastDotIndex = originalFilename.lastIndexOf('.');
        if (lastDotIndex > 0) {
            extension = originalFilename.substring(lastDotIndex);
        }
        
        // 生成唯一文件名
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String filename = uuid + extension;
        
        // 构建保存路径
        String relativePath;
        File uploadDir;
        
        // 如果是图片文件，使用新的目录结构：{userId}/{yyyy}/{MM}/{dd}/{articleName}/images/{filename}
        if (extension.matches("\\.(jpg|jpeg|png|gif|webp|bmp)$")) {
            // 获取当前用户ID
            Long userId = UserContext.getUserId();
            if (userId == null) {
                throw new BusinessException(ResultCode.UNAUTHORIZED, "用户未登录");
            }
            
            // 获取当前日期（三级目录：年/月/日）
            LocalDateTime now = LocalDateTime.now();
            String year = String.valueOf(now.getYear());
            String month = String.format("%02d", now.getMonthValue());
            String day = String.format("%02d", now.getDayOfMonth());
            
            // 清理文章名称（去除特殊字符，避免路径问题）
            String safeArticleName;
            if (articleName != null && !articleName.isEmpty()) {
                safeArticleName = articleName.replaceAll("[^a-zA-Z0-9\\u4e00-\\u9fa5_-]", "_");
            } else {
                safeArticleName = "article_" + System.currentTimeMillis();
            }
            
            relativePath = userId + "/" + year + "/" + month + "/" + day + "/" + safeArticleName + "/images/" + filename;
            uploadDir = new File(uploadPath, userId + "/" + year + "/" + month + "/" + day + "/" + safeArticleName + "/images");
        } else {
            // 其他文件按日期组织
            String dateDir = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            relativePath = dateDir + "/" + filename;
            uploadDir = new File(uploadPath, dateDir);
        }
        
        if (!uploadDir.exists()) {
            uploadDir.mkdirs();
        }
        
        // 保存文件
        try {
            Path filePath = Paths.get(uploadDir.getAbsolutePath(), filename);
            Files.write(filePath, file.getBytes());
            
            // 构建访问URL
            String url = urlPrefix + "/" + relativePath;
            
            log.info("文件上传成功: {} -> {}", originalFilename, url);
            
            // 如果是图片文件且提供了articleId，保存图片信息到数据库
            if (articleId != null && extension.matches("\\.(jpg|jpeg|png|gif|webp|bmp)$")) {
                String localPath = uploadDir.getAbsolutePath() + File.separator + filename;
                saveArticleImage(articleId, url, localPath, originalFilename, file.getSize());
            }
            
            FileUploadResponse response = new FileUploadResponse();
            response.setUrl(url);
            response.setFilename(originalFilename);
            response.setSize(file.getSize());
            response.setType(file.getContentType());
            response.setIsTemporary(isTemporary);
            
            return Result.success("文件上传成功", response);
        } catch (IOException e) {
            log.error("文件上传失败", e);
            throw new BusinessException(ResultCode.INTERNAL_SERVER_ERROR, "文件上传失败: " + e.getMessage());
        }
    }
    
    /**
     * 解析Markdown内容，提取标题和摘要（前200字）
     */
    private MarkdownArticleResponse parseMarkdown(String markdownContent) {
        MarkdownArticleResponse response = new MarkdownArticleResponse();
        response.setContent(markdownContent);
        
        String[] lines = markdownContent.split("\n");
        StringBuilder titleBuilder = new StringBuilder();
        StringBuilder summaryBuilder = new StringBuilder();
        
        boolean foundTitle = false;
        boolean foundSummary = false;
        
        for (String line : lines) {
            line = line.trim();
            
            // 查找标题（第一个#或##开头的行）
            if (!foundTitle && (line.startsWith("# ") || line.startsWith("## "))) {
                String title = line.replaceFirst("^#+\\s*", "");
                if (!title.isEmpty()) {
                    titleBuilder.append(title);
                    foundTitle = true;
                    continue;
                }
            }
            
            // 查找摘要（标题后的第一段非空文本，最多200字）
            if (foundTitle && !foundSummary && !line.isEmpty() && !line.startsWith("#")) {
                summaryBuilder.append(line).append(" ");
                if (summaryBuilder.length() > 200) {
                    foundSummary = true;
                    break;
                }
            }
        }
        
        // 如果没有找到标题，使用默认标题
        if (titleBuilder.length() == 0) {
            titleBuilder.append("未命名文章");
        }
        
        response.setTitle(titleBuilder.toString().trim());
        response.setSummary(summaryBuilder.toString().trim());
        
        // 如果摘要为空，从内容中提取前200字作为摘要
        if (response.getSummary().isEmpty()) {
            String plainText = markdownContent.replaceAll("#+\\s*", "")
                    .replaceAll("\\*\\*", "")
                    .replaceAll("\\*", "")
                    .replaceAll("`", "")
                    .replaceAll("\\[.*?\\]\\(.*?\\)", "")
                    .trim();
            if (plainText.length() > 200) {
                response.setSummary(plainText.substring(0, 200) + "...");
            } else {
                response.setSummary(plainText);
            }
        }
        
        return response;
    }
    
    /**
     * 文件上传响应
     */
    public static class FileUploadResponse {
        private String url;
        private String filename;
        private Long size;
        private String type;
        private Boolean isTemporary; // 是否为临时文件
        
        public String getUrl() {
            return url;
        }
        
        public void setUrl(String url) {
            this.url = url;
        }
        
        public String getFilename() {
            return filename;
        }
        
        public void setFilename(String filename) {
            this.filename = filename;
        }
        
        public Long getSize() {
            return size;
        }
        
        public void setSize(Long size) {
            this.size = size;
        }
        
        public String getType() {
            return type;
        }
        
        public void setType(String type) {
            this.type = type;
        }
        
        public Boolean getIsTemporary() {
            return isTemporary;
        }
        
        public void setIsTemporary(Boolean isTemporary) {
            this.isTemporary = isTemporary;
        }
    }
    
    /**
     * Markdown文件上传响应
     */
    public static class MarkdownArticleResponse {
        private String title;
        private String summary;
        private String content;
        private String fileUrl;
        private String filename;
        
        public String getTitle() {
            return title;
        }
        
        public void setTitle(String title) {
            this.title = title;
        }
        
        public String getSummary() {
            return summary;
        }
        
        public void setSummary(String summary) {
            this.summary = summary;
        }
        
        public String getContent() {
            return content;
        }
        
        public void setContent(String content) {
            this.content = content;
        }
        
        public String getFileUrl() {
            return fileUrl;
        }
        
        public void setFileUrl(String fileUrl) {
            this.fileUrl = fileUrl;
        }
        
        public String getFilename() {
            return filename;
        }
        
        public void setFilename(String filename) {
            this.filename = filename;
        }
    }
}
