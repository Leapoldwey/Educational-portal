package org.example.studentservice.service;

import org.example.studentservice.dto.preference.StudentPreferenceDto;
import org.example.studentservice.dto.preference.UpdatedStudentPreference;
import org.example.studentservice.dto.preference.UpdatingStudentPreference;
import org.example.studentservice.dto.profile.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface StudentProfileService {
    CreatedStudentProfile create(UUID userId,
                                 CreatingStudentProfile creatingStudentProfile,
                                 MultipartFile photo);

    UpdatedStudentProfile updateStudent(UUID id,
                                        boolean isAdmin,
                                        UUID userId,
                                        UpdatingStudentProfile updatingStudentProfile,
                                        MultipartFile photo);

    UpdatedStudentPreference updatePreference(UUID studentId,
                                              boolean isAdmin,
                                              UUID userId,
                                              UpdatingStudentPreference updatingStudentPreference);




    String getAvatarUrl(UUID studentId);

    StudentProfileDto findById(UUID studentId);

    StudentSlimDto findSlimById(UUID studentId);

    StudentProfileDto findByUserId(UUID userId);

    StudentPreferenceDto findPreferenceForStudent(UUID studentId, UUID userId);

    Page<StudentProfileForSearching> findStudentByName(String name, Pageable pageable);

    Page<StudentProfileDto> findAll(Pageable pageable);

    StudentProfileDto activateStudentProfile(UUID studentId);

    void softDeleteById(UUID userId, boolean isAdmin, UUID studentId);

    void hardDeleteById(UUID userId, boolean isAdmin, UUID studentId);
}
