package com.TrackFlow.notification.services;

import com.TrackFlow.notification.dtos.request.SendInvitationRequest;
import com.TrackFlow.notification.dtos.request.SendPasswordCodeRequest;

public interface AccountNotificationService {

    void sendInvitation(SendInvitationRequest request);

    void sendPasswordCode(SendPasswordCodeRequest request);
}
