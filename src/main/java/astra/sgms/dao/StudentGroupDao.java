package astra.sgms.dao;

import astra.sgms.dto.StudentGroupDTO;

import java.util.List;
import java.util.Optional;

public interface StudentGroupDao {
    Long createStudentGroup(StudentGroupDTO studentGroup);
    boolean hasStudentGroupWithId(Long studentGroupId);
    boolean hasStudentGroupWithName(String studentGroupName);
    List<StudentGroupDTO> getAllStudentGroups();
    Optional<StudentGroupDTO> getStudentGroupById(Long studentGroupId);
    Optional<StudentGroupDTO> getStudentGroupByName(String studentGroupName);
    void updateStudentGroup(StudentGroupDTO studentGroup);
    void deleteStudentGroupById(Long studentGroupId);
    boolean isUserWithIdInStudentGroupWithId(Long userId, Long studentGroupId);
    List<StudentGroupDTO> getByUserIdOfHisGroup(Long userId);
}