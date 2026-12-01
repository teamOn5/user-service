package com.teamon5.livepick;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class UserServiceApplicationTests {

  @MockitoBean
  private StringRedisTemplate stringRedisTemplate;

  @Test
  void contextLoads() {
  }

}
