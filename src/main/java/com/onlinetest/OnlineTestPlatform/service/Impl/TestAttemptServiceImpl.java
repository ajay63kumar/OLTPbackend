package com.onlinetest.OnlineTestPlatform.service.Impl;

import com.onlinetest.OnlineTestPlatform.dtos.*;
import com.onlinetest.OnlineTestPlatform.exceptions.NotFoundException;
import com.onlinetest.OnlineTestPlatform.model.Test;
import com.onlinetest.OnlineTestPlatform.model.User;
import com.onlinetest.OnlineTestPlatform.model.UserTest;
import com.onlinetest.OnlineTestPlatform.repository.TestRepository;
import com.onlinetest.OnlineTestPlatform.repository.UserRepository;
import com.onlinetest.OnlineTestPlatform.repository.UserTestRepository;
import com.onlinetest.OnlineTestPlatform.service.TestAttemptService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
@Service
public class TestAttemptServiceImpl implements TestAttemptService {


    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserTestRepository userTestRepository;
    @Autowired
    private TestRepository testRepository;

    @Override
    @Transactional
    public Response submitTest(Long userId, Long testId, Integer score) {

        if (userTestRepository.existsByUserIdAndTestId(userId, testId)) {
            return Response.builder()
                    .status(400)
                    .message("User has already attempted this test")
                    .build();
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with ID: " + userId));

        Test test = testRepository.findById(testId)
                .orElseThrow(() -> new NotFoundException("Test not found with ID: " + testId));

        UserTest userTest = UserTest.builder()
                .user(user)
                .test(test)
                .score(score)
                .attemptedAt(LocalDateTime.now())
                .build();

        userTestRepository.save(userTest);

        return Response.builder()
                .status(200)
                .message("Test submitted successfully with score: " + score)
                .build();
    }



    @Override
    public Response getUserAttemptedTests(Long userId) {
        // Fetch all attempts for the user
        List<UserTest> attempts = userTestRepository.findByUserId(userId);

        // Map each attempt to TestDTO including score and attemptedAt
        List<TestDTO> attemptedTests = attempts.stream()
                .map(ut -> {
                    Test test = ut.getTest();
                    return TestDTO.builder()
                            .id(test.getId())
                            .name(test.getTitle())
                            .totalQuestions(test.getTotalQuestions())
                            .durationMin(test.getDurationMin())
                            .score(ut.getScore())                // ✅ include score
                            .attemptedAt(ut.getAttemptedAt())   // ✅ include attempted timestamp
                            .status(test.getStatus() != null ? String.valueOf(test.getStatus()) : null)
                            .build();
                })
                .toList();

        // Wrap in Response
        return Response.builder()
                .status(200)
                .message("User attempted tests retrieved successfully")
                .tests(attemptedTests)
                .build();
    }

    @Override
    public Response getUserPerformance(String username) {
        User user = userRepository.findByNameOrEmail(username, username)
                .orElseThrow(() -> new NotFoundException("User not found with username/email: " + username));

        List<UserTest> attempts = userTestRepository.findByUserId(user.getId());
        UserDTO userDto = UserDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .build();
        if (attempts.isEmpty()) {
            return Response.builder()
                    .status(404)
                    .message("No performance data available for user: " + username)
                    .build();
        }

        // Calculate total & average
        int totalTests = attempts.size();
        double avgScore = attempts.stream()
                .mapToInt(UserTest::getScore)
                .average()
                .orElse(0);

        // Convert to DTOs
        List<TestDTO> testResults = attempts.stream()
                .map(ut -> TestDTO.builder()
                        .id(ut.getTest().getId())
                        .name(ut.getTest().getTitle())
                        .totalQuestions(ut.getTest().getTotalQuestions())
                        .durationMin(ut.getTest().getDurationMin())
                        .score(ut.getScore())
                        .attemptedAt(ut.getAttemptedAt())
                        .status(ut.getTest().getStatus() != null ? String.valueOf(ut.getTest().getStatus()) : null)
                        .build())
                .toList();

        return Response.builder()
                .status(200)
                .message("User performance retrieved successfully")
                .user(userDto)
                .totalTests(totalTests)
                .avgScore(avgScore)
                .tests(testResults)
                .build();
    }



    @Override
    public Response searchLeaderboard(String testTitle) {
        List<UserTestDTO> leaderboard = userTestRepository
                .findByTest_TitleContainingIgnoreCaseOrderByScoreDesc(testTitle)
                .stream()
                .map(ut -> UserTestDTO.builder()
                        .userId(ut.getUser().getId())
                        .userName(ut.getUser().getName())
                        .userEmail(ut.getUser().getEmail())
                        .testId(ut.getTest().getId())
                        .testTitle(ut.getTest().getTitle())
                        .score(ut.getScore())
                        .attemptedAt(ut.getAttemptedAt())
                        .build())
                .toList();

        return Response.builder()
                .status(200)
                .message("Leaderboard retrieved successfully")
                .userTests(leaderboard)
                .build();
    }


    private UserTestDTO convertToDTO(UserTest ut) {
        return UserTestDTO.builder()
                .userId(ut.getUser().getId())
                .userName(ut.getUser().getName())
                .userEmail(ut.getUser().getEmail())
                .testId(ut.getTest().getId())
                .testTitle(ut.getTest().getTitle())
                .score(ut.getScore())
                .attemptedAt(ut.getAttemptedAt())
                .build();
    }

}
