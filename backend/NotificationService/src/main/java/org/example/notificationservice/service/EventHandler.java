package org.example.notificationservice.service;

import org.example.notificationservice.entity.Notification;
import org.example.notificationservice.enums.EventType;

import java.util.List;

public interface EventHandler<T> {
    EventType eventType();
    Class<T> eventClass();
    List<Notification> handle(T event);
}
