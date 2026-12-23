package com.TrackFlow.identity.services;

import com.TrackFlow.identity.dtos.request.ResetPasswordRequest;

public interface PasswordService {

    /** Runs in the background, so that the caller cannot learn whether the account exists. */
    void requestCode(String email);

    void resetPassword(ResetPasswordRequest request);
}
