package com.day;
import java.util.Date;
import java.util.ArrayList;

import cn.hutool.core.util.ZipUtil;
import cn.hutool.json.JSONUtil;
import com.day.domain.User;
import com.day.domain.request.picture.PictureQueryRequest;
import com.day.service.UserService;
import com.day.utlis.ImageFormatDetector;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@SpringBootTest
class SmartGalleryBackendApplicationTests {


    @Resource
    private UserService userService;

    @Test
    void contextLoads() {
        for(int i=1;i<21;i++){
            User user=new User();
            user.setUserAccount("user"+i);
            user.setUserPassword("12345678");
            user.setUserName("无");
            userService.save(user);
        }
    }

    @Test
    void contextLoads2() {
        PictureQueryRequest request=new PictureQueryRequest();
        request.setId(0L);
        request.setName("");
        request.setIntroduction("");
        request.setCategory("");
        request.setTags(new ArrayList<String>());
        request.setPicSize(0L);
        request.setPicWidth(0);
        request.setPicHeight(0);
        request.setPicScale(0.0D);
        request.setPicFormat("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");
        request.setSearchText("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");
        request.setUserId(0L);
        request.setCurrent(0);
        request.setPageSize(0);
        request.setReviewStatus(0);
        request.setReviewMessage("");
        request.setReviewerId(0L);
        request.setReviewTime(new Date());
        String originalKey= JSONUtil.toJsonStr(request);
        String compressedKey = compress(originalKey);
        String decompressedKey = decompress(compressedKey);
        System.out.println(originalKey);
        System.out.println(decompressedKey);
        System.out.println("原始长度: " + originalKey.length());
        System.out.println("压缩后长度: " + compressedKey.length());
    }
    private String compress(String str) {
        // 使用Hutool压缩
        try {
            byte[] compressed = ZipUtil.gzip(str, String.valueOf(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(compressed);
        } catch (Exception e) {
            throw new RuntimeException("Hutool压缩失败", e);
        }
    }

    // 使用Hutool解压缩
    private String decompress(String compressedStr) {
        try {
            byte[] compressed = Base64.getDecoder().decode(compressedStr);
            return ZipUtil.unGzip(compressed, String.valueOf(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new RuntimeException("Hutool解压缩失败", e);
        }
    }


    @Test
    void contextLoads3() {
        String originalKey= "https://img-baofun.zhhainiao.com/pcwallpaper_ugc_mobile/live/b0bb0e27dc93e91a5a0b43152773f87a_preview.jpg";
        String s=ImageFormatDetector.getImageFormat(originalKey);
        System.out.println("."+s);
    }



}
