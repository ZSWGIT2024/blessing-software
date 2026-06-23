package com.itheima.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.LocalDateTime;

/**
 * ES 媒体作品文档（user_media + submit_media 合并索引）
 */
@Document(indexName = "media_index")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MediaDocument {

    @Id
    private String id;

    private Integer userId;

    @Field(type = FieldType.Keyword)
    private String username;

    /** 标题首字母（A-Z / 0-9 / #），用于按首字母筛选 */
    @Field(type = FieldType.Keyword)
    private String titleFirstLetter;

    @Field(type = FieldType.Keyword)
    private String mediaType;

    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String filename;

    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String description;

    @Field(type = FieldType.Keyword)
    private String category;

    /** "user_media" 或 "submit_media" */
    @Field(type = FieldType.Keyword)
    private String mediaSource;

    @Field(type = FieldType.Keyword)
    private String status;

    @Field(type = FieldType.Boolean)
    private Boolean isPublic;

    @Field(type = FieldType.Integer)
    private Integer viewCount;

    @Field(type = FieldType.Integer)
    private Integer likeCount;

    @Field(type = FieldType.Keyword)
    private String tags;

    private String thumbnailPath;
    private String filePath;

    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime uploadTime;

    @Field(type = FieldType.Integer)
    private Integer width;

    @Field(type = FieldType.Integer)
    private Integer height;
}
