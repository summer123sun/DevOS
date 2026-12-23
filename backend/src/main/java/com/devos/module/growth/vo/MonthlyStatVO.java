package com.devos.module.growth.vo;

import lombok.Data;

@Data
public class MonthlyStatVO {

    /** yyyy-MM */
    private String month;
    private Integer totalMinutes;
    private Integer recordCount;
}
