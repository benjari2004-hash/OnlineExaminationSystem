package com.exam.model;

import java.util.Objects;

public class Question {

    public enum QuestionType { MCQ, TEXT }

    private int          id;
    private int          examId;
    private String       questionText;
    private String       optionA;
    private String       optionB;
    private String       optionC;
    private String       optionD;
    private char         correctOption;
    private int          questionOrder;
    private QuestionType questionType = QuestionType.MCQ;
    private String       imagePath;

    public Question() {}

    public Question(int id, int examId, String questionText,
                    String optionA, String optionB, String optionC, String optionD,
                    char correctOption, int questionOrder) {
        this.id            = id;
        this.examId        = examId;
        this.questionText  = questionText;
        this.optionA       = optionA;
        this.optionB       = optionB;
        this.optionC       = optionC;
        this.optionD       = optionD;
        this.correctOption = correctOption;
        this.questionOrder = questionOrder;
    }

    public int          getId()            { return id; }
    public int          getExamId()        { return examId; }
    public String       getQuestionText()  { return questionText; }
    public String       getOptionA()       { return optionA; }
    public String       getOptionB()       { return optionB; }
    public String       getOptionC()       { return optionC; }
    public String       getOptionD()       { return optionD; }
    public char         getCorrectOption() { return correctOption; }
    public int          getQuestionOrder() { return questionOrder; }
    public QuestionType getQuestionType()  { return questionType; }
    public String       getImagePath()     { return imagePath; }

    public void setId(int id)                              { this.id = id; }
    public void setExamId(int examId)                      { this.examId = examId; }
    public void setQuestionText(String questionText)       { this.questionText = questionText; }
    public void setOptionA(String optionA)                 { this.optionA = optionA; }
    public void setOptionB(String optionB)                 { this.optionB = optionB; }
    public void setOptionC(String optionC)                 { this.optionC = optionC; }
    public void setOptionD(String optionD)                 { this.optionD = optionD; }
    public void setCorrectOption(char correctOption)       { this.correctOption = correctOption; }
    public void setQuestionOrder(int questionOrder)        { this.questionOrder = questionOrder; }
    public void setQuestionType(QuestionType questionType) { this.questionType = questionType; }
    public void setImagePath(String imagePath)             { this.imagePath = imagePath; }

    public String getOptionByLetter(char letter) {
        switch (Character.toUpperCase(letter)) {
            case 'A': return optionA;
            case 'B': return optionB;
            case 'C': return optionC;
            case 'D': return optionD;
            default:  return "";
        }
    }

    @Override
    public String toString() {
        return "Q" + questionOrder + ": " + questionText;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Question)) return false;
        return id == ((Question) o).id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
