package com.onlinetest.OnlineTestPlatform.service.Impl;

import com.onlinetest.OnlineTestPlatform.dtos.QuestionDTO;
import com.onlinetest.OnlineTestPlatform.dtos.Response;
import com.onlinetest.OnlineTestPlatform.dtos.SubjectDTO;
import com.onlinetest.OnlineTestPlatform.dtos.TestDTO;
import com.onlinetest.OnlineTestPlatform.exceptions.NameValueRequiredException;
import com.onlinetest.OnlineTestPlatform.exceptions.NotFoundException;
import com.onlinetest.OnlineTestPlatform.model.Question;
import com.onlinetest.OnlineTestPlatform.model.Subject;
import com.onlinetest.OnlineTestPlatform.model.Test;
import com.onlinetest.OnlineTestPlatform.repository.SubjectRepository;
import com.onlinetest.OnlineTestPlatform.repository.TestRepository;
import com.onlinetest.OnlineTestPlatform.service.TestService;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static com.onlinetest.OnlineTestPlatform.enums.Status.ACTIVE;
import static java.util.Arrays.stream;

@Service
@RequiredArgsConstructor
public class TestServiceImpl implements TestService {

    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private TestRepository testRepository;
    @Autowired
    private SubjectRepository subjectRepository;






    @Override
    public Response saveTest(TestDTO testDTO) {
        Long subjectId = testDTO.getSubject().getId();
        System.out.println("************     "+subjectId  +"*******************");
        if (subjectId == null) throw new NameValueRequiredException("Subject Id is Required");

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new NotFoundException("Subject Not Found"));

        Test test = new Test();
        test.setTitle(testDTO.getName());
        test.setSubject(subject);
//        test.setQuestions(modelMapper.map(testDTO.getQuestions(), new TypeToken<List<Question>>(){}.getType()));
        test.setQuestions(
                testDTO.getQuestions().stream()
                        .map(q -> Question.builder()
                                .question(q.getQuestion())
                                .option1(q.getOptions().get(0))
                                .option2(q.getOptions().get(1))
                                .option3(q.getOptions().get(2))
                                .option4(q.getOptions().get(3))
                                .correctAnswer(q.getCorrectAnswer())
                                .test(test) // ✅ ensures relationship
                                .build()
                        )
                        .collect(Collectors.toList())
        );

        // Default backend-controlled values
        test.setDurationMin(testDTO.getDurationMin() != null ? testDTO.getDurationMin() : 15);
        test.setTotalQuestions(test.getQuestions().size());
        test.setStatus(ACTIVE); // default for new tests
        test.setCreatedAt(LocalDateTime.now());

        testRepository.save(test);

