package com.itheima.service.impl;

import com.itheima.mapper.VideoDanmakuMapper;
import com.itheima.pojo.VideoDanmaku;
import com.itheima.service.VideoDanmakuService;
import com.itheima.utils.ThreadLocalUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoDanmakuServiceImpl implements VideoDanmakuService {

    private final VideoDanmakuMapper videoDanmakuMapper;

    @Override
    public VideoDanmaku sendDanmaku(VideoDanmaku danmaku) {
        Integer userId = ThreadLocalUtil.getUserId();
        danmaku.setUserId(userId);
        if (danmaku.getColor() == null || danmaku.getColor().isEmpty()) {
            danmaku.setColor("#ffffff");
        }
        if (danmaku.getFontSize() == null || danmaku.getFontSize() == 0) {
            danmaku.setFontSize(18);
        }
        if (danmaku.getMediaSource() == null || danmaku.getMediaSource().isEmpty()) {
            danmaku.setMediaSource("user_media");
        }
        videoDanmakuMapper.insert(danmaku);
        log.info("用户 {} 发送弹幕: videoId={}, position={}", userId, danmaku.getVideoId(), danmaku.getPosition());
        return danmaku;
    }

    @Override
    public List<VideoDanmaku> getDanmakuList(Integer videoId, String mediaSource) {
        return videoDanmakuMapper.selectByVideo(videoId, mediaSource);
    }

    @Override
    public List<VideoDanmaku> getDanmakuByTimeRange(Integer videoId, String mediaSource,
                                                     BigDecimal startTime, BigDecimal endTime) {
        return videoDanmakuMapper.selectByVideoAndTimeRange(videoId, mediaSource, startTime, endTime);
    }

    @Override
    public void deleteDanmaku(Long id, Integer userId) {
        videoDanmakuMapper.deleteById(id, userId);
    }
}
