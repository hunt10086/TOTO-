package com.day.utlis;

import java.util.regex.*;

public class UrlParser {
    public static String getAfterCom(String url) {
        // 同时匹配 .top 或 .com 后的内容
        Pattern pattern = Pattern.compile(".*\\.(?:top|com)/*(.*)");
        Matcher matcher = pattern.matcher(url);
        if (matcher.find()) {
            return matcher.group(1); // 返回捕获组内容
        }
        return ""; // 没有匹配到时返回空字符串
    }
}