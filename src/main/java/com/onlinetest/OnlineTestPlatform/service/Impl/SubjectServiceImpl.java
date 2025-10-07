package com.onlinetest.OnlineTestPlatform.service.Impl;

import com.onlinetest.OnlineTestPlatform.dtos.Response;
import com.onlinetest.OnlineTestPlatform.dtos.SubjectDTO;
import com.onlinetest.OnlineTestPlatform.exceptions.NotFoundException;
import com.onlinetest.OnlineTestPlatform.model.Subject;
import com.onlinetest.OnlineTestPlatform.repository.SubjectRepository;
import com.onlinetest.OnlineTestPlatform.service.SubjectService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.modelmapper.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubjectServiceImpl implements SubjectService {

    @Autowired
    private SubjectRepository subjectRepository;
@Autowired
private ModelMapper modelMapper;

    @Override
    public Response saveSubject(SubjectDTO subjectDTO) {

        if (subjectDTO.getSubject() == null) {
            return Response.builder()
                    .status(400)
                    .message("Error: Subject Name are required")
                    .build();
        }

        Subject subjectToSave = Subject.builder()
                .subject(subjectDTO.getSubject())
                .build();

        subjectRepository.save(subjectToSave);

        return Response.builder()
                .status(200)
                .message("subject Saved Successfully")
                .build();

    }

    @Override
    public Response updateSubject(SubjectDTO subjectDTO) {

        Subject existingSubject = subjectRepository.findById(subjectDTO.getId())
                .orElseThrow(() -> new NotFoundException("Subject not Found "));

        if (subjectDTO.getSubject() != null && !subjectDTO.getSubject().isBlank()) {
            existingSubject.setSubject(subjectDTO.getSubject());
        }
        subjectRepository.save(existingSubject);

        return Response.builder()
                .status(200)
                .message("Product Updated Successfully")
                .build();
    }

    @Override
    public Response getAllSubjects() {
        List<Subject> subjectList = subjectRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
        List<SubjectDTO> subjectDTOList = modelMapper.map(subjectList, new TypeToken<List<SubjectDTO>>() {
        }.getType());


        return Response.builder()
                .status(200)
                .message(" Successfully")
                .subjects(subjectDTOList)
                .build();
    }

    @Override
    public Response getSubjectById(Long id) {
        Subject existingSubject = subjectRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Subject not Found "));
        return Response.builder()
                .status(200)
                .message(" Successfully")
                .subject(modelMapper.map(existingSubject, SubjectDTO.class))
                .build();

    }

    @Override
    public Response deleteSubject(Long id) {
        subjectRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Subject not Found "));
        subjectRepository.deleteById(id);
        return Response.builder()
                .status(200)
                .message("Subject delete Successfully")
                .build();
    }
}
