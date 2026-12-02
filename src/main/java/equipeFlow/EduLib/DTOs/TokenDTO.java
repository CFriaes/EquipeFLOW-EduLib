package equipeFlow.EduLib.DTOs;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TokenDTO(

        @JsonProperty("access_token")
        String token,

        @JsonProperty("token_type")
        String tipo,

        @JsonProperty("expires_in")
        Long expiracao

) {
}