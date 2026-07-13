package com.exam.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class Submission {

    private int           id;
    private int           studentId;
    private int           examId;
    private String        answerText;
    private String        answerFilePath;
    private LocalDateTime submittedAt;
    private Integer       score;

    private String        studentUsername;
    private String        examTitle;

    public Submission() {}

    public Submission(int id, int studentId, int examId, String answerText,
                      String answerFilePath, LocalDateTime submittedAt, Integer score) {
        this.id             = id;
        this.studentId      = studentId;
        this.examId         = examId;
        this.answerText     = answerText;
        this.answerFilePath = answerFilePath;
        this.submittedAt    = submittedAt;
        this.score          = score;
    }

    public Submission(int studentId, int examId, String answerText, String answerFilePath) {
        this.id             = 0;
        this.studentId      = studentId;
        this.examId         = examId;
        this.answerText     = answerText;
        this.answerFilePath = answerFilePath;
        this.submittedAt    = null;
        this.score          = null;
    }

    public int           getId()             { return id; }
    public int           getStudentId()      { return studentId; }
    public int           getExamId()         { return examId; }
    public String        getAnswerText()     { return answerText; }
    public String        getAnswerFilePath() { return answerFilePath; }
    public LocalDateTime getSubmittedAt()    { return submittedAt; }
    public Integer       getScore()          { return score; }
    public String        getStudentUsername(){ return studentUsername; }
    public String        getExamTitle()      { return examTitle; }

    public void setId(int id)                            { this.id = id; }
    public void setStudentId(int studentId)              { this.studentId = studentId; }
    public void setExamId(int examId)                    { this.examId = examId; }
    public void setAnswerText(String answerText)         { this.answerText = answerText; }
    public void setAnswerFilePath(String answerFilePath) { this.answerFilePath = answerFilePath; }
    public void setSubmittedAt(LocalDateTime submittedAt){ this.submittedAt = submittedAt; }
    public void setScore(Integer score)                  { this.score = score; }
    public void setStudentUsername(String studentUsername){ this.studentUsername = studentUsername; }
    public void setExamTitle(String examTitle)           { this.examTitle = examTitle; }

    public boolean isGraded() {
        return score != null;
    }

    @Override
    public String toString() {
        return "Submission{id=" + id +
               ", studentId=" + studentId +
               ", examId=" + examId +
               ", submittedAt=" + submittedAt +
               ", score=" + score +
               ", studentUsername='" + studentUsername + '\'' +
               ", examTitle='" + examTitle + '\'' + '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Submission)) return false;
        return id == ((Submission) o).id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
