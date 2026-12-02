package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/** 行政区 GeoJSON 切片：key 为父级 adcode，geojson 为其下级要素集合。 */
@Data
@TableName(value = "t_geo_geometry", autoResultMap = true)
public class GeoGeometry {
    @TableId
    private String adcode;
    private String name;
    @TableField(value = "geojson", typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> geojson;
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
