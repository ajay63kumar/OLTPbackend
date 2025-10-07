package com.onlinetest.OnlineTestPlatform.service.Impl;

import com.onlinetest.OnlineTestPlatform.dtos.QuestionDTO;
import com.onlinetest.OnlineTestPlatform.dtos.Response;
import com.onlinetest.OnlineTestPlatform.exceptions.NotFoundException;
import com.onlinetest.OnlineTestPlatform.model.Question;
import com.onlinetest.OnlineTestPlatform.repository.QuestionRepository;
import com.onlinetest.OnlineTestPlatform.service.QuestionService;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


@Service
@RequiredArgsConstructor
public class QuestionServiceImpl implements QuestionService {

    private final QuestionRepository questionRepository;



    private final ModelMapper modelMapper;

    @Override
    public Response saveQuestion(QuestionDTO questionDTO) {
        if (questionDTO.getOptions().stream().anyMatch(opt -> opt == null || opt.trim().isEmpty())) {
            throw new IllegalArgumentException("Options cannot be null or empty");
        }
        if (questionDTO.getCorrectAnswer() == null || questionDTO.getCorrectAnswer().trim().isEmpty()) {
            throw new IllegalArgumentException("Correct answer cannot be null or empty");
        }
        // Build Question entity from DTO

        Question question = Question.builder()
                .question(questionDTO.getQuestion())
                .option1(questionDTO.getOptions().get(0))
                .option2(questionDTO.getOptions().get(1))
                .option3(questionDTO.getOptions().get(2))
                .option4(questionDTO.getOptions().get(3))
                .correctAnswer(questionDTO.getCorrectAnswer())
                .build();
questionRepository.save(question);
        return Response.builder()
                .status(200)
                .message("Question Saved Successfully")
                .build();
    }

    @Override
    public Response importQuestionsFromPdf(MultipartFile file) throws IOException {
        List<QuestionDTO> questions = new ArrayList<>();
        PDDocument document = PDDocument.load(file.getInputStream());
        PDFTextStripper stripper = new PDFTextStripper();
        String pdfText = stripper.getText(document);
        document.close();

        String[] lines = pdfText.split("\r?\n");
        QuestionDTO currentQuestion = null;
        List<String> options = new ArrayList<>();

        for (String line : lines) {
            line = line.trim();

            // Match format like: 1. Who is the father of computer?
            if (line.matches("^\\d+\\..*")) {
                if (currentQuestion != null) {
                    currentQuestion.setOptions(options);
                    questions.add(currentQuestion);

                    // save to DB
                    saveParsedQuestion(currentQuestion);
                }
                currentQuestion = new QuestionDTO();
                currentQuestion.setQuestion(line.substring(line.indexOf(".") + 1).trim());
                options = new ArrayList<>();
            }
            // Match options: a), b), c), d)
            else if (line.matches("^[a-dA-D]\\).*")) {
                options.add(line.substring(2).trim());
            }
            // Match answer line: Answer: a
            else if (line.toLowerCase().startsWith("answer:")) {
                if (currentQuestion != null) {
                    currentQuestion.setCorrectAnswer(line.substring(7).trim());
                }
            }
        }

        // Save last question
        if (currentQuestion != null) {
            currentQuestion.setOptions(options);
            questions.add(currentQuestion);
            saveParsedQuestion(currentQuestion);
        }

        return Response.builder()
                .status(200)
                .message("Questions Imported & Saved Successfully from PDF")
                .questions(questions)
                .build();
    }

    // Helper method to save parsed QuestionDTO into DB
    private void saveParsedQuestion(QuestionDTO questionDTO) {
        if (questionDTO.getOptions().size() == 4 && questionDTO.getCorrectAnswer() != null) {
            Question question = Question.builder()
                    .question(questionDTO.getQuestion())
                    .option1(questionDTO.getOptions().get(0))
                    .option2(questionDTO.getOptions().get(1))
                    .option3(questionDTO.getOptions().get(2))
                    .option4(questionDTO.getOptions().get(3))
                    .correctAnswer(questionDTO.getCorrectAnswer())
                    .build();
            questionRepository.save(question);
        }
    }


//    @Override
//    public List<QuestionDTO> importQuestionsFromPdf(MultipartFile file) throws IOException {
//        List<QuestionDTO> questions = new ArrayList<>();
//        PDDocument document = PDDocument.load(file.getInputStream());
//        PDFTextStripper stripper = new PDFTextStripper();
//        String pdfText = stripper.getText(document);
//        document.close();
//
//        String[] lines = pdfText.split("\r?\n");
//        QuestionDTO currentQuestion = null;
//        List<String> options = new ArrayList<>();
//
//        for (String line : lines) {
//            line = line.trim();
//
//            if (line.matches("^Q\\d+:.*")) {
//                if (currentQuestion != null) {
//                    currentQuestion.setOptions(options);
//                    questions.add(currentQuestion);
//                }
//                currentQuestion = new QuestionDTO();
//                currentQuestion.setQuestion(line.substring(line.indexOf(":") + 1).trim());
//                options = new ArrayList<>();
//            } else if (line.matches("^[A-D]\\).*")) {
//                options.add(line.substring(3).trim());
//            } else if (line.toLowerCase().startsWith("answer:")) {
//                if (currentQuestion != null) {
//                    currentQuestion.setCorrectAnswer(line.substring(7).trim());
//                }
//            }
//        }
//
//        if (currentQuestion != null) {
//            currentQuestion.setOptions(options);
//            questions.add(currentQuestion);
//        }
//
//        return questions;
//    }



