package com.itheima.mapper;

import com.itheima.pojo.Favorite;
import com.itheima.pojo.FavoriteFolder;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface FavoriteMapper {

    // ==================== Folder Methods ====================

    @Insert("INSERT INTO favorite_folder (user_id, folder_name, description, is_private, sort_order, create_time, update_time) " +
            "VALUES (#{userId}, #{folderName}, #{description}, #{isPrivate}, #{sortOrder}, #{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertFolder(FavoriteFolder folder);

    @Update("UPDATE favorite_folder SET folder_name = #{folderName}, description = #{description}, " +
            "is_private = #{isPrivate}, sort_order = #{sortOrder}, update_time = NOW() WHERE id = #{id}")
    int updateFolder(FavoriteFolder folder);

    @Delete("DELETE FROM favorite_folder WHERE id = #{id} AND user_id = #{userId}")
    int deleteFolder(@Param("id") Integer id, @Param("userId") Integer userId);

    @Select("SELECT * FROM favorite_folder WHERE id = #{id}")
    FavoriteFolder selectFolderById(@Param("id") Integer id);

    @Select("SELECT * FROM favorite_folder WHERE user_id = #{userId} ORDER BY sort_order")
    List<FavoriteFolder> selectFoldersByUser(@Param("userId") Integer userId);

    /** 查询用户的收藏夹（带收藏数量），通过 XML 实现 */
    List<FavoriteFolder> selectFoldersWithCount(@Param("userId") Integer userId);

    @Select("SELECT COUNT(*) FROM favorite_folder WHERE user_id = #{userId}")
    int countFoldersByUser(@Param("userId") Integer userId);

    // ==================== Favorite Methods ====================

    @Insert("INSERT INTO favorite (user_id, media_id, media_source, folder_id, create_time) " +
            "VALUES (#{userId}, #{mediaId}, #{mediaSource}, #{folderId}, #{createTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Favorite favorite);

    @Delete("DELETE FROM favorite WHERE id = #{id} AND user_id = #{userId}")
    int delete(@Param("id") Integer id, @Param("userId") Integer userId);

    // 聊天资源收藏（image_url存储资源URL，tags='chat_resource'标记类型）
    @Insert("INSERT INTO favorite (user_id, media_id, media_source, tags, image_url, remark, create_time) " +
            "VALUES (#{userId}, #{mediaId}, #{mediaSource}, #{tags}, #{imageUrl}, #{remark}, #{createTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertChatFavorite(Favorite favorite);

    @Delete("DELETE FROM favorite WHERE user_id = #{userId} AND media_source = 'public_source' AND tags = 'chat_resource' AND image_url = #{imageUrl}")
    int deleteChatFavorite(@Param("userId") Integer userId, @Param("imageUrl") String imageUrl);

    @Select("SELECT * FROM favorite WHERE user_id = #{userId} AND media_source = 'public_source' AND tags = 'chat_resource' AND image_url = #{imageUrl}")
    Favorite selectChatFavoriteByUrl(@Param("userId") Integer userId, @Param("imageUrl") String imageUrl);

    @Select("SELECT * FROM favorite WHERE user_id = #{userId} AND media_id = #{mediaId} AND media_source = #{mediaSource}")
    Favorite selectByUserAndMedia(@Param("userId") Integer userId, @Param("mediaId") Integer mediaId,
                                  @Param("mediaSource") String mediaSource);

    @Select("SELECT CONCAT(media_source, ':', media_id) FROM favorite WHERE user_id = #{userId}")
    List<String> selectUserFavoriteMediaIds(@Param("userId") Integer userId);

    @Select("<script>SELECT media_id FROM favorite WHERE user_id = #{userId} AND media_source = #{mediaSource} AND media_id IN " +
            "<foreach item='id' collection='ids' open='(' separator=',' close=')'>#{id}</foreach></script>")
    java.util.Set<Integer> selectFavoritedMediaIds(@Param("userId") Integer userId, @Param("mediaSource") String mediaSource,
                                                    @Param("ids") List<Integer> ids);

    @Delete("DELETE FROM favorite WHERE media_id = #{mediaId} AND media_source = #{mediaSource} AND user_id = #{userId}")
    int deleteByMediaId(@Param("mediaId") Integer mediaId, @Param("mediaSource") String mediaSource,
                        @Param("userId") Integer userId);

    // 联表查询使用 COALESCE 同时兼容 user_media、submit_media 和 public_source
    String JOIN_MEDIA_SQL = "SELECT f.id, f.user_id, f.media_id, f.media_source, f.folder_id, f.folder_name, f.tags, f.remark, f.is_private, f.create_time, f.update_time, f.image_url as imageUrl, " +
            "COALESCE(um.file_path, sm.file_path, f.image_url) as mediaFilePath, " +
            "COALESCE(um.thumbnail_path, sm.thumbnail_path, f.image_url) as mediaThumbPath, " +
            "COALESCE(um.filename, sm.filename, f.remark) as mediaFilename, " +
            "COALESCE(um.media_type, sm.media_type, " +
            "  CASE " +
            "    WHEN f.media_source = 'public_source' AND (LOWER(f.image_url) LIKE '%.mp4' OR LOWER(f.image_url) LIKE '%.webm' OR LOWER(f.image_url) LIKE '%.mov' OR LOWER(f.image_url) LIKE '%.avi' OR LOWER(f.image_url) LIKE '%.mkv') THEN 'video' " +
            "    WHEN f.media_source = 'public_source' THEN 'image' " +
            "  END) as mediaType " +
            "FROM favorite f " +
            "LEFT JOIN user_media um ON f.media_id = um.id AND f.media_source = 'user_media' " +
            "LEFT JOIN submit_media sm ON f.media_id = sm.id AND f.media_source = 'submit_media' ";

    @Select(JOIN_MEDIA_SQL +
            "WHERE f.folder_id = #{folderId} AND f.user_id = #{userId} " +
            "ORDER BY f.create_time DESC LIMIT #{limit} OFFSET #{offset}")
    List<Favorite> selectByFolder(@Param("folderId") Integer folderId,
                                  @Param("userId") Integer userId,
                                  @Param("offset") Integer offset,
                                  @Param("limit") Integer limit);

    @Select(JOIN_MEDIA_SQL +
            "WHERE f.folder_id = #{folderId} " +
            "ORDER BY f.create_time DESC LIMIT #{limit} OFFSET #{offset}")
    List<Favorite> selectByFolderPublic(@Param("folderId") Integer folderId,
                                        @Param("offset") Integer offset,
                                        @Param("limit") Integer limit);

    @Select(JOIN_MEDIA_SQL +
            "WHERE f.user_id = #{userId} AND f.folder_id = 0 " +
            "ORDER BY f.create_time DESC LIMIT #{limit} OFFSET #{offset}")
    List<Favorite> selectByUser(@Param("userId") Integer userId,
                                @Param("offset") Integer offset,
                                @Param("limit") Integer limit);

    @Select("SELECT COUNT(*) FROM favorite WHERE user_id = #{userId}")
    int countByUser(@Param("userId") Integer userId);

    @Select("SELECT COUNT(*) FROM favorite WHERE folder_id = #{folderId}")
    int countByFolder(@Param("folderId") Integer folderId);

    @Update("UPDATE favorite SET folder_id = #{folderId} WHERE id = #{id}")
    int moveToFolder(@Param("id") Integer id, @Param("folderId") Integer folderId);

    @Update("UPDATE favorite SET folder_id = 0 WHERE id = #{id}")
    int removeFromFolder(@Param("id") Integer id);

    /** 批量移动收藏到指定收藏夹，通过 XML 实现 */
    int batchMoveToFolder(@Param("ids") List<Integer> ids, @Param("folderId") Integer folderId);

    /** 批量移出收藏夹，通过 XML 实现 */
    int batchRemoveFromFolder(@Param("ids") List<Integer> ids);

    /** 批量删除收藏，通过 XML 实现 */
    int batchDelete(@Param("ids") List<Integer> ids, @Param("userId") Integer userId);

    @Update("UPDATE favorite SET folder_id = 0 WHERE folder_id = #{folderId}")
    int clearFolderByFolderId(@Param("folderId") Integer folderId);
}
