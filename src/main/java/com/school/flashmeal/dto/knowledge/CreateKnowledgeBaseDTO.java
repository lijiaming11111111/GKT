package com.school.flashmeal.dto.knowledge;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateKnowledgeBaseDTO {

    @Schema(description = "知识库名称")
    @NotBlank(message = "知识库名称不能为空")
    @Size(max = 100, message = "知识库名称不能超过100个字符")
    private String name;

    @Schema(description = "知识库描述")
    @Size(max = 500, message = "知识库描述不能超过500个字符")
    private String description;
}
