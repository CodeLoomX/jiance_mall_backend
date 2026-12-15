package com.jiance.business.content.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.jiance.business.content.vo.HomeCourseCardVO;
import com.jiance.business.content.vo.HomeProductCardVO;
import com.jiance.business.content.vo.HomeVideoCardVO;

/**
 * 小程序首页推荐与全局搜索只读聚合 Mapper
 * <p>仅执行跨表只读查询，避免与其他业务域 Service 产生循环依赖。</p>
 */
public interface ContentHomeMapper
{
    List<HomeProductCardVO> selectProductShortcuts();
    /** 查询首页热门推荐认证课程（上架且 is_home_recommend = 1） */
    List<HomeCourseCardVO> selectHomeHotCourses(@Param("limit") int limit);

    /** 查询首页 2x2 推荐商品（上架且 is_home_recommend = 1） */
    List<HomeProductCardVO> selectHomeRecommendProducts(@Param("limit") int limit);

    /** 全局关键字搜索已上架认证课程 */
    List<HomeCourseCardVO> searchCourses(@Param("keyword") String keyword, @Param("limit") int limit);

    /** 全局关键字搜索已上架商城商品 */
    List<HomeProductCardVO> searchProducts(@Param("keyword") String keyword, @Param("limit") int limit);

    /** 全局关键字搜索已上架工匠视频（仅返回封面等元数据，不返回视频流） */
    List<HomeVideoCardVO> searchVideos(@Param("keyword") String keyword, @Param("limit") int limit);
}
