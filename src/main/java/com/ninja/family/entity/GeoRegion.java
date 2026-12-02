package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.util.List;

/** 行政区元数据（GeoJSON 三级下钻用）。center/centroid 存 [lng,lat]。 */
@Data
@TableName(value = "t_geo_region", autoResultMap = true)
public class GeoRegion {
    @TableId
    private String adcode;
    @TableField("parent_adcode")
    private String parentAdcode;
    private Integer level;
    private String name;
    @TableField("short_name")
    private String shortName;
    @TableField(value = "center", typeHandler = JacksonTypeHandler.class)
    private List<Double> center;
    @TableField(value = "centroid", typeHandler = JacksonTypeHandler.class)
    private List<Double> centroid;
    private Integer enabled;
}
