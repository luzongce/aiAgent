package lzc.agent.example;

/**
 * 技术架构升级 - 使用示例代码
 * 
 * 此文件展示如何使用新增的架构功能
 */
public class ArchitectureUpgradeExamples {

    // ===========================================
    // 1. 用户认证示例
    // ===========================================
    
    /**
     * 示例 1: 注册新用户
     * 
     * HTTP POST /api/auth/register
     * Content-Type: application/json
     * 
     * Request Body:
     * {
     *   "username": "testuser",
     *   "password": "testpass123",
     *   "email": "test@example.com"
     * }
     * 
     * Response:
     * {
     *   "message": "注册成功",
     *   "userId": 1,
     *   "username": "testuser"
     * }
     */
    public void example1_Register() {
        // 使用 curl 测试
        String curlCommand = """
            curl -X POST http://localhost:8080/api/auth/register \\
              -H "Content-Type: application/json" \\
              -d '{
                "username": "testuser",
                "password": "testpass123",
                "email": "test@example.com"
              }'
            """;
        System.out.println(curlCommand);
    }

    /**
     * 示例 2: 用户登录获取 Token
     * 
     * HTTP POST /api/auth/login
     * Content-Type: application/json
     * 
     * Request Body:
     * {
     *   "username": "testuser",
     *   "password": "testpass123"
     * }
     * 
     * Response:
     * {
     *   "message": "登录成功",
     *   "token": "abc123xyz...",
     *   "username": "testuser"
     * }
     */
    public void example2_Login() {
        String curlCommand = """
            curl -X POST http://localhost:8080/api/auth/login \\
              -H "Content-Type: application/json" \\
              -d '{
                "username": "testuser",
                "password": "testpass123"
              }'
            """;
        System.out.println(curlCommand);
    }

    /**
     * 示例 3: 携带 Token 访问受保护的 API
     * 
     * HTTP POST /api/java-agent/ask
     * Authorization: <your-token>
     * Content-Type: application/json
     * 
     * Request Body:
     * {
     *   "question": "如何创建单例模式？"
     * }
     */
    public void example3_AuthenticatedRequest() {
        String curlCommand = """
            curl -X POST http://localhost:8080/api/java-agent/ask \\
              -H "Authorization: YOUR_TOKEN_HERE" \\
              -H "Content-Type: application/json" \\
              -d '{
                "question": "如何创建单例模式？"
              }'
            """;
        System.out.println(curlCommand);
    }

    /**
     * 示例 4: 获取当前用户信息
     * 
     * HTTP GET /api/auth/me
     * Authorization: <your-token>
     * 
     * Response:
     * {
     *   "userId": 1,
     *   "username": "testuser",
     *   "email": "test@example.com",
     *   "role": "USER",
     *   "status": "ACTIVE"
     * }
     */
    public void example4_GetCurrentUser() {
        String curlCommand = """
            curl -X GET http://localhost:8080/api/auth/me \\
              -H "Authorization: YOUR_TOKEN_HERE"
            """;
        System.out.println(curlCommand);
    }

    // ===========================================
    // 2. API 限流示例
    // ===========================================

    /**
     * 示例 5: 测试限流机制
     * 
     * 快速发送多个请求，触发限流（HTTP 429）
     * 
     * 预期结果：
     * - 前 2 个请求成功（HTTP 200）
     * - 后续请求被限制（HTTP 429）
     */
    public void example5_RateLimitTest() {
        String bashScript = """
            #!/bin/bash
            TOKEN="YOUR_TOKEN_HERE"
            
            for i in {1..10}; do
              echo "Request $i:"
              curl -X POST http://localhost:8080/api/java-agent/ask \\
                -H "Authorization: $TOKEN" \\
                -H "Content-Type: application/json" \\
                -d '{"question":"test"}' \\
                -w "\\nHTTP Status: %{http_code}\\n\\n" &
            done
            
            wait
            """;
        System.out.println(bashScript);
    }

    // ===========================================
    // 3. 审计日志查询示例
    // ===========================================

    /**
     * 示例 6: 查询审计日志 SQL
     * 
     * 从数据库查询审计记录
     */
    public void example6_AuditLogQueries() {
        String sqlQueries = """
            -- 1. 查看最近 100 条审计日志
            SELECT id, user_id, action, method, url, status_code, status, created_at 
            FROM audit_log 
            ORDER BY created_at DESC 
            LIMIT 100;
            
            -- 2. 查看特定用户的所有操作
            SELECT * FROM audit_log 
            WHERE user_id = '1' 
            ORDER BY created_at DESC;
            
            -- 3. 查看所有提问操作
            SELECT * FROM audit_log 
            WHERE action = 'ASK_QUESTION' 
            ORDER BY created_at DESC;
            
            -- 4. 查看失败的请求
            SELECT * FROM audit_log 
            WHERE status = 'FAILURE' 
            ORDER BY created_at DESC;
            
            -- 5. 统计每个用户的请求数量
            SELECT user_id, COUNT(*) as request_count 
            FROM audit_log 
            GROUP BY user_id 
            ORDER BY request_count DESC;
            
            -- 6. 查看平均响应时间
            SELECT action, AVG(processing_time_ms) as avg_time_ms 
            FROM audit_log 
            WHERE processing_time_ms IS NOT NULL 
            GROUP BY action;
            
            -- 7. 删除 30 天前的日志（手动执行）
            DELETE FROM audit_log 
            WHERE created_at < DATE_SUB(NOW(), INTERVAL 30 DAY);
            """;
        System.out.println(sqlQueries);
    }

