package com.day.service.impl;

import cn.hutool.core.util.RandomUtil;
import jakarta.annotation.Resource;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;

/**
 * @Author daylight
 */
@Service
public class emailServiceImpl {
    @Resource
    private JavaMailSender mailSender;

    public String sendEmailBackCode(String to) throws MessagingException, UnsupportedEncodingException {
        String code = RandomUtil.randomNumbers(6);

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true);
        helper.setFrom("trueseestars@qq.com", "验证码提醒");
        helper.setSubject("TOTO云图库安全验证码");
        helper.setTo(to);
        helper.setText("<!DOCTYPE html>\n" +
                "<html lang=\"zh-CN\">\n" +
                "<head>\n" +
                "    <meta charset=\"UTF-8\">\n" +
                "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
                "    <title>TOTO云图库注册验证码</title>\n" +
                "    <style>\n" +
                "        * {\n" +
                "            margin: 0;\n" +
                "            padding: 0;\n" +
                "            box-sizing: border-box;\n" +
                "        }\n" +
                "        \n" +
                "        body {\n" +
                "            font-family: -apple-system, BlinkMacSystemFont, \"Segoe UI\", Roboto, Helvetica, Arial, sans-serif;\n" +
                "            background-color: #f4f4f4;\n" +
                "            margin: 0;\n" +
                "            padding: 20px 10px;\n" +
                "            line-height: 1.6;\n" +
                "            color: #333333;\n" +
                "        }\n" +
                "        \n" +
                "        .container {\n" +
                "            width: 100%;\n" +
                "            max-width: 600px;\n" +
                "            margin: 0 auto;\n" +
                "            background-color: #ffffff;\n" +
                "            padding: 25px;\n" +
                "            border-radius: 12px;\n" +
                "            box-shadow: 0 6px 16px rgba(0, 0, 0, 0.1);\n" +
                "        }\n" +
                "        \n" +
                "        .header {\n" +
                "            text-align: center;\n" +
                "            padding-bottom: 25px;\n" +
                "            border-bottom: 1px solid #eeeeee;\n" +
                "        }\n" +
                "        \n" +
                "        .header h1 {\n" +
                "            margin: 0;\n" +
                "            color: #2c3e50;\n" +
                "            font-size: 28px;\n" +
                "            font-weight: 700;\n" +
                "        }\n" +
                "        \n" +
                "        .content {\n" +
                "            padding: 25px 0;\n" +
                "            text-align: center;\n" +
                "        }\n" +
                "        \n" +
                "        .content p {\n" +
                "            margin-bottom: 20px;\n" +
                "            font-size: 16px;\n" +
                "            line-height: 1.6;\n" +
                "            color: #555555;\n" +
                "        }\n" +
                "        \n" +
                "        .code {\n" +
                "            font-size: 32px;\n" +
                "            font-weight: bold;\n" +
                "            color: #4CAF50;\n" +
                "            background-color: #f0f8f0;\n" +
                "            padding: 20px;\n" +
                "            border-radius: 10px;\n" +
                "            display: inline-block;\n" +
                "            margin: 25px 0;\n" +
                "            letter-spacing: 8px;\n" +
                "            box-shadow: 0 4px 8px rgba(0, 0, 0, 0.05);\n" +
                "            border: 1px dashed #4CAF50;\n" +
                "        }\n" +
                "        \n" +
                "        .warning {\n" +
                "            background-color: #fff8e6;\n" +
                "            border-left: 4px solid #ffc107;\n" +
                "            padding: 15px;\n" +
                "            margin: 20px 0;\n" +
                "            text-align: left;\n" +
                "            border-radius: 4px;\n" +
                "            font-size: 14px;\n" +
                "        }\n" +
                "        \n" +
                "        .footer {\n" +
                "            text-align: center;\n" +
                "            padding-top: 25px;\n" +
                "            color: #777777;\n" +
                "            font-size: 13px;\n" +
                "            border-top: 1px solid #eeeeee;\n" +
                "        }\n" +
                "        \n" +
                "        .footer a {\n" +
                "            color: #4CAF50;\n" +
                "            text-decoration: none;\n" +
                "            font-weight: 500;\n" +
                "        }\n" +
                "        \n" +
                "        .footer p {\n" +
                "            margin-bottom: 10px;\n" +
                "        }\n" +
                "        \n" +
                "        /* 响应式调整 */\n" +
                "        @media (max-width: 480px) {\n" +
                "            .container {\n" +
                "                padding: 20px 15px;\n" +
                "                border-radius: 8px;\n" +
                "            }\n" +
                "            \n" +
                "            .header h1 {\n" +
                "                font-size: 24px;\n" +
                "            }\n" +
                "            \n" +
                "            .code {\n" +
                "                font-size: 26px;\n" +
                "                padding: 15px;\n" +
                "                letter-spacing: 5px;\n" +
                "                margin: 20px 0;\n" +
                "            }\n" +
                "            \n" +
                "            .content p {\n" +
                "                font-size: 15px;\n" +
                "            }\n" +
                "        }\n" +
                "    </style>\n" +
                "</head>\n" +
                "<body>\n" +
                "    <div class=\"container\">\n" +
                "        <div class=\"header\">\n" +
                "            <h1>TOTO云图库</h1>\n" +
                "        </div>\n" +
                "        <div class=\"content\">\n" +
                "            <p>尊敬的用户，您好！</p>\n" +
                "            <p>您正在进行注册操作，请使用以下验证码完成验证：</p>\n" +
                "            <div class=\"code\">"+code+"</div>\n" +
                "            <div class=\"warning\">\n" +
                "                验证码有效期为5分钟。请勿将验证码透露给他人，TOTO云图库工作人员不会向您索要验证码。\n" +
                "            </div>\n" +
                "        </div>\n" +
                "        <div class=\"footer\">\n" +
                "            <p>此为系统自动发送邮件，请勿回复。</p>\n" +
                "            <p>如有疑问，请联系 <a href=\"mailto:trueseestars@qq.com\">trueseestars@qq.com</a></p>\n" +
                "            <p>&copy; 2025 TOTO云图库 版权所有</p>\n" +
                "        </div>\n" +
                "    </div>\n" +
                "</body>\n" +
                "</html>", true);
        mailSender.send(message);
        return code;
    }

    public String sendEmailToBackPassword(String email) throws MessagingException, UnsupportedEncodingException {
        String code = RandomUtil.randomNumbers(6);

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true);
        helper.setFrom("trueseestars@qq.com", "验证码提醒");
        helper.setSubject("TOTO云图库安全验证码");
        helper.setTo(email);
        helper.setText("<!DOCTYPE html>\n" +
                "<html lang=\"zh-CN\">\n" +
                "<head>\n" +
                "    <meta charset=\"UTF-8\">\n" +
                "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
                "    <title>TOTO云图库找回验证码</title>\n" +
                "    <style>\n" +
                "        * {\n" +
                "            margin: 0;\n" +
                "            padding: 0;\n" +
                "            box-sizing: border-box;\n" +
                "        }\n" +
                "        \n" +
                "        body {\n" +
                "            font-family: -apple-system, BlinkMacSystemFont, \"Segoe UI\", Roboto, Helvetica, Arial, sans-serif;\n" +
                "            background-color: #f4f4f4;\n" +
                "            margin: 0;\n" +
                "            padding: 20px 10px;\n" +
                "            line-height: 1.6;\n" +
                "            color: #333333;\n" +
                "        }\n" +
                "        \n" +
                "        .container {\n" +
                "            width: 100%;\n" +
                "            max-width: 600px;\n" +
                "            margin: 0 auto;\n" +
                "            background-color: #ffffff;\n" +
                "            padding: 25px;\n" +
                "            border-radius: 12px;\n" +
                "            box-shadow: 0 6px 16px rgba(0, 0, 0, 0.1);\n" +
                "        }\n" +
                "        \n" +
                "        .header {\n" +
                "            text-align: center;\n" +
                "            padding-bottom: 25px;\n" +
                "            border-bottom: 1px solid #eeeeee;\n" +
                "        }\n" +
                "        \n" +
                "        .header h1 {\n" +
                "            margin: 0;\n" +
                "            color: #2c3e50;\n" +
                "            font-size: 28px;\n" +
                "            font-weight: 700;\n" +
                "        }\n" +
                "        \n" +
                "        .content {\n" +
                "            padding: 25px 0;\n" +
                "            text-align: center;\n" +
                "        }\n" +
                "        \n" +
                "        .content p {\n" +
                "            margin-bottom: 20px;\n" +
                "            font-size: 16px;\n" +
                "            line-height: 1.6;\n" +
                "            color: #555555;\n" +
                "        }\n" +
                "        \n" +
                "        .code {\n" +
                "            font-size: 32px;\n" +
                "            font-weight: bold;\n" +
                "            color: #4CAF50;\n" +
                "            background-color: #f0f8f0;\n" +
                "            padding: 20px;\n" +
                "            border-radius: 10px;\n" +
                "            display: inline-block;\n" +
                "            margin: 25px 0;\n" +
                "            letter-spacing: 8px;\n" +
                "            box-shadow: 0 4px 8px rgba(0, 0, 0, 0.05);\n" +
                "            border: 1px dashed #4CAF50;\n" +
                "        }\n" +
                "        \n" +
                "        .warning {\n" +
                "            background-color: #fff8e6;\n" +
                "            border-left: 4px solid #ffc107;\n" +
                "            padding: 15px;\n" +
                "            margin: 20px 0;\n" +
                "            text-align: left;\n" +
                "            border-radius: 4px;\n" +
                "            font-size: 14px;\n" +
                "        }\n" +
                "        \n" +
                "        .footer {\n" +
                "            text-align: center;\n" +
                "            padding-top: 25px;\n" +
                "            color: #777777;\n" +
                "            font-size: 13px;\n" +
                "            border-top: 1px solid #eeeeee;\n" +
                "        }\n" +
                "        \n" +
                "        .footer a {\n" +
                "            color: #4CAF50;\n" +
                "            text-decoration: none;\n" +
                "            font-weight: 500;\n" +
                "        }\n" +
                "        \n" +
                "        .footer p {\n" +
                "            margin-bottom: 10px;\n" +
                "        }\n" +
                "        \n" +
                "        /* 响应式调整 */\n" +
                "        @media (max-width: 480px) {\n" +
                "            .container {\n" +
                "                padding: 20px 15px;\n" +
                "                border-radius: 8px;\n" +
                "            }\n" +
                "            \n" +
                "            .header h1 {\n" +
                "                font-size: 24px;\n" +
                "            }\n" +
                "            \n" +
                "            .code {\n" +
                "                font-size: 26px;\n" +
                "                padding: 15px;\n" +
                "                letter-spacing: 5px;\n" +
                "                margin: 20px 0;\n" +
                "            }\n" +
                "            \n" +
                "            .content p {\n" +
                "                font-size: 15px;\n" +
                "            }\n" +
                "        }\n" +
                "    </style>\n" +
                "</head>\n" +
                "<body>\n" +
                "    <div class=\"container\">\n" +
                "        <div class=\"header\">\n" +
                "            <h1>TOTO云图库</h1>\n" +
                "        </div>\n" +
                "        <div class=\"content\">\n" +
                "            <p>尊敬的用户，您好！</p>\n" +
                "            <p>您正在进行找回操作，请使用以下验证码完成验证：</p>\n" +
                "            <div class=\"code\">"+code+"</div>\n" +
                "            <div class=\"warning\">\n" +
                "                验证码有效期为5分钟。请勿将验证码透露给他人，TOTO云图库工作人员不会向您索要验证码。\n" +
                "            </div>\n" +
                "        </div>\n" +
                "        <div class=\"footer\">\n" +
                "            <p>此为系统自动发送邮件，请勿回复。</p>\n" +
                "            <p>如有疑问，请联系 <a href=\"mailto:trueseestars@qq.com\">trueseestars@qq.com</a></p>\n" +
                "            <p>&copy; 2025 TOTO云图库 版权所有</p>\n" +
                "        </div>\n" +
                "    </div>\n" +
                "</body>\n" +
                "</html>", true);
        mailSender.send(message);
        return code;
    }
}