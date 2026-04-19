package lzc.agent.controller;

import jakarta.servlet.http.HttpServletRequest;
import lzc.agent.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 认证控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @RequestBody Map<String, String> request) {
        
        String username = request.get("username");
        String password = request.get("password");
        String email = request.get("email");

        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "用户名和密码不能为空",
                    "code", 400
            ));
        }

        try {
            var user = userService.register(username, password, email);
            return ResponseEntity.ok(Map.of(
                    "message", "注册成功",
                    "userId", user.getId(),
                    "username", user.getUsername()
            ));
        } catch (Exception e) {
            log.error("注册失败", e);
            return ResponseEntity.badRequest().body(Map.of(
                    "error", e.getMessage(),
                    "code", 400
            ));
        }
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestBody Map<String, String> request,
            HttpServletRequest httpRequest) {
        
        String username = request.get("username");
        String password = request.get("password");

        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "用户名和密码不能为空",
                    "code", 400
            ));
        }

        try {
            // 获取客户端 IP
            String ipAddress = getClientIp(httpRequest);
            
            // 登录
            String token = userService.login(username, password, ipAddress);
            
            return ResponseEntity.ok(Map.of(
                    "message", "登录成功",
                    "token", token,
                    "username", username
            ));
        } catch (Exception e) {
            log.error("登录失败", e);
            return ResponseEntity.status(401).body(Map.of(
                    "error", e.getMessage(),
                    "code", 401
            ));
        }
    }

    /**
     * 用户登出
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            @RequestHeader("Authorization") String token) {
        
        userService.logout(token);
        
        return ResponseEntity.ok(Map.of(
                "message", "登出成功"
        ));
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getCurrentUser(
            @RequestAttribute("userId") String userId) {
        
        try {
            var user = userService.getUserByUsername(userId);
            return ResponseEntity.ok(Map.of(
                    "userId", user.getId(),
                    "username", user.getUsername(),
                    "email", user.getEmail(),
                    "role", user.getRole(),
                    "status", user.getStatus()
            ));
        } catch (Exception e) {
            log.error("获取用户信息失败", e);
            return ResponseEntity.status(500).body(Map.of(
                    "error", "获取用户信息失败",
                    "code", 500
            ));
        }
    }

    /**
     * 获取客户端 IP 地址
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
