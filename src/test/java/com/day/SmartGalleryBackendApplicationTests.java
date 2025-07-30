package com.day;

import com.day.domain.User;
import com.day.service.UserService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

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

}
