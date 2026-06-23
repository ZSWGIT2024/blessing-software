package com.itheima.service.impl;

import com.github.houbb.sensitive.word.bs.SensitiveWordBs;
import com.github.houbb.sensitive.word.support.allow.WordAllows;
import com.github.houbb.sensitive.word.support.deny.WordDenys;
import com.itheima.common.RedisConstants;
import com.itheima.utils.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class SensitiveFilterService {

    private final RedisUtil redisUtil;

    private static final String SENSITIVE_WORDS_FILE = "sensitive-words.txt";

    /** 动态敏感词集合（线程安全），增删后触发引擎重建 */
    private final Set<String> dynamicDenyWords = ConcurrentHashMap.newKeySet();

    /** DFA 引擎引用，volatile 保证多线程可见性 */
    private volatile SensitiveWordBs sensitiveWordBs;

    @PostConstruct
    public void init() {
        loadCustomSensitiveWords();
        rebuildEngine();
    }

    // ==================== 引擎生命周期 ====================

    /** 重建 DFA 引擎，synchronized 防止并发重建 */
    private synchronized void rebuildEngine() {
        List<String> words = new ArrayList<>(dynamicDenyWords);
        this.sensitiveWordBs = SensitiveWordBs.newInstance()
                .wordDeny(WordDenys.chains(WordDenys.defaults(), () -> words))
                .wordAllow(WordAllows.defaults())
                .ignoreCase(true)
                .ignoreWidth(true)
                .ignoreNumStyle(true)
                .ignoreChineseStyle(true)
                .ignoreEnglishStyle(true)
                .ignoreRepeat(true)
                .enableNumCheck(true)
                .enableEmailCheck(true)
                .enableUrlCheck(true)
                .enableWordCheck(true)
                .numCheckLen(8)
                .init();
        log.info("DFA 引擎重建完成，动态敏感词数量: {}", words.size());
    }

    // ==================== 词库加载 ====================

    private void loadCustomSensitiveWords() {
        try {
            // 1. 优先从 Redis 加载
            Set<Object> cachedWords = redisUtil.sMembers(RedisConstants.SENSITIVE_WORDS_KEY);
            if (cachedWords != null && !cachedWords.isEmpty()) {
                for (Object w : cachedWords) {
                    if (w instanceof String && !((String) w).trim().isEmpty()) {
                        dynamicDenyWords.add(((String) w).trim());
                    }
                }
                log.info("从 Redis 加载自定义敏感词，数量: {}", dynamicDenyWords.size());
                return;
            }

            // 2. 从文件加载
            ClassPathResource resource = new ClassPathResource(SENSITIVE_WORDS_FILE);
            if (!resource.exists()) {
                log.warn("自定义敏感词文件不存在: {}", SENSITIVE_WORDS_FILE);
                return;
            }

            List<String> fileWords = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(resource.getInputStream()))) {
                String word;
                while ((word = reader.readLine()) != null) {
                    word = word.trim();
                    if (!word.isEmpty()) {
                        fileWords.add(word);
                    }
                }
            }

            dynamicDenyWords.addAll(fileWords);
            log.info("从文件加载自定义敏感词成功，数量: {}", fileWords.size());

            // 3. 保存到 Redis
            saveToRedis(fileWords);

        } catch (Exception e) {
            log.error("加载自定义敏感词失败", e);
        }
    }

    private void saveToRedis(List<String> words) {
        try {
            if (!words.isEmpty()) {
                redisUtil.sAdd(RedisConstants.SENSITIVE_WORDS_KEY, words.toArray());
                redisUtil.expire(RedisConstants.SENSITIVE_WORDS_KEY,
                        RedisConstants.SENSITIVE_WORDS_TTL, java.util.concurrent.TimeUnit.MINUTES);
                log.info("自定义敏感词已保存到 Redis，数量: {}", words.size());
            }
        } catch (Exception e) {
            log.error("保存自定义敏感词到 Redis 失败", e);
        }
    }

    // ==================== 过滤方法 ====================

    public String filter(String text) {
        if (text == null || text.trim().isEmpty()) {
            return text;
        }
        try {
            SensitiveWordBs engine = this.sensitiveWordBs;
            if (!engine.contains(text)) {
                return text;
            }
            String filteredText = engine.replace(text);
            if (isAllSameChar(filteredText, '*')) {
                log.warn("文本内容全是敏感词");
                return null;
            }
            return filteredText;
        } catch (Exception e) {
            log.error("敏感词过滤失败", e);
            return text;
        }
    }

    public boolean containsSensitiveWord(String text) {
        if (text == null || text.trim().isEmpty()) {
            return false;
        }
        try {
            return sensitiveWordBs.contains(text);
        } catch (Exception e) {
            log.error("检查敏感词失败", e);
            return false;
        }
    }

    public List<String> findAllSensitiveWords(String text) {
        if (text == null || text.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            return sensitiveWordBs.findAll(text);
        } catch (Exception e) {
            log.error("查找敏感词失败", e);
            return Collections.emptyList();
        }
    }

    public Object findFirstSensitiveWord(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return sensitiveWordBs.findFirst(text);
        } catch (Exception e) {
            log.error("查找第一个敏感词失败", e);
            return null;
        }
    }

    public String filterWithStrategy(String text, String strategy) {
        if (text == null || text.trim().isEmpty()) {
            return text;
        }
        try {
            SensitiveWordBs engine = this.sensitiveWordBs;
            switch (strategy) {
                case "strict":
                    return engine.contains(text) ? null : text;
                case "highlight":
                    List<String> words = engine.findAll(text);
                    String result = text;
                    for (String w : words) {
                        result = result.replace(w, "[" + w + "]");
                    }
                    return result;
                default:
                    return engine.replace(text);
            }
        } catch (Exception e) {
            log.error("策略过滤失败", e);
            return text;
        }
    }

    public String filterWithCustomReplace(String text, Character replacement) {
        if (text == null || text.trim().isEmpty()) {
            return text;
        }
        char rep = replacement != null ? replacement : '*';
        try {
            SensitiveWordBs engine = this.sensitiveWordBs;
            if (!engine.contains(text)) {
                return text;
            }
            List<String> words = engine.findAll(text);
            String filteredText = text;
            for (String w : words) {
                filteredText = filteredText.replace(w, String.valueOf(rep));
            }
            if (isAllSameChar(filteredText, rep)) {
                log.warn("文本内容全是敏感词");
                return null;
            }
            return filteredText;
        } catch (Exception e) {
            log.error("敏感词过滤失败", e);
            return text;
        }
    }

    private boolean isAllSameChar(String text, char ch) {
        if (text == null) return false;
        return text.chars().allMatch(c -> c == ch);
    }

    // ==================== 敏感词管理（增/删/重载） ====================

    public void addSensitiveWord(String word) {
        if (word == null || word.trim().isEmpty()) {
            return;
        }
        word = word.trim();

        // 1. 持久化到 Redis
        redisUtil.sAdd(RedisConstants.SENSITIVE_WORDS_KEY, word);

        // 2. 加入内存集合并重建引擎
        dynamicDenyWords.add(word);
        rebuildEngine();

        log.info("已添加敏感词并重建引擎: {}", word);
    }

    public void addSensitiveWords(List<String> words) {
        if (words == null || words.isEmpty()) {
            return;
        }

        List<String> validWords = words.stream()
                .filter(w -> w != null && !w.trim().isEmpty())
                .map(String::trim)
                .toList();
        if (validWords.isEmpty()) {
            return;
        }

        // 1. 持久化到 Redis
        redisUtil.sAdd(RedisConstants.SENSITIVE_WORDS_KEY, validWords.toArray());

        // 2. 加入内存集合并重建引擎
        dynamicDenyWords.addAll(validWords);
        rebuildEngine();

        log.info("已批量添加 {} 个敏感词并重建引擎", validWords.size());
    }

    public void removeSensitiveWord(String word) {
        if (word == null || word.trim().isEmpty()) {
            return;
        }
        word = word.trim();

        // 1. 从 Redis 删除
        redisUtil.sRemove(RedisConstants.SENSITIVE_WORDS_KEY, word);

        // 2. 从内存集合移除并重建引擎
        dynamicDenyWords.remove(word);
        rebuildEngine();

        log.info("已删除敏感词并重建引擎: {}", word);
    }

    public void reloadSensitiveWords() {
        // 从 Redis 重新加载，覆盖内存集合
        Set<Object> cachedWords = redisUtil.sMembers(RedisConstants.SENSITIVE_WORDS_KEY);
        if (cachedWords != null) {
            dynamicDenyWords.clear();
            for (Object w : cachedWords) {
                if (w instanceof String && !((String) w).trim().isEmpty()) {
                    dynamicDenyWords.add(((String) w).trim());
                }
            }
            rebuildEngine();
            log.info("重新加载敏感词库成功，数量: {}", dynamicDenyWords.size());
        }
    }

    /** 获取所有自定义敏感词（从 Redis） */
    public List<String> listCustomWords() {
        Set<Object> cachedWords = redisUtil.sMembers(RedisConstants.SENSITIVE_WORDS_KEY);
        if (cachedWords == null || cachedWords.isEmpty()) {
            return Collections.emptyList();
        }
        return cachedWords.stream()
                .filter(w -> w instanceof String)
                .map(w -> (String) w)
                .sorted()
                .toList();
    }

    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        Long customCount = redisUtil.sSize(RedisConstants.SENSITIVE_WORDS_KEY);
        stats.put("customWordCount", customCount != null ? customCount : 0);
        stats.put("memoryWordCount", dynamicDenyWords.size());
        stats.put("lastReloadTime", new Date());
        return stats;
    }
}
