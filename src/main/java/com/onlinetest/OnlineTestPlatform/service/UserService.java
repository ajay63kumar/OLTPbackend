package com.onlinetest.OnlineTestPlatform.service;

import com.onlinetest.OnlineTestPlatform.dtos.LoginRequest;
import com.onlinetest.OnlineTestPlatform.dtos.RegisterRequest;
import com.onlinetest.OnlineTestPlatform.dtos.Response;
import com.onlinetest.OnlineTestPlatform.dtos.UserDTO;
import com.onlinetest.OnlineTestPlatform.enums.UserRole;
import com.onlinetest.OnlineTestPlatform.model.User;

public interface UserService {

    Response registerUser(RegisterRequest registerRequest);

    Response loginUser(LoginRequest loginRequest);

    Response getAllUsers();

    User getCurrentLoggedUser();

    Response getUserById(Long id);

    Response updateUser(Long id, UserDTO userDTO);

    Response deleteUser(Long id);

    Response getUserTakenTest(Long id);

    Response updateUserRole(Long id, UserRole newRole);
}