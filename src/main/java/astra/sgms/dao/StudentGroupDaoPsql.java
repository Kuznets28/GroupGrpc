package astra.sgms.dao;

import astra.sgms.dto.StudentGroupDTO;
import astra.sgms.config.DatabaseConfig;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class StudentGroupDaoPsql implements StudentGroupDao {

    private final DataSource dataSource;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    public StudentGroupDaoPsql() {
        this.dataSource = DatabaseConfig.getDataSource();
    }

    @Override
    public Long createStudentGroup(StudentGroupDTO studentGroup) {
        lock.writeLock().lock();
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);

            try {
                // Вставка группы
                String sql = "INSERT INTO studentgroups (name) VALUES (?) RETURNING id";
                Long groupId;

                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, studentGroup.getName());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            groupId = rs.getLong(1);
                        } else {
                            throw new SQLException("Failed to create student group");
                        }
                    }
                }

                // Вставка участников
                if (studentGroup.getParticipantIds() != null && !studentGroup.getParticipantIds().isEmpty()) {
                    String insertParticipantsSql =
                            "INSERT INTO studentgroupcomposition (student_group_id, participant_id) VALUES (?, ?)";

                    try (PreparedStatement pstmt = conn.prepareStatement(insertParticipantsSql)) {
                        for (Long participantId : studentGroup.getParticipantIds()) {
                            pstmt.setLong(1, groupId);
                            pstmt.setLong(2, participantId);
                            pstmt.addBatch();
                        }
                        pstmt.executeBatch();
                    }
                }

                conn.commit();
                return groupId;

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error creating student group", e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public boolean hasStudentGroupWithId(Long studentGroupId) {
        lock.readLock().lock();
        String sql = "SELECT EXISTS(SELECT 1 FROM studentgroups WHERE id = ?)";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, studentGroupId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error checking student group existence", e);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public boolean hasStudentGroupWithName(String studentGroupName) {
        lock.readLock().lock();
        String sql = "SELECT EXISTS(SELECT 1 FROM studentgroups WHERE name = ?)";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, studentGroupName);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error checking student group name existence", e);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public List<StudentGroupDTO> getAllStudentGroups() {
        lock.readLock().lock();
        List<StudentGroupDTO> groups = new ArrayList<>();

        // Сначала получаем все группы
        String groupsSql = "SELECT id, name FROM studentgroups ORDER BY id";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(groupsSql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                Long id = rs.getLong("id");
                String name = rs.getString("name");

                // Получаем участников для каждой группы
                List<Long> participantIds = getParticipantIdsForGroup(conn, id);

                groups.add(new StudentGroupDTO(id, name, participantIds));
            }

            return groups;

        } catch (SQLException e) {
            throw new RuntimeException("Error getting all student groups", e);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public Optional<StudentGroupDTO> getStudentGroupById(Long studentGroupId) {
        lock.readLock().lock();
        String sql = "SELECT id, name FROM studentgroups WHERE id = ?";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, studentGroupId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Long id = rs.getLong("id");
                    String name = rs.getString("name");

                    // Получаем участников для группы
                    List<Long> participantIds = getParticipantIdsForGroup(conn, id);

                    return Optional.of(new StudentGroupDTO(id, name, participantIds));
                } else {
                    throw new RuntimeException("Student group not found with id: " + studentGroupId);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error getting student group by id", e);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public Optional<StudentGroupDTO> getStudentGroupByName(String studentGroupName) {
        lock.readLock().lock();
        String sql = "SELECT id, name FROM studentgroups WHERE name = ?";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, studentGroupName);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Long id = rs.getLong("id");
                    String name = rs.getString("name");

                    // Получаем участников для группы
                    List<Long> participantIds = getParticipantIdsForGroup(conn, id);

                    return Optional.of(new StudentGroupDTO(id, name, participantIds));
                } else {
                    throw new RuntimeException("Student group not found with name: " + studentGroupName);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error getting student group by name", e);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public void updateStudentGroup(StudentGroupDTO studentGroup) {
        lock.writeLock().lock();
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);

            try {
                // Обновление группы
                String updateGroupSql = "UPDATE studentgroups SET name = ? WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(updateGroupSql)) {
                    pstmt.setString(1, studentGroup.getName());
                    pstmt.setLong(2, studentGroup.getId());
                    int rowsUpdated = pstmt.executeUpdate();

                    if (rowsUpdated == 0) {
                        throw new RuntimeException("Student group not found with id: " + studentGroup.getId());
                    }
                }

                // Удаление старых участников
                String deleteParticipantsSql = "DELETE FROM studentgroupcomposition WHERE student_group_id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(deleteParticipantsSql)) {
                    pstmt.setLong(1, studentGroup.getId());
                    pstmt.executeUpdate();
                }

                // Добавление новых участников
                if (studentGroup.getParticipantIds() != null && !studentGroup.getParticipantIds().isEmpty()) {
                    String insertParticipantsSql =
                            "INSERT INTO studentgroupcomposition (student_group_id, participant_id) VALUES (?, ?)";

                    try (PreparedStatement pstmt = conn.prepareStatement(insertParticipantsSql)) {
                        for (Long participantId : studentGroup.getParticipantIds()) {
                            pstmt.setLong(1, studentGroup.getId());
                            pstmt.setLong(2, participantId);
                            pstmt.addBatch();
                        }
                        pstmt.executeBatch();
                    }
                }

                conn.commit();

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error updating student group", e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public void deleteStudentGroupById(Long studentGroupId) {
        lock.writeLock().lock();
        String sql = "DELETE FROM studentgroups WHERE id = ?";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, studentGroupId);
            int rowsDeleted = pstmt.executeUpdate();

            if (rowsDeleted == 0) {
                throw new RuntimeException("Student group not found with id: " + studentGroupId);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error deleting student group", e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public boolean isUserWithIdInStudentGroupWithId(Long userId, Long studentGroupId) {
        lock.readLock().lock();
        String sql = "SELECT EXISTS(SELECT 1 FROM studentgroupcomposition " +
                "WHERE student_group_id = ? AND participant_id = ?)";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, studentGroupId);
            pstmt.setLong(2, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error checking user in student group", e);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public List<StudentGroupDTO> getByUserIdOfHisGroup(Long userId) {
        lock.readLock().lock();
        List<StudentGroupDTO> groups = new ArrayList<>();

        String sql = "SELECT sg.id, sg.name " +
                "FROM studentgroups sg " +
                "INNER JOIN studentgroupcomposition sgc ON sg.id = sgc.student_group_id " +
                "WHERE sgc.participant_id = ? " +
                "ORDER BY sg.id";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Long id = rs.getLong("id");
                    String name = rs.getString("name");

                    // Получаем участников для группы
                    List<Long> participantIds = getParticipantIdsForGroup(conn, id);

                    groups.add(new StudentGroupDTO(id, name, participantIds));
                }
                return groups;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error getting groups by user id", e);
        } finally {
            lock.readLock().unlock();
        }
    }

    private List<Long> getParticipantIdsForGroup(Connection conn, Long groupId) throws SQLException {
        List<Long> participantIds = new ArrayList<>();
        String participantsSql = "SELECT participant_id FROM studentgroupcomposition " +
                "WHERE student_group_id = ? ORDER BY participant_id";

        try (PreparedStatement pstmt = conn.prepareStatement(participantsSql)) {
            pstmt.setLong(1, groupId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    participantIds.add(rs.getLong("participant_id"));
                }
            }
        }

        return participantIds;
    }

}