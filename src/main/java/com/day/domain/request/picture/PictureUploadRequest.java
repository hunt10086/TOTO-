package com.day.domain.request.picture;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.io.Serializable;

/**
 * @Author daylight
 * @Date 2025/7/28 15:35
 */
@Data
public class PictureUploadRequest implements Serializable {

    /**
     * 图片 id（用于修改）
     */
    private Long id;


    private static final long serialVersionUID = 123123L;
}
