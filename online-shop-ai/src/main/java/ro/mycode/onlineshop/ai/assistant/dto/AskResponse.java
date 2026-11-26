package ro.mycode.onlineshop.ai.assistant.dto;

import java.util.List;

public record AskResponse(String answer, List<SourceResponse> sources) {
}