    @Override
    public Response updateQuestion(QuestionDTO questionDTO) {
        Question existingQuestion = questionRepository.findById(questionDTO.getId())
                .orElseThrow(() -> new NotFoundException("Question not Found"));

        if (questionDTO.getQuestion() != null && !questionDTO.getQuestion().isBlank()) {
            existingQuestion.setQuestion(questionDTO.getQuestion());
        }

        if (questionDTO.getCorrectAnswer() != null && !questionDTO.getCorrectAnswer().isBlank()) {
            existingQuestion.setCorrectAnswer(questionDTO.getCorrectAnswer());
        }

        if (questionDTO.getOptions() != null && questionDTO.getOptions().size() == 4) {
            existingQuestion.setOption1(questionDTO.getOptions().get(0));
            existingQuestion.setOption2(questionDTO.getOptions().get(1));
            existingQuestion.setOption3(questionDTO.getOptions().get(2));
            existingQuestion.setOption4(questionDTO.getOptions().get(3));
        }

        questionRepository.save(existingQuestion);

        return Response.builder()
                .status(200)
                .message("Question Updated Successfully")
                .build();
    }
//    @Override
//    public Response getAllQuestions() {
//        List<Question> questionList = questionRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
//
//        List<QuestionDTO> questionDTOList = questionList.stream()
//                .map(this::convertToDTO)
//                .toList();
//
//        return Response.builder()
//                .status(200)
//                .message("Successfully retrieved")
//                .questions(questionDTOList)
//                .build();
//    }
//@Override
//public Response getAllQuestions() {
//    List<Question> questionList = questionRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
//
//    List<QuestionDTO> questionDTOList = questionList.stream()
//            .map(this::convertToDTO)
//            .toList();
//
//    return Response.builder()
//            .status(200)
//            .message("Successfully retrieved")
//            .questions(questionDTOList)
//            .build();
//}
@Override
public Response getAllQuestions() {
    List<Question> questionList = questionRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));

    List<QuestionDTO> questionDTOList = new ArrayList<>();

    for (Question q : questionList) {
        System.out.println("DB Values: " + q.getOption1() + ", " + q.getOption2() + ", " + q.getOption3() + ", " + q.getOption4());

        QuestionDTO dto = QuestionDTO.builder()
                .id(q.getId())
                .question(q.getQuestion())
                .options(Arrays.asList(q.getOption1(), q.getOption2(), q.getOption3(), q.getOption4()))
                .correctAnswer(q.getCorrectAnswer())
                .build();

        System.out.println("DTO Options: " + dto.getOptions());
        questionDTOList.add(dto);
    }

    return Response.builder()
            .status(200)
            .message("Successfully retrieved")
            .questions(questionDTOList)
            .build();
}


    private QuestionDTO convertToDTO(Question q) {
        return QuestionDTO.builder()
                .id(q.getId())
                .question(q.getQuestion())
                .options(Arrays.asList(
                        q.getOption1(),
                        q.getOption2(),
                        q.getOption3(),
                        q.getOption4()
                ))
                .correctAnswer(q.getCorrectAnswer())
                .build();
    }


//    @Override
//    public Response getAllQuestions() {
//        List<Question> questionList = questionRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
//
//        // Convert entity list to DTO list
//        List<QuestionDTO> questionDTOList = questionList.stream().map(q -> {
//            QuestionDTO dto = new QuestionDTO();
//            dto.setId(q.getId());
//            dto.setQuestion(q.getQuestion());
//            dto.setOptions(List.of(q.getOption1(), q.getOption2(), q.getOption3(), q.getOption4()));
//            dto.setCorrectAnswer(q.getCorrectAnswer());
//            return dto;
//        }).toList();
//
//        return Response.builder()
//                .status(200)
//                .message("Successfully retrieved")
//                .questions(questionDTOList)
//                .build();
//    }

    @Override
    public Response getQuestionById(Long id) {
        Question q = questionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Question not Found"));

        QuestionDTO dto = new QuestionDTO();
        dto.setId(q.getId());
        dto.setQuestion(q.getQuestion());
        dto.setOptions(List.of(q.getOption1(), q.getOption2(), q.getOption3(), q.getOption4()));
        dto.setCorrectAnswer(q.getCorrectAnswer());

        return Response.builder()
                .status(200)
                .message("Successfully retrieved")
                .question(dto)
                .build();
    }

    @Override
    public Response deleteQuestion(Long id) {
        questionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Question not Found"));
        questionRepository.deleteById(id);
        return Response.builder()
                .status(200)
                .message("Question deleted Successfully")
                .build();
    }
}



