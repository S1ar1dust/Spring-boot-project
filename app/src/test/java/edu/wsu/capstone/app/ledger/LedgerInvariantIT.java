package edu.wsu.capstone.app.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.security.test.context.support.WithMockUser;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import org.springframework.test.web.servlet.MockMvc;
import edu.wsu.capstone.app.user.Users;
import edu.wsu.capstone.app.user.UsersRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import org.springframework.mock.web.MockHttpSession;

import java.util.List;
import edu.wsu.capstone.common.ApiException;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@WithMockUser(username = "demo", roles = "ACCOUNTANT")
class LedgerInvariantIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> db
            = new PostgreSQLContainer<>("postgres:17");

    @Autowired
    LedgerService service;

    @Test
    void transferToSameAccountIsRejectedAndNothingIsWritten() {
        assertThatThrownBy(()
                -> service.postTransfer("bad transfer", 1, 1, 500))
                .isInstanceOf(ApiException.class);

        assertThat(service.ledgerNet()).isZero();
    }

    @Test
    void validTransferPostsAndLedgerStaysAtZero() {
        service.postTransfer("test transfer", 1, 2, 500);

        assertThat(service.ledgerNet()).isZero();
    }

    @Test
    void unbalancedEntriesAreRejected() {
        LedgerTransaction txn = new LedgerTransaction("unbalanced test");

        LedgerLine outgoing = new LedgerLine(
                null, "Test Checking", 1, -500
        );

        LedgerLine incoming = new LedgerLine(
                null, "Student Checking", 2, 400
        );

        assertThatThrownBy(()
                -> txn.addBalancedEntries(outgoing, incoming))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("balance");
    }
}
