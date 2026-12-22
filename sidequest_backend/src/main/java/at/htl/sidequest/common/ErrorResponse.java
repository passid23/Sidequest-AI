package at.htl.sidequest.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorResponse(String message, String code, Map<String, String> fieldErrors) {
}
