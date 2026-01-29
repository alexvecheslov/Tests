package iteration1.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudCheckMockResponse {
    private String status;
    private String decision;
    
    @JsonProperty("riskScore")
    private Double riskScore;
    
    private String reason;
    
    @JsonProperty("requiresManualReview")
    private Boolean requiresManualReview;
    
    @JsonProperty("additionalVerificationRequired")
    private Boolean additionalVerificationRequired;
}
