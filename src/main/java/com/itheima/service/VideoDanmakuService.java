package com.itheima.service;

import com.itheima.pojo.VideoDanmaku;

import java.math.BigDecimal;
import java.util.List;

public interface VideoDanmakuService {

    VideoDanmaku sendDanmaku(VideoDanmaku danmaku);

    List<VideoDanmaku> getDanmakuList(Integer videoId, String mediaSource);

    List<VideoDanmaku> getDanmakuByTimeRange(Integer videoId, String mediaSource, BigDecimal startTime, BigDecimal endTime);

    void deleteDanmaku(Long id, Integer userId);
}
