package iteration1.api;

import api.models.CreateAccountResponse;
import api.models.CreateUserRequest;
import api.models.TransferResponse;
import api.models.comparison.ModelAssertions;
import api.requests.steps.AccountSteps;
import api.requests.steps.AdminSteps;
import common.annotations.FraudCheckMock;
import common.extensions.TimingExtension;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith({TimingExtension.class, FraudCheckWireMockExtension.class})
public class TransferWithFraudCheckTest extends BaseTest {

    private CreateUserRequest user1;
    private CreateUserRequest user2;
    private CreateAccountResponse account1;
    private CreateAccountResponse account2;
    private TransferResponse transferResponse;

    @BeforeEach
    public void setupTest() {
        this.softly = new SoftAssertions();
    }

    @Test
    @FraudCheckMock(
            status = "SUCCESS",
            decision = "APPROVED",
            riskScore = 0.2,
            reason = "Low risk transaction",
            requiresManualReview = false,
            additionalVerificationRequired = false
    )
    public void testTransferWithFraudCheck() {
        user1 = AdminSteps.createUser();

        AccountSteps accountSteps1 = new AccountSteps(user1.getUsername(), user1.getPassword());
        account1 = accountSteps1.createAccount();

        double depositAmount = Math.random() * 4999.9 + 0.1;
        accountSteps1.depositToAccount(account1.getId(), depositAmount);

        user2 = AdminSteps.createUser();
        AccountSteps accountSteps2 = new AccountSteps(user2.getUsername(), user2.getPassword());
        account2 = accountSteps2.createAccount();

        double transferAmount = Math.random() * (depositAmount - 0.1) + 0.1;
        transferResponse = accountSteps1.transferWithFraudCheck(
                account1.getId(),
                account2.getId(),
                transferAmount,
                "Test transfer with fraud check"
        );

        softly.assertThat(transferResponse).isNotNull();

        TransferResponse expectedResponse = ExpectedTransferResponseBuilder.approvedTransferResponse(
                transferAmount,
                account1.getId(),
                account2.getId(),
                0.2,
                "Low risk transaction"
        );

        ModelAssertions.assertThatModels(expectedResponse, transferResponse).match();
    }

    @AfterEach
    public void afterTest() {
        softly.assertAll();
    }
}
