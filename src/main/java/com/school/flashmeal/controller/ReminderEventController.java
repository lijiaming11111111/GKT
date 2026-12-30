package com.school.flashmeal.controller;

import com.school.flashmeal.service.ReminderEventService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/customer")
@Tag(name = "联系人管理", description = "联系人相关接口")
@RequiredArgsConstructor
public class ReminderEventController {

    @Autowired
    private ReminderEventService reminderEventService;

}
