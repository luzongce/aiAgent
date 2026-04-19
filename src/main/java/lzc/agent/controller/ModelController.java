package lzc.agent.controller;

import lzc.agent.config.AiModelConfig;
import lzc.agent.enums.AiModelEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 模型管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/model")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ModelController {

    private final AiModelConfig aiModelConfig;

    /**
     * 获取当前模型
     */
    @GetMapping("/current")
    public ResponseEntity<Map<String, Object>> getCurrentModel() {
        Map<String, Object> result = new HashMap<>();
        result.put("currentModel", aiModelConfig.getCurrentModel());
        
        AiModelEnum modelEnum = AiModelEnum.fromCode(aiModelConfig.getCurrentModel());
        result.put("modelName", modelEnum.getName());
        result.put("description", modelEnum.getDescription());
        
        return ResponseEntity.ok(result);
    }

    /**
     * 获取所有可用模型
     */
    @GetMapping("/list")
    public ResponseEntity<List<Map<String, Object>>> getModelList() {
        List<Map<String, Object>> models = new ArrayList<>();
        
        for (AiModelEnum model : AiModelEnum.values()) {
            Map<String, Object> modelInfo = new HashMap<>();
            modelInfo.put("code", model.getCode());
            modelInfo.put("name", model.getName());
            modelInfo.put("description", model.getDescription());
            modelInfo.put("active", model.getCode().equals(aiModelConfig.getCurrentModel()));
            models.add(modelInfo);
        }
        
        return ResponseEntity.ok(models);
    }

    /**
     * 切换模型
     */
    @PostMapping("/switch")
    public ResponseEntity<Map<String, Object>> switchModel(@RequestBody Map<String, String> request) {
        String modelCode = request.get("model");
        
        if (modelCode == null || modelCode.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "模型编码不能为空"
            ));
        }
        
        AiModelEnum modelEnum = AiModelEnum.fromCode(modelCode);
        aiModelConfig.setCurrentModel(modelEnum.getCode());
        
        log.info("切换 AI 模型：{} -> {}", modelCode, modelEnum.getName());
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("currentModel", modelEnum.getCode());
        result.put("modelName", modelEnum.getName());
        
        return ResponseEntity.ok(result);
    }

    /**
     * 获取模型配置详情
     */
    @GetMapping("/{modelCode}/config")
    public ResponseEntity<Map<String, Object>> getModelConfig(@PathVariable String modelCode) {
        Map<String, Object> config = new HashMap<>();
        
        switch (modelCode.toLowerCase()) {
            case "spark":
                config.put("model", aiModelConfig.getSpark().getModel());
                config.put("temperature", aiModelConfig.getSpark().getTemperature());
                config.put("maxTokens", aiModelConfig.getSpark().getMaxTokens());
                break;
            case "openai":
                config.put("model", aiModelConfig.getOpenai().getModel());
                config.put("temperature", aiModelConfig.getOpenai().getTemperature());
                config.put("maxTokens", aiModelConfig.getOpenai().getMaxTokens());
                break;
            case "deepseek":
                config.put("model", aiModelConfig.getDeepseek().getModel());
                config.put("temperature", aiModelConfig.getDeepseek().getTemperature());
                config.put("maxTokens", aiModelConfig.getDeepseek().getMaxTokens());
                break;
            case "zhipu":
                config.put("model", aiModelConfig.getZhipu().getModel());
                config.put("temperature", aiModelConfig.getZhipu().getTemperature());
                config.put("maxTokens", aiModelConfig.getZhipu().getMaxTokens());
                break;
            default:
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "不支持的模型：" + modelCode
                ));
        }
        
        config.put("modelCode", modelCode);
        return ResponseEntity.ok(config);
    }
}
