package com.onlinetest.OnlineTestPlatform.service;

import com.onlinetest.OnlineTestPlatform.dtos.Response;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;


public interface TestAttemptService {
    public Response submitTest(Long userId, Long testId, Integer score);
    public Response getUserAttemptedTests(Long userId);
    Response getUserPerformance(String username);


    Response searchLeaderboard(String testTitle);


}
