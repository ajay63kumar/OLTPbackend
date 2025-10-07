package com.onlinetest.OnlineTestPlatform.service;

import com.onlinetest.OnlineTestPlatform.dtos.Response;
import com.onlinetest.OnlineTestPlatform.dtos.SubjectDTO;

public interface SubjectService {
    Response saveSubject(SubjectDTO subjectDTO);

    Response updateSubject(SubjectDTO subjectDTO);

    Response getAllSubjects();

    Response getSubjectById(Long id);

    Response deleteSubject(Long id);
}
