package com.school.flashmeal.controller;

import com.school.flashmeal.service.CustomerService;
import com.school.flashmeal.service.TaskService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/task")
@Tag(name = "任务管理", description = "任务相关接口")
@RequiredArgsConstructor
public class TaskController {

    @Autowired
    private TaskService taskService;

}
