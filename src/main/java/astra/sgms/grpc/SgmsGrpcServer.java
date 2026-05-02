package astra.sgms.grpc;

import astra.sgms.dao.StudentGroupDao;
import astra.sgms.dto.StudentGroupDTO;
import astra.sgms.pb.service.*;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.ReentrantLock;

public class SgmsGrpcServer
        extends StudenGroupManagementSystemServiceGrpc.StudenGroupManagementSystemServiceImplBase {

    private final StudentGroupDao studentGroupDao;
    private final ConcurrentHashMap<String, ReentrantLock> locks;

    public SgmsGrpcServer(StudentGroupDao studentGroupDao) {
        this.studentGroupDao = studentGroupDao;
        this.locks = new ConcurrentHashMap<>();
    }

    private ReentrantLock getLock(String key) {
        return locks.computeIfAbsent(key, k -> new ReentrantLock());
    }

    @Override
    public void createStudentGroup(StudentGroup request,
                                   StreamObserver<CreateStudentGroupResponse> responseObserver) {
        ReentrantLock lock = getLock("create");
        lock.lock();

        try {
            if (!request.hasName()) {
                responseObserver.onError(Status.INVALID_ARGUMENT
                        .withDescription("Group name is required")
                        .asRuntimeException());
                return;
            }

            // Преобразование protobuf в DTO
            StudentGroupDTO dto = new StudentGroupDTO(
                    request.hasId() ? request.getId() : null,
                    request.getName(),
                    request.getParticipantIdsList()
            );

            Long groupId = studentGroupDao.createStudentGroup(dto);

            CreateStudentGroupResponse.Builder responseBuilder = CreateStudentGroupResponse.newBuilder();
            responseBuilder.setStudentGroupId(groupId);

            responseObserver.onNext(responseBuilder.build());
            responseObserver.onCompleted();

        } catch (IllegalArgumentException e) {
            responseObserver.onError(Status.ALREADY_EXISTS
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void hasStudentGroupWithId(HasStudentGroupWithIdRequest request,
                                      StreamObserver<HasStudentGroupWithIdResponse> responseObserver) {
        try {
            if (!request.hasStudentGroupId()) {
                responseObserver.onError(Status.INVALID_ARGUMENT
                        .withDescription("Student group ID is required")
                        .asRuntimeException());
                return;
            }

            boolean hasGroup = studentGroupDao.hasStudentGroupWithId(request.getStudentGroupId());

            HasStudentGroupWithIdResponse.Builder responseBuilder = HasStudentGroupWithIdResponse.newBuilder();
            responseBuilder.setResult(hasGroup);

            responseObserver.onNext(responseBuilder.build());
            responseObserver.onCompleted();

        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void hasStudentGroupWithName(HasStudentGroupWithNameRequest request,
                                        StreamObserver<HasStudentGroupWithNameResponse> responseObserver) {
        try {
            if (!request.hasStudentGroupName()) {
                responseObserver.onError(Status.INVALID_ARGUMENT
                        .withDescription("Student group name is required")
                        .asRuntimeException());
                return;
            }

            boolean hasGroup = studentGroupDao.hasStudentGroupWithName(request.getStudentGroupName());

            HasStudentGroupWithNameResponse.Builder responseBuilder = HasStudentGroupWithNameResponse.newBuilder();
            responseBuilder.setResult(hasGroup);

            responseObserver.onNext(responseBuilder.build());
            responseObserver.onCompleted();

        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void getAllStudentGroups(GetAllStudentGroupsRequest request,
                                    StreamObserver<StudentGroup> responseObserver) {
        try {
            List<StudentGroupDTO> groups = studentGroupDao.getAllStudentGroups();

            for (StudentGroupDTO group : groups) {
                StudentGroup response = mapToProtoStudentGroup(group);
                responseObserver.onNext(response);
            }

            responseObserver.onCompleted();

        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void getStudentGroupById(GetStudentGroupByIdRequest request,
                                    StreamObserver<StudentGroup> responseObserver) {
        try {
            if (!request.hasStudentGroupId()) {
                responseObserver.onError(Status.INVALID_ARGUMENT
                        .withDescription("Student group ID is required")
                        .asRuntimeException());
                return;
            }

            StudentGroupDTO group = studentGroupDao.getStudentGroupById(request.getStudentGroupId())
                    .orElseThrow(() -> Status.NOT_FOUND
                            .withDescription("Group not found with ID: " + request.getStudentGroupId())
                            .asRuntimeException());

            StudentGroup response = mapToProtoStudentGroup(group);
            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (Exception e) {
            if (e instanceof RuntimeException && e.getCause() instanceof io.grpc.StatusRuntimeException) {
                responseObserver.onError(e.getCause());
            } else {
                responseObserver.onError(Status.INTERNAL
                        .withDescription(e.getMessage())
                        .asRuntimeException());
            }
        }
    }

    @Override
    public void getStudentGroupByName(GetStudentGroupByNameRequest request,
                                      StreamObserver<StudentGroup> responseObserver) {
        try {
            if (!request.hasStudentGroupName()) {
                responseObserver.onError(Status.INVALID_ARGUMENT
                        .withDescription("Student group name is required")
                        .asRuntimeException());
                return;
            }

            StudentGroupDTO group = studentGroupDao.getStudentGroupByName(request.getStudentGroupName())
                    .orElseThrow(() -> Status.NOT_FOUND
                            .withDescription("Group not found with name: " + request.getStudentGroupName())
                            .asRuntimeException());

            StudentGroup response = mapToProtoStudentGroup(group);
            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (Exception e) {
            if (e instanceof RuntimeException && e.getCause() instanceof io.grpc.StatusRuntimeException) {
                responseObserver.onError(e.getCause());
            } else {
                responseObserver.onError(Status.INTERNAL
                        .withDescription(e.getMessage())
                        .asRuntimeException());
            }
        }
    }

    @Override
    public void updateStudentGroup(StudentGroup request,
                                   StreamObserver<UpdateStudentGroupResponse> responseObserver) {
        if (!request.hasId()) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Group ID is required for update")
                    .asRuntimeException());
            return;
        }

        if (!request.hasName()) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Group name is required")
                    .asRuntimeException());
            return;
        }

        ReentrantLock lock = getLock("update_" + request.getId());
        lock.lock();

        try {
            // Преобразование protobuf в DTO
            StudentGroupDTO dto = new StudentGroupDTO(
                    request.getId(),
                    request.getName(),
                    request.getParticipantIdsList()
            );

            studentGroupDao.updateStudentGroup(dto);

            UpdateStudentGroupResponse response = UpdateStudentGroupResponse.newBuilder().build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (IllegalArgumentException e) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void deleteStudentGroupById(DeleteStudentGroupByIdRequest request,
                                       StreamObserver<DeleteStudentGroupByIdResponse> responseObserver) {
        if (!request.hasStudentGroupId()) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Student group ID is required")
                    .asRuntimeException());
            return;
        }

        ReentrantLock lock = getLock("delete_" + request.getStudentGroupId());
        lock.lock();

        try {
            studentGroupDao.deleteStudentGroupById(request.getStudentGroupId());

            DeleteStudentGroupByIdResponse response = DeleteStudentGroupByIdResponse.newBuilder().build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void isUserWithIdInStudentGroupWithId(IsUserWithIdInStudentGroupWithIdRequest request,
                                                 StreamObserver<IsUserWithIdInStudentGroupWithIdResponse> responseObserver) {
        try {
            if (!request.hasUserId()) {
                responseObserver.onError(Status.INVALID_ARGUMENT
                        .withDescription("User ID is required")
                        .asRuntimeException());
                return;
            }

            if (!request.hasStudentGroupId()) {
                responseObserver.onError(Status.INVALID_ARGUMENT
                        .withDescription("Student group ID is required")
                        .asRuntimeException());
                return;
            }

            boolean isInGroup = studentGroupDao.isUserWithIdInStudentGroupWithId(
                    request.getUserId(),
                    request.getStudentGroupId()
            );

            IsUserWithIdInStudentGroupWithIdResponse.Builder responseBuilder =
                    IsUserWithIdInStudentGroupWithIdResponse.newBuilder();
            responseBuilder.setResult(isInGroup);

            responseObserver.onNext(responseBuilder.build());
            responseObserver.onCompleted();

        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        }
    }

    @Override
    public void getByUserIdOfHisGroup(GetByUserIdOfHisGroupRequest request,
                                      StreamObserver<StudentGroup> responseObserver) {
        try {
            if (!request.hasUserId()) {
                responseObserver.onError(Status.INVALID_ARGUMENT
                        .withDescription("User ID is required")
                        .asRuntimeException());
                return;
            }

            List<StudentGroupDTO> groups = studentGroupDao.getByUserIdOfHisGroup(request.getUserId());

            for (StudentGroupDTO group : groups) {
                StudentGroup response = mapToProtoStudentGroup(group);
                responseObserver.onNext(response);
            }

            responseObserver.onCompleted();

        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription(e.getMessage())
                    .asRuntimeException());
        }
    }

    private StudentGroup mapToProtoStudentGroup(StudentGroupDTO dto) {
        StudentGroup.Builder builder = StudentGroup.newBuilder();

        if (dto.getId() != 0) {
            builder.setId(dto.getId());
        }

        if (dto.getName() != null) {
            builder.setName(dto.getName());
        }

        if (dto.getParticipantIds() != null) {
            builder.addAllParticipantIds(dto.getParticipantIds());
        }

        return builder.build();
    }
}