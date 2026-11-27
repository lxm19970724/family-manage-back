package com.ninja.family.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ninja.family.entity.Member;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MemberMapper extends BaseMapper<Member> {
}
