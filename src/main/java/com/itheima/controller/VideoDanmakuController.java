package com.itheima.controller;

import com.itheima.pojo.Result;
import com.itheima.pojo.VideoDanmaku;
import com.itheima.service.VideoDanmakuService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/danmaku")
@RequiredArgsConstructor
public class VideoDanmakuController {

    private final VideoDanmakuService videoDanmakuService;

    /**
     * 发送弹幕
     */
    @PostMapping("/send")
    public Result<VideoDanmaku> sendDanmaku(@RequestBody VideoDanmaku danmaku) {
        try {
            if (danmaku.getContent() == null || danmaku.getContent().trim().isEmpty()) {
                return Result.error("弹幕内容不能为空");
            }
            if (danmaku.getContent().length() > 200) {
                return Result.error("弹幕内容不能超过200字");
            }
            VideoDanmaku result = videoDanmakuService.sendDanmaku(danmaku);
            return Result.success(result);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取视频弹幕列表
     */
    @GetMapping("/list")
    public Result<List<VideoDanmaku>> getDanmakuList(@RequestParam("videoId") Integer videoId,
                                                      @RequestParam(value = "mediaSource", defaultValue = "user_media") String mediaSource) {
        try {
            List<VideoDanmaku> list = videoDanmakuService.getDanmakuList(videoId, mediaSource);
            return Result.success(list);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除弹幕（仅本人可删除）
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteDanmaku(@PathVariable("id") Long id,
                                       @RequestParam("userId") Integer userId) {
        try {
            videoDanmakuService.deleteDanmaku(id, userId);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
