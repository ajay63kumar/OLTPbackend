package com.onlinetest.OnlineTestPlatform.service.Impl;

import com.onlinetest.OnlineTestPlatform.dtos.LoginRequest;
import com.onlinetest.OnlineTestPlatform.dtos.RegisterRequest;
import com.onlinetest.OnlineTestPlatform.dtos.Response;
import com.onlinetest.OnlineTestPlatform.dtos.UserDTO;
import com.onlinetest.OnlineTestPlatform.enums.UserRole;
import com.onlinetest.OnlineTestPlatform.exceptions.InvaildCredentialsException;
import com.onlinetest.OnlineTestPlatform.exceptions.NotFoundException;
import com.onlinetest.OnlineTestPlatform.model.User;
import com.onlinetest.OnlineTestPlatform.repository.UserRepository;
import com.onlinetest.OnlineTestPlatform.security.AuthUser;
import com.onlinetest.OnlineTestPlatform.security.JwtUtils;
import com.onlinetest.OnlineTestPlatform.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

@Autowired private UserRepository userRepository;
@Autowired private  PasswordEncoder passwordEncoder;
@Autowired private  ModelMapper modelMapper;
@Autowired private final JwtUtils jwtUtils;
    @Override
    public Response registerUser(RegisterRequest registerRequest) {
        // Check if email already exists
        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            return Response.builder()
                    .status(400)
                    .message("Email is already registered")
                    .build();
        }

        // Set role safely
        UserRole role = UserRole.STUDENT; // default role
        if (registerRequest.getRole() != null && registerRequest.getRole() != UserRole.ADMIN) {
            role = registerRequest.getRole();
        }

        User userToSave = User.builder()
                .name(registerRequest.getName())
                .email(registerRequest.getEmail())
                .password(passwordEncoder.encode(registerRequest.getPassword()))
                .role(role)
                .build();

        userRepository.save(userToSave);

        return Response.builder()
                .status(200)
                .message("User was successfully registered")

                .build();
    }

    @Override
    public Response loginUser(LoginRequest loginRequest) {
        User user = userRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() -> new NotFoundException("Email not found"));

        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            throw new InvaildCredentialsException("Password Does Not Match");
        }

        // ✅ Wrap user into AuthUser
        AuthUser authUser = AuthUser.builder().user(user).build();

        // ✅ Generate token using AuthUser
        String token = jwtUtils.generateToken(authUser);

        return Response.builder()
                .status(200)
                .message("User Logged in Successfully")
                .role(user.getRole())
                .token(token)
                .expirationTime("24 hours")
                .build();
    }

    @Override
    public Response getAllUsers() {
        List<User> users = userRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
//        users.forEach(user -> user.setTransactions(null));
        List<UserDTO> userDTOS = modelMapper.map(users, new TypeToken<List<UserDTO>>() {
        }.getType());
        return Response.builder()
                .status(200)
                .message("success")
                .users(userDTOS)
                .build();
    }

    @Override
    public User getCurrentLoggedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();
        User user = userRepository.findByEmail(email).orElseThrow(() -> new NotFoundException("User Not Found"));
//        user.setTransactions(null);
        return user;
    }

    @Override
    public Response getUserById(Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not Fount"));
        UserDTO userDTO = modelMapper.map(user, UserDTO.class);
//        userDTO.setTransactions(null);
        return Response.builder()
                .status(200)
                .message("success")
                .user(userDTO)
                .build();
    }

    @Override
    public Response updateUser(Long id, UserDTO userDTO) {
        User existingUser = userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not Fount"));
        if (userDTO.getEmail() != null) {
            existingUser.setEmail(userDTO.getEmail());
        }
//        if (userDTO.getPhoneNumber() != null) {
//            existingUser.setPhoneNumber(userDTO.getPhoneNumber());
//        }
        if (userDTO.getName() != null) {
            existingUser.setName(userDTO.getName());
        }
        if (userDTO.getRole() != null) {
            existingUser.setRole(userDTO.getRole());
        }
        if (userDTO.getPassword() != null && !userDTO.getPassword().isEmpty()) {
            existingUser.setPassword(passwordEncoder.encode(userDTO.getPassword()));
        }
        userRepository.save(existingUser);
        return Response.builder()
                .status(200)
                .message("User successfully update")
                .build();
    }

    @Override
    public Response deleteUser(Long id) {
        userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not Fount"));
        userRepository.deleteById(id);
        return Response.builder()
                .status(200)
                .message("User successfully delete")
                .build();

    }

    @Override
    public Response getUserTakenTest(Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not Fount"));
        UserDTO userDTO = modelMapper.map(user, UserDTO.class);

        return Response.builder()
                .status(200)
                .message("success")
                .user(userDTO)
                .build();
    }

    @Override
    public Response updateUserRole(Long userId, UserRole newRole) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        user.setRole(newRole);
        userRepository.save(user);

        return Response.builder()
                .status(200)
                .message("User role updated to " + newRole)
                .build();
    }

}
