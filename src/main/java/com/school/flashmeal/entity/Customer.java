package com.school.flashmeal.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 客户表 gkt_crm_customer
 */
@Data
public class Customer {
    /** 客户表id */
    private Long id;

    /** 用户表id */
    private Long userId;

    /** 客户名称 */
    private String name;

    /** 所属企业 */
    private String industry;

    /** 所属地区 */
    private String region;

    /** 企业规模 */
    private String scale;

    /** 客户联系电话 */
    private String phone;

    /** 客户邮箱 */
    private String email;

    /** 客户状态(0:潜在;1:跟进中;2:成交;3:流失) */
    private Integer status;

    /** 最近跟进时间 */
    private LocalDateTime lastFollowTime;

    /** 下次跟进时间 */
    private LocalDateTime nextFollowTime;

    /** 创建人id */
    private Long createBy;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新人id */
    private Long updateBy;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
