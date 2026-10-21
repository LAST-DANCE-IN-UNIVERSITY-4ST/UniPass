package vn.unipass.service;

import vn.unipass.dto.request.auth.LoginRequest;
import vn.unipass.dto.request.auth.RegisterRequest;
import vn.unipass.dto.response.auth.AuthResponse;
import vn.unipass.dto.response.auth.UserResponse;

public interface AuthService {

    AuthResponse login(LoginRequest request);

    UserResponse register(RegisterRequest request);

    UserResponse getMyProfile();
}