        return Response.builder()
                .status(200)
                .message("test Saved Successfully")
                .build();
    }

    @Override
    public Response updateTest(TestDTO testDTO) {
        if (testDTO.getId() == null)
            throw new NameValueRequiredException("Test ID is required for update");

        Test existingTest = testRepository.findById(testDTO.getId())
                .orElseThrow(() -> new NotFoundException("Test not found"));

        // Update basic info
        existingTest.setTitle(testDTO.getName() != null ? testDTO.getName() : existingTest.getTitle());
        existingTest.setDurationMin(testDTO.getDurationMin() != null ? testDTO.getDurationMin() : existingTest.getDurationMin());

        // Update Subject if provided
        if (testDTO.getSubject() != null && testDTO.getSubject().getId() != null) {
            Subject subject = subjectRepository.findById(testDTO.getSubject().getId())
                    .orElseThrow(() -> new NotFoundException("Subject not found"));
            existingTest.setSubject(subject);
        }

        // Update questions
        if (testDTO.getQuestions() != null && !testDTO.getQuestions().isEmpty()) {
            // Remove old questions and add new ones
            existingTest.getQuestions().clear();
            existingTest.setQuestions(testDTO.getQuestions().stream()
                    .map(q -> Question.builder()
                            .question(q.getQuestion())
                            .option1(q.getOptions().get(0))
                            .option2(q.getOptions().get(1))
                            .option3(q.getOptions().get(2))
                            .option4(q.getOptions().get(3))
                            .correctAnswer(q.getCorrectAnswer())
                            .test(existingTest)
                            .build())
                    .collect(Collectors.toList()));
        }

        existingTest.setTotalQuestions(existingTest.getQuestions().size());
        testRepository.save(existingTest);

        return Response.builder()
                .status(200)
                .message("Test updated successfully")
                .build();
    }

    @Override
    public Response searchTest(String input) {
        if (input == null || input.isBlank()) {
            return getAllTests(); // return all tests if search is empty
        }

        List<Test> matchingTests = testRepository.findByTitleContainingIgnoreCase(input);

        List<TestDTO> testDTOList = matchingTests.stream()
                .map(this::mapTestToDTO)
                .collect(Collectors.toList());

        return Response.builder()
                .status(200)
                .message("Search results")
                .tests(testDTOList)
                .build();
    }


    @Override
    public Response getAllTests() {
        List<Test> testList = testRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));

        List<TestDTO> testDTOList = testList.stream().map(test -> {
            TestDTO dto = new TestDTO();
            dto.setId(test.getId());
            dto.setName(test.getTitle());
            dto.setDurationMin(test.getDurationMin());
            dto.setTotalQuestions(test.getTotalQuestions());
            dto.setStatus("ACTIVE");

            // ✅ Map Subject
            if (test.getSubject() != null) {
                SubjectDTO subjectDTO = new SubjectDTO();
                subjectDTO.setId(test.getSubject().getId());
                subjectDTO.setSubject(test.getSubject().getSubject());
                dto.setSubject(subjectDTO);
            }

            // ✅ Map Questions manually (important for options!)
            List<QuestionDTO> questionDTOList = test.getQuestions().stream().map(q -> {
                QuestionDTO qdto = new QuestionDTO();
                qdto.setId(q.getId());
                qdto.setQuestion(q.getQuestion());
                qdto.setOptions(List.of(
                        q.getOption1(),
                        q.getOption2(),
                        q.getOption3(),
                        q.getOption4()
                ));
                qdto.setCorrectAnswer(q.getCorrectAnswer());
                return qdto;
            }).toList();
            dto.setQuestions(questionDTOList);

            return dto;
        }).toList();

        return Response.builder()
                .status(200)
                .message("Successfully retrieved")
                .tests(testDTOList)
                .build();
    }
    @Override
    public Response getTestById(Long id) {
        Test existingTest = testRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Test not Found "));

        // Convert Test -> TestDTO
        TestDTO dto = new TestDTO();
        dto.setId(existingTest.getId());
        dto.setName(existingTest.getTitle());
        dto.setDurationMin(existingTest.getDurationMin());
        dto.setTotalQuestions(existingTest.getTotalQuestions());
        dto.setStatus(String.valueOf(existingTest.getStatus()));

        // Map subject
        if (existingTest.getSubject() != null) {
            dto.setSubject(new SubjectDTO(
                    existingTest.getSubject().getId(),
                    existingTest.getSubject().getSubject()
            ));
        }

        // Map questions manually (important!)
        if (existingTest.getQuestions() != null) {
            dto.setQuestions(existingTest.getQuestions().stream()
                    .map(q -> {
                        QuestionDTO qDto = new QuestionDTO();
                        qDto.setId(q.getId());
                        qDto.setQuestion(q.getQuestion());
                        qDto.setOptions(List.of(q.getOption1(), q.getOption2(), q.getOption3(), q.getOption4()));
                        qDto.setCorrectAnswer(q.getCorrectAnswer());
                        return qDto;
                    })
                    .toList());
        }

        return Response.builder()
                .status(200)
                .message(" Successfully")
                .test(dto)
                .build();
    }


    @Override
    public Response deleteTest(Long id) {
        testRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Test not Found "));
        testRepository.deleteById(id);
        return Response.builder()
                .status(200)
                .message("test delete Successfully")
                .build();
    }




    private TestDTO mapTestToDTO(Test test) {
        TestDTO dto = new TestDTO();
        dto.setId(test.getId());
        dto.setName(test.getTitle());
        dto.setDurationMin(test.getDurationMin());
        dto.setTotalQuestions(test.getTotalQuestions());
        dto.setStatus(String.valueOf(test.getStatus()));

        if (test.getSubject() != null) {
            dto.setSubject(new SubjectDTO(test.getSubject().getId(), test.getSubject().getSubject()));
        }

        if (test.getQuestions() != null && !test.getQuestions().isEmpty()) {
            List<QuestionDTO> questionDTOList = test.getQuestions().stream()
                    .map(q -> new QuestionDTO(
                            q.getId(),
                            q.getQuestion(),
                            List.of(q.getOption1(), q.getOption2(), q.getOption3(), q.getOption4()),
                            q.getCorrectAnswer()
                    ))
                    .toList();
            dto.setQuestions(questionDTOList);
        }

        return dto;
    }
}
