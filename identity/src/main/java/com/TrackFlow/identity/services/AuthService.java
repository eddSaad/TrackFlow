package com.TrackFlow.identity.services;

import com.TrackFlow.identity.dtos.request.LoginRequest;
import com.TrackFlow.identity.dtos.response.LoginResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);
}
