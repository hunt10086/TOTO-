package com.day.utlis;

import java.net.URL;
	import java.util.Arrays;
	import java.util.HashSet;
	import java.util.Set;
	public class ImageFormatDetector {
	    // 常见图片后缀集合
	    private static final Set<String> IMAGE_EXTENSIONS = new HashSet<>(Arrays.asList(
	        "jpg", "jpeg", "png", "webp"
	    ));
	    public static String getImageFormat(String imageUrl) {
	        if (imageUrl == null || imageUrl.trim().isEmpty()) {
	            return "jpg";
	        }
	        try {
	            URL url = new URL(imageUrl);
	            String path = url.getPath();
	            // 处理路径为空或以目录结尾的情况
	            if (path == null || path.isEmpty() || path.endsWith("/")) {
	                return "jpg";
	            }
	            // 提取文件名（最后一个/之后的部分）
	            String fileName = path.substring(path.lastIndexOf('/') + 1);
	            // 处理没有点或点在开头的情况（如.hiddenfile）
	            int dotIndex = fileName.lastIndexOf('.');
	            if (dotIndex <= 0) {
	                return "jpg";
	            }
	            // 获取后缀并转换为小写
	            String extension = fileName.substring(dotIndex + 1).toLowerCase();
	            // 检查是否为有效图片后缀
	            return IMAGE_EXTENSIONS.contains(extension) ? extension : "jpg";
	        } catch (Exception e) {
	            // URL解析失败时尝试直接处理字符串
	            return handleDirectString(imageUrl);
	        }
	    }
	    private static String handleDirectString(String imageUrl) {
	        // 移除查询参数和片段
	        String cleanPath = imageUrl.split("[?#]")[0];
	        // 提取最后一部分作为文件名
	        String fileName = cleanPath.substring(cleanPath.lastIndexOf('/') + 1);
	        int dotIndex = fileName.lastIndexOf('.');
	        if (dotIndex <= 0) {
	            return "jpg";
	        }
	        String extension = fileName.substring(dotIndex + 1).toLowerCase();
	        return IMAGE_EXTENSIONS.contains(extension) ? extension : "jpg";
	    }
	}