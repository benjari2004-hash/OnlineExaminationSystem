package com.exam.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class Exam {

    public enum Status { DRAFT, PUBLISHED }

    private int           id;
    private String        title;
    private String        description;
    private String        questionFilePath;
    private int           timeLimitMinutes;
    private Status        status;
    private int           createdBy;
    private LocalDateTime createdAt;

    public Exam() {}

    public Exam(int id, String title, String description, String questionFilePath,
                int timeLimitMinutes, Status status, int createdBy, LocalDateTime createdAt) {
        this.id               = id;
        this.title            = title;
        this.description      = description;
        this.questionFilePath = questionFilePath;
        this.timeLimitMinutes = timeLimitMinutes;
        this.status           = status;
        this.createdBy        = createdBy;
        this.createdAt        = createdAt;
    }

    public Exam(String title, String description, String questionFilePath,
                int timeLimitMinutes, int createdBy) {
        this.id               = 0;
        this.title            = title;
        this.description      = description;
        this.questionFilePath = questionFilePath;
        this.timeLimitMinutes = timeLimitMinutes;
        this.status           = Status.DRAFT;
        this.createdBy        = createdBy;
        this.createdAt        = null;
    }

    public int           getId()               { return id; }
    public String        getTitle()            { return title; }
    public String        getDescription()      { return description; }
    public String        getQuestionFilePath() { return questionFilePath; }
    public int           getTimeLimitMinutes() { return timeLimitMinutes; }
    public Status        getStatus()           { return status; }
    public int           getCreatedBy()        { return createdBy; }
    public LocalDateTime getCreatedAt()        { return createdAt; }

    public void setId(int id)                              { this.id = id; }
    public void setTitle(String title)                     { this.title = title; }
    public void setDescription(String description)         { this.description = description; }
    public void setQuestionFilePath(String path)           { this.questionFilePath = path; }
    public void setTimeLimitMinutes(int timeLimitMinutes)  { this.timeLimitMinutes = timeLimitMinutes; }
    public void setStatus(Status status)                   { this.status = status; }
    public void setCreatedBy(int createdBy)                { this.createdBy = createdBy; }
    public void setCreatedAt(LocalDateTime createdAt)      { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return "Exam{id=" + id +
               ", title='" + title + '\'' +
               ", status=" + status +
               ", timeLimitMinutes=" + timeLimitMinutes +
               ", createdBy=" + createdBy +
               ", createdAt=" + createdAt + '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Exam)) return false;
        return id == ((Exam) o).id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
