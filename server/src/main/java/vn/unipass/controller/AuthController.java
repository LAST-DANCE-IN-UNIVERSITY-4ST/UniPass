package vn.unipass.controller;

import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.auth.LoginRequest;
import vn.unipass.dto.request.auth.RegisterRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.auth.AuthResponse;
import vn.unipass.dto.response.auth.UserResponse;
import vn.unipass.service.AuthService;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthController {

    AuthService authService;

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(ResponseMessage.LOGIN_SUCCESS, authService.login(request));
    }

    @PostMapping("/register")
    public ApiResponse<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(ResponseMessage.REGISTER_SUCCESS, authService.register(request));
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> getMyProfile() {
        return ApiResponse.success(ResponseMessage.GET_PROFILE_SUCCESS, authService.getMyProfile());
    }
}
