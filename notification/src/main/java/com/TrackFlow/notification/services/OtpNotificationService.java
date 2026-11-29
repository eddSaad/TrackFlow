package com.TrackFlow.notification.services;

import com.TrackFlow.notification.dtos.request.SendOtpRequest;

public interface OtpNotificationService {
    public void sendOtp(SendOtpRequest request);
}
