package com.school.flashmeal.dto.customer;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CreateCustomerDTO {
    @NotBlank(message = "客户名称不能为空")
    @Size(max = 255, message = "客户名称长度不能超过255")
    @Schema(description = "客户名称")
    private String name;

    @Size(max = 64, message = "所属企业长度不能超过64")
    @Schema(description = "所属企业")
    private String industry;

    @Size(max = 128, message = "所属地区长度不能超过128")
    @Schema(description = "所属地区")
    private String region;

    @Size(max = 64, message = "企业规模长度不能超过64")
    @Schema(description = "企业规模")
    private String scale;

    @Size(max = 32, message = "联系电话长度不能超过32")
    @Schema(description = "客户联系电话")
    private String phone;

    @Email(message = "邮箱格式不正确")
    @Size(max = 255, message = "邮箱长度不能超过255")
    @Schema(description = "客户邮箱")
    private String email;

    @Min(value = 0, message = "客户状态不合法")
    @Max(value = 3, message = "客户状态不合法")
    @Schema(description = "客户状态(0:潜在;1:跟进中;2:成交;3:流失)，默认0")
    private Integer status;

    @Schema(description = "最近跟进时间(传yyyy-mm-dd HH:mm:ss)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime lastFollowTime;

    @Schema(description = "下次跟进时间(传yyyy-mm-dd HH:mm:ss)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime nextFollowTime;
}
