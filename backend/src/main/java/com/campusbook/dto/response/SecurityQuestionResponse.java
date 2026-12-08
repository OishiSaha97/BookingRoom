package com.campusbook.dto.response;

import java.util.List;

public record SecurityQuestionResponse(
        String email,
        List<String> securityQuestions
) {
}
