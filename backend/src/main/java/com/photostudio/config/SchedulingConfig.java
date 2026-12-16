package com.photostudio.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** 启用定时任务（超时自动取消，F-BK-10） */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