    // ===========================================
    // 4. Java 代码调用示例
    // ===========================================

    /**
     * 示例 7: 使用 Java HttpClient 调用 API
     */
    public void example7_JavaHttpClient() {
        String javaCode = """
            import java.net.http.*;
            import java.net.URI;
            import java.net.http.HttpRequest;
            import java.net.http.HttpClient;
            
            public class ApiClient {
                private static final String BASE_URL = "http://localhost:8080";
                private static final String TOKEN = "YOUR_TOKEN_HERE";
                
                public static void main(String[] args) throws Exception {
                    HttpClient client = HttpClient.newHttpClient();
                    
                    // 1. 登录
                    String loginJson = "{\\"username\\":\\"test\\",\\"password\\":\\"test123\\"}";
                    HttpRequest loginRequest = HttpRequest.newBuilder()
                        .uri(URI.create(BASE_URL + "/api/auth/login"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(loginJson))
                        .build();
                    
                    HttpResponse<String> loginResponse = client.send(
                        loginRequest, 
                        HttpResponse.BodyHandlers.ofString()
                    );
                    System.out.println("Login Response: " + loginResponse.body());
                    
                    // 提取 Token（实际应解析 JSON）
                    String token = extractToken(loginResponse.body());
                    
                    // 2. 提问
                    String questionJson = "{\\"question\\":\\"如何创建单例模式？\\"}";
                    HttpRequest askRequest = HttpRequest.newBuilder()
                        .uri(URI.create(BASE_URL + "/api/java-agent/ask"))
                        .header("Authorization", token)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(questionJson))
                        .build();
                    
                    HttpResponse<String> askResponse = client.send(
                        askRequest, 
                        HttpResponse.BodyHandlers.ofString()
                    );
                    System.out.println("Ask Response: " + askResponse.body());
                }
                
                private static String extractToken(String response) {
                    // TODO: 使用 Jackson 或 Gson 解析 JSON 提取 token
                    return "extracted_token";
                }
            }
            """;
        System.out.println(javaCode);
    }

    // ===========================================
    // 5. 前端集成示例（Vue.js）
    // ===========================================

    /**
     * 示例 8: Vue.js 前端集成认证
     */
    public void example8_VueIntegration() {
        String vueCode = """
            // src/utils/auth.js
            export const auth = {
              // 保存 Token
              setToken(token) {
                localStorage.setItem('auth_token', token);
              },
              
              // 获取 Token
              getToken() {
                return localStorage.getItem('auth_token');
              },
              
              // 清除 Token
              clearToken() {
                localStorage.removeItem('auth_token');
              },
              
              // 检查是否已登录
              isLoggedIn() {
                return !!this.getToken();
              }
            };
            
            // src/utils/api.js
            import axios from 'axios';
            import { auth } from './auth';
            
            const api = axios.create({
              baseURL: 'http://localhost:8080/api',
              timeout: 30000
            });
            
            // 添加请求拦截器（自动附加 Token）
            api.interceptors.request.use(config => {
              const token = auth.getToken();
              if (token) {
                config.headers.Authorization = token;
              }
              return config;
            });
            
            // 添加响应拦截器（处理 401 错误）
            api.interceptors.response.use(
              response => response,
              error => {
                if (error.response && error.response.status === 401) {
                  // Token 过期或无效，清除并跳转登录页
                  auth.clearToken();
                  window.location.href = '/login';
                }
                return Promise.reject(error);
              }
            );
            
            export default api;
            
            // src/views/Chat.vue
            <script setup>
            import api from '@/utils/api';
            import { auth } from '@/utils/auth';
            
            const sendMessage = async (question) => {
              try {
                const response = await api.post('/java-agent/ask', {
                  question: question
                });
                console.log('AI Answer:', response.data.answer);
              } catch (error) {
                console.error('请求失败:', error);
              }
            };
            </script>
            """;
        System.out.println(vueCode);
    }

    // ===========================================
    // 主方法 - 运行查看所有示例
    // ===========================================
    
    public static void main(String[] args) {
        ArchitectureUpgradeExamples examples = new ArchitectureUpgradeExamples();
        
        System.out.println("=== 技术架构升级使用示例 ===\n");
        
        System.out.println("1. 用户注册示例:");
        examples.example1_Register();
        System.out.println("\n");
        
        System.out.println("2. 用户登录示例:");
        examples.example2_Login();
        System.out.println("\n");
        
        System.out.println("3. 认证请求示例:");
        examples.example3_AuthenticatedRequest();
        System.out.println("\n");
        
        System.out.println("4. 获取当前用户示例:");
        examples.example4_GetCurrentUser();
        System.out.println("\n");
        
        System.out.println("5. 限流测试示例:");
        examples.example5_RateLimitTest();
        System.out.println("\n");
        
        System.out.println("6. 审计日志查询 SQL:");
        examples.example6_AuditLogQueries();
        System.out.println("\n");
        
        System.out.println("7. Java HttpClient 示例:");
        examples.example7_JavaHttpClient();
        System.out.println("\n");
        
        System.out.println("8. Vue.js 集成示例:");
        examples.example8_VueIntegration();
    }
}
