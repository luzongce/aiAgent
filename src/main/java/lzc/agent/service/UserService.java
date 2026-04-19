package lzc.agent.service;

import lzc.agent.entity.User;
import lzc.agent.repository.UserRepository;
import lzc.agent.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

/**
 * 用户服务类（使用 JWT）
 */
@Slf4j
@Service
public class UserService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public UserService(UserRepository userRepository, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder(10);
        this.jwtUtil = jwtUtil;
    }

    /**
     * 用户注册
     */
    public User register(String username, String password, String email) {
        // 检查用户名是否存在
        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException("用户名已存在");
        }

        // 检查邮箱是否存在
        if (email != null && !email.isBlank() && userRepository.existsByEmail(email)) {
            throw new RuntimeException("邮箱已被使用");
        }

        // 创建用户
        User user = User.builder()
                .username(username)
                .password(passwordEncoder.encode(password))
                .email(email)
                .role("USER")
                .status("ACTIVE")
                .build();

        return userRepository.save(user);
    }

    /**
     * 用户登录
     */
    public String login(String username, String password, String ipAddress) {
        Optional<User> userOpt = userRepository.findByUsername(username);
        
        if (userOpt.isEmpty()) {
            log.warn("用户不存在：{}", username);
            throw new RuntimeException("用户名或密码错误");
        }

        User user = userOpt.get();
        
        // 验证密码
        if (!passwordEncoder.matches(password, user.getPassword())) {
            log.warn("密码错误：{}", username);
            throw new RuntimeException("用户名或密码错误");
        }

        // 检查用户状态
        if (!"ACTIVE".equals(user.getStatus())) {
            log.warn("用户已禁用：{}", username);
            throw new RuntimeException("账号已被禁用");
        }

        // 更新登录信息
        user.setLastLoginAt(java.time.LocalDateTime.now());
        user.setLastLoginIp(ipAddress);
        userRepository.save(user);

        // 生成 JWT Token
        String token = jwtUtil.generateToken(user.getId().toString(), user.getUsername());

        log.info("用户登录成功 - userId: {}, username: {}", user.getId(), username);
        
        return token;
    }

    /**
     * 验证 Token（使用 JWT 验证）
     * @return 用户 ID，如果无效返回 null
     */
    public String validateToken(String token) {
        try {
            if (jwtUtil.validateToken(token)) {
                return jwtUtil.getUserIdFromToken(token);
            }
            return null;
        } catch (Exception e) {
            log.error("验证 Token 失败", e);
            return null;
        }
    }

    /**
     * 登出（JWT 无需清除，客户端删除即可）
     */
    public void logout(String token) {
        log.info("用户登出成功（JWT 自动过期）");
    }

    /**
     * 根据用户名获取用户
     */
    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
    }
}
