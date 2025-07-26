package com.day;

import com.day.domain.User;
import com.day.domain.vo.UserVo;
import com.day.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

/**
 * @Author daylight
 * @Date 2025/7/26 21:20
 */
@SpringBootTest
public class sqlTest {

    @Autowired
    private UserService userService;

    @Test
    public void sqlTest(){
        for(int i=2;i<21;i++){
            User user=new User();
            user.setUserAccount("user"+i);
            user.setUserPassword("12345678");
            user.setUserName("无");
            userService.save(user);
        }
    }
//    @Test
//    public void sqlTest2(){
//        List<UserVo> list=userService.getUserList()
//    }
}
