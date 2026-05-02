package astra.sgms.dto;

import java.util.List;

public class StudentGroupDTO {
    private Long id;
    private String name;
    private List<Long> participantIds;


    public StudentGroupDTO() {}

    public StudentGroupDTO(Long id, String name, List<Long> participantIds) {
        this.id = id;
        this.name = name;
        this.participantIds = participantIds;

    }
    public StudentGroupDTO(long id, String name) {
        this.id = id;
        this.name = name;
    }

    // Геттеры и сеттеры
    public long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public List<Long> getParticipantIds() { return participantIds; }
    public void setParticipantIds(List<Long> participantIds) { this.participantIds = participantIds; }

    @Override
    public String toString() {
        return "id = "+ id + "name = " + name + "participantIds" + participantIds;
    }
}