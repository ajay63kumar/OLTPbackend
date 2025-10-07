package com.onlinetest.OnlineTestPlatform.service;

import com.onlinetest.OnlineTestPlatform.dtos.Response;
import com.onlinetest.OnlineTestPlatform.dtos.TestDTO;
import org.springframework.web.multipart.MultipartFile;

public interface TestService {
//    Response importQuestionsFromPdf(Long testId, MultipartFile file);
    Response saveTest(TestDTO testDTO);

    Response updateTest(TestDTO testDTO);

    Response getAllTests();

    Response getTestById(Long id);

    Response deleteTest(Long id);

    Response searchTest(String input);

}
