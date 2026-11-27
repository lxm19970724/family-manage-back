package com.ninja.family.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ninja.family.entity.Announcement;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AnnouncementMapper extends BaseMapper<Announcement> {
}
