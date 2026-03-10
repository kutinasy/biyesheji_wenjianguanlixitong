package com.tenghui.dms.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tenghui.dms.entity.SysUser;
import com.tenghui.dms.mapper.SysUserMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(100)
@RequiredArgsConstructor
public class PasswordMigrationRunner implements ApplicationRunner {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        List<SysUser> users = userMapper.selectList(new LambdaQueryWrapper<>());
        for (SysUser user : users) {
            String pwd = user.getPasswordHash();
            if (pwd == null || pwd.isBlank()) {
                continue;
            }
            if (pwd.startsWith("$2a$") || pwd.startsWith("$2b$") || pwd.startsWith("$2y$")) {
                continue;
            }
            user.setPasswordHash(passwordEncoder.encode(pwd));
            userMapper.updateById(user);
        }
    }
}
