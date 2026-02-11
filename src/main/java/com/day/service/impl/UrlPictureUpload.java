package com.day.service.impl;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.http.HttpUtil;
import com.day.exception.ErrorCode;
import com.day.exception.ThrowUtils;
import com.day.manager.upload.PictureUploadTemplate;
import com.day.utlis.ImageFormatDetector;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.io.File;

/**
 * URL图片上传实现类
 * 支持从URL地址下载并上传图片
 */
@Service
public class UrlPictureUpload extends PictureUploadTemplate {
    /**
     * 校验URL图片参数
     *
     * @param inputSource 图片输入源（URL字符串）
     */
    @Override
    protected void validPicture(Object inputSource) {
        String fileUrl = (String) inputSource;
        ThrowUtils.throwIf(StringUtils.isBlank(fileUrl), ErrorCode.PARAMS_ERROR, "文件地址不能为空");
    }

    /**
     * 从URL中提取原始文件名
     *
     * @param inputSource 图片输入源（URL字符串）
     * @return 原始文件名
     */
    @Override
    protected String getOriginFilename(Object inputSource) {
        String name = RandomUtil.randomString(16);
        String fileUrl = name+"."+ImageFormatDetector.getImageFormat((String) inputSource);
        // 从 URL 中提取文件名
        return fileUrl;
    }

    /**
     * 处理URL图片文件（下载到本地）
     *
     * @param inputSource 图片输入源（URL字符串）
     * @param file        目标文件
     * @throws Exception 下载异常
     */
    @Override
    protected void processFile(Object inputSource, File file) throws Exception {
        String fileUrl = (String) inputSource;
        // 下载文件到临时目录
        long fileSize = HttpUtil.downloadFile(fileUrl, file);
        final long ONE_M = 1024 * 1024L;
        ThrowUtils.throwIf(fileSize > 10 * ONE_M, ErrorCode.PARAMS_ERROR, "文件大小不能超过 10M");
    }

}
