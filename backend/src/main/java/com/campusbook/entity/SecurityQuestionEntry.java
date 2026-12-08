package com.campusbook.entity;

import org.springframework.data.mongodb.core.mapping.Field;

public class SecurityQuestionEntry {

    private String question;

    @Field("answer_hash")
    private String answerHash;

    public SecurityQuestionEntry() {
    }

    public SecurityQuestionEntry(String question, String answerHash) {
        this.question = question;
        this.answerHash = answerHash;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getAnswerHash() {
        return answerHash;
    }

    public void setAnswerHash(String answerHash) {
        this.answerHash = answerHash;
    }
}
