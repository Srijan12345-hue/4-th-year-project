package com.example.demo.notice;

import com.example.demo.user.Role;

import java.util.Set;

/** Published when an admin posts a notice; consumed by the notification service. */
public record NoticeCreatedEvent(Long noticeId, String title, String body, Set<Role> roles, String createdByName) {
}
