package com.onlinetest.OnlineTestPlatform.service;

import com.onlinetest.OnlineTestPlatform.dtos.QuestionDTO;
import com.onlinetest.OnlineTestPlatform.dtos.Response;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface QuestionService {
    Response saveQuestion(QuestionDTO questionDTO);

    Response importQuestionsFromPdf( MultipartFile file) throws IOException;



    Response updateQuestion(QuestionDTO questionDTO);

    Response getAllQuestions();

    Response getQuestionById(Long id);

    Response deleteQuestion(Long id);


}
