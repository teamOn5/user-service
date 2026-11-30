package com.teamon5.livepick;

import com.teamon5.livepick.auth.infrastructure.persistence.SpringDataUserJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class UserServiceApplicationTests {

  @MockitoBean
  private SpringDataUserJpaRepository springDataUserJpaRepository;

  @Test
  void contextLoads() {
  }

}
