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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith({TimingExtension.class, FraudCheckWireMockExtension.class})
public class TransferWithFraudCheckUpdatedTest extends BaseTest {

    private CreateUserRequest senderUser;
    private CreateUserRequest receiverUser;
    private CreateAccountResponse senderAccount;
    private CreateAccountResponse receiverAccount;
    private AccountSteps senderAccountSteps;
    private AccountSteps receiverAccountSteps;

    @BeforeEach
    public void setupTest() {
        this.softly = new SoftAssertions();

        senderUser = AdminSteps.createUser();
        senderAccountSteps = new AccountSteps(senderUser.getUsername(), senderUser.getPassword());
        senderAccount = senderAccountSteps.createAccount();

        receiverUser = AdminSteps.createUser();
        receiverAccountSteps = new AccountSteps(receiverUser.getUsername(), receiverUser.getPassword());
        receiverAccount = receiverAccountSteps.createAccount();
    }

    @Test
    @DisplayName("Transfer approved with low risk score")
    @FraudCheckMock(
            status = "SUCCESS",
            decision = "APPROVED",
            riskScore = 0.1,
            reason = "Low risk transaction",
            requiresManualReview = false,
            additionalVerificationRequired = false
    )
    public void testTransferApprovedWithLowRisk() {
        double depositAmount = Math.random() * 4999.9 + 0.1;
        double transferAmount = Math.random() * (depositAmount - 0.1) + 0.1;
        senderAccountSteps.depositToAccount(senderAccount.getId(), depositAmount);

        TransferResponse transferResponse = senderAccountSteps.transferWithFraudCheck(
                senderAccount.getId(),
                receiverAccount.getId(),
                transferAmount,
                "Low risk transfer"
        );

        TransferResponse expectedResponse = ExpectedTransferResponseBuilder.approvedTransferResponse(
                transferAmount,
                senderAccount.getId(),
                receiverAccount.getId(),
                0.1,
                "Low risk transaction"
        );
        ModelAssertions.assertThatModels(expectedResponse, transferResponse).match();

        AccountBalanceAssertions.verifyAccountBalances(
                softly,
                senderAccount.getId(),
                receiverAccount.getId(),
                depositAmount - transferAmount,
                transferAmount
        );
    }

    @Test
    @DisplayName("Transfer approved with medium risk score")
    @FraudCheckMock(
            status = "SUCCESS",
            decision = "APPROVED",
            riskScore = 0.5,
            reason = "Medium risk transaction",
            requiresManualReview = false,
            additionalVerificationRequired = false
    )
    public void testTransferApprovedWithMediumRisk() {
        double depositAmount = Math.random() * 4999.9 + 0.1;
        double transferAmount = Math.random() * (depositAmount - 0.1) + 0.1;
        senderAccountSteps.depositToAccount(senderAccount.getId(), depositAmount);

        TransferResponse transferResponse = senderAccountSteps.transferWithFraudCheck(
                senderAccount.getId(),
                receiverAccount.getId(),
                transferAmount
        );

        TransferResponse expectedResponse = ExpectedTransferResponseBuilder.approvedTransferResponse(
                transferAmount,
                senderAccount.getId(),
                receiverAccount.getId(),
                0.5,
                "Medium risk transaction"
        );
        ModelAssertions.assertThatModels(expectedResponse, transferResponse).match();
    }

    @Test
    @DisplayName("Transfer denied due to high fraud risk")
    @FraudCheckMock(
            status = "SUCCESS",
            decision = "DENIED",
            riskScore = 0.9,
            reason = "High fraud risk detected",
            requiresManualReview = false,
            additionalVerificationRequired = false
    )
    public void testTransferDeniedDueToHighRisk() {
        double depositAmount = Math.random() * 4999.9 + 0.1;
        double transferAmount = Math.random() * (depositAmount - 0.1) + 0.1;
        senderAccountSteps.depositToAccount(senderAccount.getId(), depositAmount);

        TransferResponse transferResponse = senderAccountSteps.transferWithFraudCheck(
                senderAccount.getId(),
                receiverAccount.getId(),
                transferAmount
        );

        TransferResponse expectedResponse = ExpectedTransferResponseBuilder.deniedTransferResponse(
                transferAmount,
                senderAccount.getId(),
                receiverAccount.getId(),
                0.9,
                "High fraud risk detected"
        );
        ModelAssertions.assertThatModels(expectedResponse, transferResponse).match();

        AccountBalanceAssertions.verifyAccountBalances(
                softly,
                senderAccount.getId(),
                receiverAccount.getId(),
                depositAmount,
                0.0
        );
    }

    @AfterEach
    public void afterTest() {
        softly.assertAll();
    }
}
