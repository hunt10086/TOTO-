package com.day.utlis;

import java.util.regex.*;
public class UrlParser {
    public static String getAfterCom(String url) {
        Pattern pattern = Pattern.compile(".*\\.top/*(.*)");
        Matcher matcher = pattern.matcher(url);
        if (matcher.find()) {
            return matcher.group(1); // 返回捕获组内容
        }
        return ""; // 没有匹配到.com时返回空字符串
    }
    public static void main(String[] args) {
        String[] testUrls = {
            "https://www.example.com/path/to/page?param=value#section",
            "http://sub.domain.com",
            "https://site.com/",
            "https://example.com?query=1",
            "https://example.com#fragment",
            "https://example.com",
            "https://example.org/not-com", // 不匹配
            "https://tuuu-1359148638.cos.ap-guangzhou.myqcloud.com/public/1950494760871411714/2025-08-08_KDRwocde8aEFrr6t.webp", // 匹配最后一个.com
            "https://tuuu-1359148638.cos.ap-guangzhou.myqcloud.com//public/1950494760871411714/2025-08-08_KDRwocde8aEFrr6t.jpg",   // 两个斜杠
            "https://example.com///a/b/c",  // 三个斜杠
            "https://example.com////?query=1" // 四个斜杠
        };
        for (String url : testUrls) {
            System.out.println("URL: " + url);
            System.out.println("After .com: " + getAfterCom(url));
            System.out.println("------");
        }
    }
}