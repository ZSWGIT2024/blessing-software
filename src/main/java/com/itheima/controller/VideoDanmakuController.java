package com.itheima.controller;

import com.itheima.pojo.Result;
import com.itheima.pojo.VideoDanmaku;
import com.itheima.service.VideoDanmakuService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/danmaku")
@RequiredArgsConstructor
public class VideoDanmakuController {

    private final VideoDanmakuService videoDanmakuService;

    @PostMapping("/send")
    public Result<VideoDanmaku> sendDanmaku(@RequestBody VideoDanmaku danmaku) {
        if (danmaku.getContent() == null || danmaku.getContent().trim().isEmpty()) {
            return Result.error("弹幕内容不能为空");
        }
        if (danmaku.getContent().length() > 200) {
            return Result.error("弹幕内容不能超过200字");
        }
        VideoDanmaku result = videoDanmakuService.sendDanmaku(danmaku);
        return Result.success(result);
    }

    @GetMapping("/list")
    public Result<List<VideoDanmaku>> getDanmakuList(@RequestParam("videoId") Integer videoId,
                                                      @RequestParam(value = "mediaSource", defaultValue = "user_media") String mediaSource) {
        List<VideoDanmaku> list = videoDanmakuService.getDanmakuList(videoId, mediaSource);
        return Result.success(list);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteDanmaku(@PathVariable("id") Long id,
                                       @RequestParam("userId") Integer userId) {
        videoDanmakuService.deleteDanmaku(id, userId);
        return Result.success();
    }
}
