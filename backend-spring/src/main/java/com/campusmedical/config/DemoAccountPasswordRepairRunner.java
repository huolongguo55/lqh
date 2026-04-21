package com.campusmedical.config;

import com.campusmedical.infrastructure.persistence.mysql.entity.UserEntity;
import com.campusmedical.infrastructure.persistence.mysql.repository.UserRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("docker")
@ConditionalOnProperty(
    prefix = "app.demo-accounts",
    name = "repair-on-startup",
    havingValue = "true",
    matchIfMissing = true
)
public class DemoAccountPasswordRepairRunner implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(DemoAccountPasswordRepairRunner.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoAccountPasswordRepairRunner(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Map<String, String> demoAccounts = new LinkedHashMap<String, String>();
        demoAccounts.put("admin@campus-medical.com", "admin123");
        demoAccounts.put("student@campus-medical.com", "test123456");
        demoAccounts.put("doctor@campus-medical.com", "test123456");
        demoAccounts.put("reg_student@campus-medical.com", "test123456");
        demoAccounts.put("chen.hao@campus-medical.com", "test123456");
        demoAccounts.put("zhou.lei@campus-medical.com", "test123456");
        demoAccounts.put("yang.shuning@campus-medical.com", "test123456");
        demoAccounts.put("lin.zhiyuan@campus-medical.com", "test123456");
        demoAccounts.put("shen.qingyan@campus-medical.com", "test123456");

        int repairedCount = 0;
        for (Map.Entry<String, String> entry : demoAccounts.entrySet()) {
            UserEntity user = userRepository.findByEmail(entry.getKey()).orElse(null);
            if (user == null || passwordEncoder.matches(entry.getValue(), user.getHashedPassword())) {
                continue;
            }

            user.setHashedPassword(passwordEncoder.encode(entry.getValue()));
            userRepository.save(user);
            repairedCount++;
            LOGGER.warn("Reset demo account password to seeded default for {}", entry.getKey());
        }

        if (repairedCount > 0) {
            LOGGER.warn("Repaired {} demo account password(s) to match seeded credentials", repairedCount);
        } else {
            LOGGER.info("Demo account passwords already match seeded credentials");
        }
    }
}
