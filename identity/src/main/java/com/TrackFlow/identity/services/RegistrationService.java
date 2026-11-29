package com.TrackFlow.identity.services;

import com.TrackFlow.identity.dtos.request.*;
import com.TrackFlow.identity.dtos.response.RegisterResponse;
import com.TrackFlow.identity.dtos.response.StartRegistrationResponse;

public interface RegistrationService {
    StartRegistrationResponse startRegistration(StartRegistrationRequest request);
    public void verifyContact(VerifyContactRequest request);
    void verifyCode(VerifyCodeRequest request);
    void resendCode(ResendCodeRequest request);
    RegisterResponse completeRegistration(CompleteRegistrationRequest request);
}