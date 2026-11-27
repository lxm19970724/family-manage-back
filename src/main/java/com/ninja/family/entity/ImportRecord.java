package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("t_import_record")
public class ImportRecord {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    private String type;
    private String file;
    /** 字段名不能叫 rows：ROWS 是 MySQL 保留字，别名不加反引号会语法错误 */
    @TableField("row_count")
    private Integer rowCount;
    @TableField("ok_count")
    private Integer ok;
    @TableField("warn_count")
    private Integer warn;
    @TableField("err_count")
    private Integer err;
    private LocalDateTime time;
    private String status;
}
